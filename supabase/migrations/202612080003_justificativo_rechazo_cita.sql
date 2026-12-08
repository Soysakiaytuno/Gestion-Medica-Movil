begin;

alter table public.citas add column if not exists motivo_rechazo text;

drop function if exists public.responder_cita(text, text);

create or replace function public.responder_cita(
    p_id text,
    p_estado text,
    p_motivo_rechazo text default null
) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare
    perfil public.perfil_verificado := public.mi_perfil();
    cita public.citas;
    v_motivo text;
begin
    if perfil.rol is distinct from 'PACIENTE' then
        raise insufficient_privilege using message = 'Solo el paciente puede responder';
    end if;
    if p_estado is null or p_estado not in ('ACEPTADA', 'RECHAZADA') then
        raise invalid_parameter_value using message = 'Respuesta inválida';
    end if;

    select * into cita from public.citas
    where id = p_id and paciente_id = perfil.paciente_id
    for update;
    if not found or cita.estado <> 'PENDIENTE' then
        raise exception using errcode = '23505', message = 'La cita no pertenece al paciente o ya fue respondida';
    end if;

    -- Se evalúa DESPUÉS del bloqueo. Si ya venció, el vencimiento automático tiene prioridad
    -- y deja motivo_rechazo nulo aunque el cliente no haya enviado justificativo.
    if (cita.fecha + cita.hora::time) at time zone 'America/La_Paz' <= clock_timestamp() then
        update public.citas
        set estado = 'RECHAZADA', motivo_rechazo = null
        where id = p_id;
    elsif p_estado = 'RECHAZADA' then
        v_motivo := btrim(coalesce(p_motivo_rechazo, ''), E' \t\n\r');
        if length(v_motivo) = 0 then
            raise invalid_parameter_value using message = 'Ingresa un justificativo para rechazar la cita';
        end if;
        update public.citas
        set estado = 'RECHAZADA', motivo_rechazo = v_motivo
        where id = p_id;
    else
        update public.citas
        set estado = 'ACEPTADA', motivo_rechazo = null
        where id = p_id;
    end if;

    return public.datos_medicos();
end;
$$;
revoke all on function public.responder_cita(text, text, text) from public, anon, authenticated, service_role;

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
        when 'responder_cita' then resultado := public.responder_cita(p_datos->>'p_id', p_datos->>'p_estado',
            p_datos->>'p_motivo_rechazo');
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
