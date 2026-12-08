begin;

-- Privada: el reloj inyectable permite probar el límite exacto sin cambiar el reloj del servidor.
create function public.vencer_citas(p_ahora timestamptz default clock_timestamp(), p_paciente_id text default null)
returns integer language plpgsql security definer set search_path = '' as $$
declare cantidad integer;
begin
    with vencidas as (
        select id from public.citas
        where estado = 'PENDIENTE'
          and (p_paciente_id is null or paciente_id = p_paciente_id)
          and (fecha + hora::time) at time zone 'America/La_Paz' <= p_ahora
        order by id for update skip locked
    )
    update public.citas c set estado = 'RECHAZADA' from vencidas v
    where c.id = v.id and c.estado = 'PENDIENTE';
    get diagnostics cantidad = row_count;
    return cantidad;
end;
$$;
revoke all on function public.vencer_citas(timestamptz,text) from public, anon, authenticated, service_role;

-- Conserva íntegra la respuesta de pacientes, citas y diagnósticos de las migraciones anteriores.
alter function public.datos_medicos() rename to datos_medicos_sin_vencimiento;
create function public.datos_medicos() returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil();
begin
    if perfil.uid is null then raise insufficient_privilege using message = 'Perfil no autorizado'; end if;
    perform public.vencer_citas(clock_timestamp(), case when perfil.rol = 'PACIENTE' then perfil.paciente_id end);
    return public.datos_medicos_sin_vencimiento() ||
        jsonb_build_object('servidor_ahora', clock_timestamp());
end;
$$;
revoke all on function public.datos_medicos(), public.datos_medicos_sin_vencimiento()
from public, anon, authenticated, service_role;

create or replace function public.responder_cita(p_id text, p_estado text) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil(); cita public.citas;
begin
    if perfil.rol is distinct from 'PACIENTE' then
        raise insufficient_privilege using message = 'Solo el paciente puede responder';
    end if;
    if p_estado is null or p_estado not in ('ACEPTADA', 'RECHAZADA') then
        raise invalid_parameter_value using message = 'Respuesta inválida';
    end if;
    select * into cita from public.citas where id = p_id and paciente_id = perfil.paciente_id for update;
    if not found or cita.estado <> 'PENDIENTE' then
        raise exception using errcode = '23505', message = 'La cita no pertenece al paciente o ya fue respondida';
    end if;
    -- Se evalúa DESPUÉS del bloqueo. El proceso cron utiliza el mismo bloqueo de fila.
    -- Devuelve la instantánea rechazada para confirmar el vencimiento sin revertirlo con una excepción.
    update public.citas set estado = case
        when (cita.fecha + cita.hora::time) at time zone 'America/La_Paz' <= clock_timestamp()
            then 'RECHAZADA' else p_estado end
    where id = p_id;
    return public.datos_medicos();
end;
$$;

create or replace function public.guardar_cita(p_id text, p_paciente_id text, p_fecha date, p_hora text, p_motivo text)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare cita public.citas;
begin
    if (public.mi_perfil()).rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede guardar citas';
    end if;
    if p_fecha is null or p_hora is null or p_hora !~ '^([01][0-9]|2[0-3]):[0-5][0-9]$' then
        raise invalid_parameter_value using message = 'Fecha u hora inválida';
    end if;
    if (p_fecha + p_hora::time) at time zone 'America/La_Paz' <= clock_timestamp() then
        raise invalid_parameter_value using message = 'La cita debe ser futura';
    end if;
    if p_id is null then
        insert into public.citas(id, paciente_id, fecha, hora, motivo)
        values (gen_random_uuid()::text, p_paciente_id, p_fecha, p_hora, trim(p_motivo));
    else
        select * into cita from public.citas where id = p_id for update;
        if not found or cita.estado <> 'PENDIENTE'
            or (cita.fecha + cita.hora::time) at time zone 'America/La_Paz' <= clock_timestamp() then
            raise exception using errcode = '23505', message = 'La cita ya no está pendiente o está vencida';
        end if;
        update public.citas set paciente_id = p_paciente_id, fecha = p_fecha, hora = p_hora, motivo = trim(p_motivo)
        where id = p_id;
    end if;
    return public.datos_medicos();
end;
$$;
commit;
