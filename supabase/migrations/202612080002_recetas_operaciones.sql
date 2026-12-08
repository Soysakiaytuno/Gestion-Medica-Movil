-- Ejecutar tras 202612080001. Agrega las operaciones de recetas a la API interna.
-- Reglas acordadas:
--   Editar   -> solo si la receta está ACTIVA y todavía no venció (fecha_fin >= hoy).
--   Eliminar -> solo si el tratamiento aún no empezó; si ya empezó, se suspende.
--   La etiqueta "Finalizada" se calcula con fecha_fin, no se guarda en la tabla.
begin;

-- Mismo criterio que diagnosticos: tampoco el rol public alcanza estas tablas.
revoke all on public.tipos_medicamento, public.medicamentos, public.recetas,
    public.item_receta, public.horas from public, anon, authenticated;

-- Catálogo completo para todos; recetas filtradas por el perfil, igual que citas.
-- Se amplía datos_medicos_sin_vencimiento, no datos_medicos: desde la migración
-- 202612070004 esta última es un envoltorio que vence las citas y agrega
-- servidor_ahora. Redefinirla aquí borraría ese envoltorio.
create or replace function public.datos_medicos_sin_vencimiento() returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil();
begin
    if perfil.uid is null then raise insufficient_privilege using message = 'Perfil no autorizado'; end if;
    return jsonb_build_object(
        'pacientes', (select coalesce(jsonb_agg(to_jsonb(p) order by p.nombre, p.id), '[]')
            from public.pacientes p where perfil.rol = 'MEDICO' or p.id = perfil.paciente_id),
        'citas', (select coalesce(jsonb_agg(to_jsonb(c) order by c.fecha, c.hora, c.id), '[]')
            from public.citas c where perfil.rol = 'MEDICO' or c.paciente_id = perfil.paciente_id),
        'diagnosticos', (select coalesce(jsonb_agg(to_jsonb(d) order by d.fecha desc, d.creado_en desc, d.id), '[]')
            from public.diagnosticos d where perfil.rol = 'MEDICO' or d.paciente_id = perfil.paciente_id),
        'tipos_medicamento', (select coalesce(jsonb_agg(to_jsonb(t) order by t.nombre), '[]')
            from public.tipos_medicamento t),
        'medicamentos', (select coalesce(jsonb_agg(to_jsonb(m) order by m.nombre, m.id), '[]')
            from public.medicamentos m),
        'recetas', (select coalesce(jsonb_agg(to_jsonb(r) || jsonb_build_object(
                'items', (select coalesce(jsonb_agg(to_jsonb(i) || jsonb_build_object(
                        'horas', (select coalesce(jsonb_agg(jsonb_build_object('id', h.id, 'hora', h.hora)
                            order by h.hora), '[]') from public.horas h where h.item_receta_id = i.id)
                    ) order by i.id), '[]') from public.item_receta i where i.receta_id = r.id)
            ) order by r.fecha desc, r.creado_en desc, r.id), '[]')
            from public.recetas r where perfil.rol = 'MEDICO' or r.paciente_id = perfil.paciente_id)
    );
end;
$$;

-- El médico crea un medicamento solo cuando no lo encuentra en el catálogo.
-- Idempotente: si ya existe ese nombre para ese tipo, no duplica ni falla.
create function public.guardar_medicamento(p_medicamento jsonb) returns jsonb
language plpgsql security definer set search_path = '' as $$
begin
    if (public.mi_perfil()).rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede crear medicamentos';
    end if;
    if coalesce(trim(p_medicamento->>'nombre'), '') = '' then
        raise invalid_parameter_value using message = 'Falta el nombre del medicamento';
    end if;
    if not exists (select 1 from public.tipos_medicamento t where t.id = p_medicamento->>'tipo_id') then
        raise invalid_parameter_value using message = 'El tipo de medicamento no existe';
    end if;
    insert into public.medicamentos(id, tipo_id, nombre)
    values (coalesce(nullif(trim(p_medicamento->>'id'), ''), gen_random_uuid()::text),
        p_medicamento->>'tipo_id', trim(p_medicamento->>'nombre'))
    on conflict do nothing;
    return public.datos_medicos();
end;
$$;
revoke all on function public.guardar_medicamento(jsonb) from public, anon, authenticated, service_role;

-- Guarda la receta entera en una sola transacción: cabecera, ítems y horarios.
-- Al editar se reemplazan todos los ítems (las horas caen por cascada), así no
-- quedan recetas a medio camino si algo falla.
-- Las variables llevan prefijo v_ para no chocar con los nombres de las columnas.
create function public.guardar_receta(p_receta jsonb) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare
    v_perfil public.perfil_verificado := public.mi_perfil();
    v_hoy date := (now() at time zone 'America/La_Paz')::date;
    v_receta_id text; v_paciente_id text; v_fecha date; v_actual public.recetas;
    v_item jsonb; v_item_id text; v_unidad text; v_horas jsonb; v_hora jsonb;
    v_inicio date; v_fin date;
begin
    if v_perfil.rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede recetar';
    end if;

    v_paciente_id := p_receta->>'paciente_id';
    if not exists (select 1 from public.pacientes p where p.id = v_paciente_id) then
        raise invalid_parameter_value using message = 'El paciente no existe';
    end if;
    v_fecha := coalesce((p_receta->>'fecha')::date, v_hoy);

    if jsonb_typeof(p_receta->'items') <> 'array' or jsonb_array_length(p_receta->'items') = 0 then
        raise invalid_parameter_value using message = 'La receta necesita al menos un medicamento';
    end if;

    v_receta_id := nullif(trim(coalesce(p_receta->>'id', '')), '');
    if v_receta_id is null then
        v_receta_id := gen_random_uuid()::text;
        insert into public.recetas(id, paciente_id, medico_uid, fecha, notas)
        values (v_receta_id, v_paciente_id, v_perfil.uid, v_fecha, nullif(trim(p_receta->>'notas'), ''));
    else
        select * into v_actual from public.recetas r where r.id = v_receta_id for update;
        if not found then
            raise invalid_parameter_value using message = 'La receta no existe';
        end if;
        if v_actual.estado <> 'ACTIVA' then
            raise unique_violation using message = 'La receta está suspendida y ya no se puede editar';
        end if;
        if not exists (select 1 from public.item_receta i
                       where i.receta_id = v_receta_id and i.fecha_fin >= v_hoy) then
            raise unique_violation using message = 'La receta ya finalizó y ya no se puede editar';
        end if;
        update public.recetas set paciente_id = v_paciente_id, fecha = v_fecha,
            notas = nullif(trim(p_receta->>'notas'), '') where id = v_receta_id;
        delete from public.item_receta i where i.receta_id = v_receta_id;
    end if;

    for v_item in select * from jsonb_array_elements(p_receta->'items') loop
        select t.unidad_concentracion into v_unidad
        from public.medicamentos m join public.tipos_medicamento t on t.id = m.tipo_id
        where m.id = v_item->>'medicamento_id';
        if not found then
            raise invalid_parameter_value using message = 'El medicamento no existe';
        end if;
        -- La concentración existe solo si el tipo la define (Gotas, Spray, Tópico y Espuma no).
        if v_unidad is null and nullif(v_item->>'concentracion', '') is not null then
            raise invalid_parameter_value using message = 'Este tipo de medicamento no lleva concentración';
        end if;
        if v_unidad is not null and nullif(v_item->>'concentracion', '') is null then
            raise invalid_parameter_value using message = 'Falta la concentración del medicamento';
        end if;

        v_inicio := (v_item->>'fecha_inicio')::date;
        v_fin := (v_item->>'fecha_fin')::date;
        if v_inicio is null or v_fin is null then
            raise invalid_parameter_value using message = 'Falta la duración del tratamiento';
        end if;
        if v_fin < v_inicio then
            raise invalid_parameter_value using message = 'La fecha de fin es anterior a la de inicio';
        end if;
        if v_fin < v_hoy then
            raise invalid_parameter_value using message = 'El tratamiento terminaría antes de hoy';
        end if;

        v_horas := v_item->'horas';
        if jsonb_typeof(v_horas) <> 'array' or jsonb_array_length(v_horas) = 0 then
            raise invalid_parameter_value using message = 'Cada medicamento necesita al menos un horario';
        end if;

        v_item_id := gen_random_uuid()::text;
        insert into public.item_receta(id, receta_id, medicamento_id, concentracion, cantidad,
            frecuencia, fecha_inicio, fecha_fin, notas)
        values (v_item_id, v_receta_id, v_item->>'medicamento_id',
            nullif(v_item->>'concentracion', '')::numeric, (v_item->>'cantidad')::numeric,
            'DIARIA', v_inicio, v_fin, nullif(trim(v_item->>'notas'), ''));

        -- Acepta tanto ["08:00"] como [{"hora":"08:00"}], que es como las devuelve datos_medicos.
        for v_hora in select * from jsonb_array_elements(v_horas) loop
            insert into public.horas(id, item_receta_id, hora)
            values (gen_random_uuid()::text, v_item_id, coalesce(v_hora->>'hora', v_hora #>> '{}'))
            on conflict (item_receta_id, hora) do nothing;
        end loop;
    end loop;

    return public.datos_medicos();
end;
$$;
revoke all on function public.guardar_receta(jsonb) from public, anon, authenticated, service_role;

-- Suspender corta las notificaciones sin borrar el historial. Reactivar solo
-- tiene sentido mientras el tratamiento no haya vencido.
create function public.cambiar_estado_receta(p_id text, p_estado text) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare v_hoy date := (now() at time zone 'America/La_Paz')::date;
begin
    if (public.mi_perfil()).rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede cambiar el estado de una receta';
    end if;
    if p_estado is null or p_estado not in ('ACTIVA', 'SUSPENDIDA') then
        raise invalid_parameter_value using message = 'Estado inválido';
    end if;
    if not exists (select 1 from public.recetas r where r.id = p_id) then
        raise invalid_parameter_value using message = 'La receta no existe';
    end if;
    if p_estado = 'ACTIVA' and not exists (
        select 1 from public.item_receta i where i.receta_id = p_id and i.fecha_fin >= v_hoy) then
        raise invalid_parameter_value using message = 'La receta ya finalizó y no se puede reactivar';
    end if;
    update public.recetas set estado = p_estado where id = p_id;
    return public.datos_medicos();
end;
$$;
revoke all on function public.cambiar_estado_receta(text,text) from public, anon, authenticated, service_role;

-- Una receta que ya empezó es historial clínico: no se borra, se suspende.
create function public.eliminar_receta(p_id text) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare v_hoy date := (now() at time zone 'America/La_Paz')::date;
begin
    if (public.mi_perfil()).rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede eliminar recetas';
    end if;
    if not exists (select 1 from public.recetas r where r.id = p_id) then
        raise invalid_parameter_value using message = 'La receta no existe';
    end if;
    if exists (select 1 from public.item_receta i where i.receta_id = p_id and i.fecha_inicio <= v_hoy) then
        raise unique_violation using message = 'El tratamiento ya comenzó: suspéndelo en lugar de eliminarlo';
    end if;
    delete from public.recetas where id = p_id;
    return public.datos_medicos();
end;
$$;
revoke all on function public.eliminar_receta(text) from public, anon, authenticated, service_role;

create or replace function public.api_medica(p_operacion text, p_perfil jsonb, p_datos jsonb default '{}') returns jsonb
language plpgsql security definer set search_path = '' as $$
declare resultado jsonb;
begin
    if p_perfil is null or jsonb_typeof(p_perfil) <> 'object'
        or coalesce(p_perfil->>'uid', '') = ''
        or coalesce(p_perfil->>'rol', '') not in ('MEDICO', 'PACIENTE')
        or p_perfil->>'activo' is distinct from 'true'
        or (p_perfil->>'rol' = 'PACIENTE' and coalesce(p_perfil->>'paciente_id', '') = '') then
        raise insufficient_privilege using message = 'Falta el perfil verificado por Firestore';
    end if;
    perform set_config('app.perfil_verificado', p_perfil::text, true);
    case p_operacion
        when 'datos_medicos' then resultado := public.datos_medicos();
        when 'editar_diagnostico' then resultado := public.editar_diagnostico(p_datos->>'p_id',
            p_datos->>'p_paciente_id', (p_datos->>'p_fecha')::date, p_datos->>'p_titulo',
            p_datos->>'p_descripcion', (p_datos->>'p_version')::integer);
        when 'guardar_diagnostico' then resultado := public.guardar_diagnostico(p_datos->>'p_id',
            p_datos->>'p_paciente_id', (p_datos->>'p_fecha')::date, p_datos->>'p_titulo', p_datos->>'p_descripcion');
        when 'guardar_paciente' then resultado := public.guardar_paciente(p_datos->'p_paciente');
        when 'guardar_cita' then resultado := public.guardar_cita(p_datos->>'p_id', p_datos->>'p_paciente_id',
            (p_datos->>'p_fecha')::date, p_datos->>'p_hora', p_datos->>'p_motivo');
        when 'responder_cita' then resultado := public.responder_cita(p_datos->>'p_id', p_datos->>'p_estado');
        when 'eliminar_cita' then resultado := public.eliminar_cita(p_datos->>'p_id');
        when 'guardar_medicamento' then resultado := public.guardar_medicamento(p_datos->'p_medicamento');
        when 'guardar_receta' then resultado := public.guardar_receta(p_datos->'p_receta');
        when 'cambiar_estado_receta' then resultado := public.cambiar_estado_receta(p_datos->>'p_id',
            p_datos->>'p_estado');
        when 'eliminar_receta' then resultado := public.eliminar_receta(p_datos->>'p_id');
        else raise invalid_parameter_value using message = 'Operación desconocida';
    end case;
    perform set_config('app.perfil_verificado', '', true);
    return resultado;
end;
$$;

commit;
