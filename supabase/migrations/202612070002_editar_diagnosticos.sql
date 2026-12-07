-- Aplicar después de 202612070001. Conserva todos los diagnósticos existentes.
begin;
alter table public.diagnosticos add column version integer not null default 1 check (version > 0);
alter table public.diagnosticos add column actualizado_por text;
alter table public.diagnosticos add column actualizado_en timestamptz;

create function public.editar_diagnostico(p_id text, p_paciente_id text, p_fecha date,
    p_titulo text, p_descripcion text, p_version integer) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil(); actual public.diagnosticos;
begin
    if perfil.rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede editar diagnósticos';
    end if;
    select * into actual from public.diagnosticos where id = p_id and paciente_id = p_paciente_id for update;
    if not found then
        raise invalid_parameter_value using message = 'No existe el diagnóstico de este paciente';
    end if;
    if p_fecha is null or p_fecha > (now() at time zone 'America/La_Paz')::date
        or p_fecha < (select fecha_nacimiento from public.pacientes where id = p_paciente_id) then
        raise invalid_parameter_value using message = 'Fecha de atención inválida';
    end if;
    if p_version is null or p_version < 1 then
        raise invalid_parameter_value using message = 'Falta la versión del diagnóstico';
    end if;
    if actual.version <> p_version then
        -- Reintento de una edición ya confirmada: no se incrementa dos veces.
        if actual.version = p_version + 1 and actual.actualizado_por = perfil.uid
            and actual.fecha = p_fecha and actual.titulo = trim(p_titulo)
            and actual.descripcion = trim(p_descripcion) then
            return public.datos_medicos();
        end if;
        raise unique_violation using message = 'El diagnóstico cambió. Actualiza el historial antes de editar';
    end if;
    update public.diagnosticos set fecha = p_fecha, titulo = trim(p_titulo), descripcion = trim(p_descripcion),
        version = version + 1, actualizado_por = perfil.uid, actualizado_en = now() where id = p_id;
    return public.datos_medicos();
end;
$$;
revoke all on function public.editar_diagnostico(text,text,date,text,text,integer) from public, anon, authenticated, service_role;

create or replace function public.datos_medicos() returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil();
begin
    if perfil.uid is null then raise insufficient_privilege using message = 'Perfil no autorizado'; end if;
    return jsonb_build_object(
        'pacientes', (select coalesce(jsonb_agg(to_jsonb(p) || jsonb_build_object(
            'diagnosticos', (select coalesce(jsonb_agg(jsonb_build_object(
                'id', d.id, 'fecha', d.fecha, 'titulo', d.titulo, 'descripcion', d.descripcion,
                'medicoUid', d.medico_uid, 'version', d.version) order by d.fecha desc, d.creado_en desc, d.id), '[]')
                from public.diagnosticos d where d.paciente_id = p.id)
            ) order by p.nombre, p.id), '[]')
            from public.pacientes p where perfil.rol = 'MEDICO' or p.id = perfil.paciente_id),
        'citas', (select coalesce(jsonb_agg(to_jsonb(c) order by c.fecha, c.hora, c.id), '[]')
            from public.citas c where perfil.rol = 'MEDICO' or c.paciente_id = perfil.paciente_id)
    );
end;
$$;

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
        else raise invalid_parameter_value using message = 'Operación desconocida';
    end case;
    -- El contexto nunca se conserva como perfil del usuario en la base.
    perform set_config('app.perfil_verificado', '', true);
    return resultado;
end;
$$;

commit;
