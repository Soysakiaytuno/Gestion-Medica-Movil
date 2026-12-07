-- Aplicar después de las tres migraciones 20261124. La transacción conserva el historial.
begin;
create table public.diagnosticos (
    id text primary key check (length(trim(id)) > 0),
    paciente_id text not null references public.pacientes(id) on delete restrict,
    fecha date not null,
    titulo text not null check (length(trim(titulo)) between 1 and 200),
    descripcion text not null check (length(trim(descripcion)) between 1 and 10000),
    medico_uid text, -- NULL solo para registros antiguos cuyo autor se desconoce.
    creado_en timestamptz not null default now()
);
create index diagnosticos_paciente_fecha on public.diagnosticos(paciente_id, fecha desc, creado_en desc, id);
alter table public.diagnosticos enable row level security;
revoke all on public.diagnosticos from public, anon, authenticated;

-- ID estable incluso si el JSON antiguo repite IDs entre pacientes.
-- Fechas heredadas admitidas: AAAA-MM-DD y DD/MM/AAAA. Una fecha inválida
-- cancela toda la migración: nunca se descarta silenciosamente el historial.
insert into public.diagnosticos(id, paciente_id, fecha, titulo, descripcion)
select 'legado-' || md5(p.id || ':' || d.pos::text), p.id,
    case when d.valor->>'fecha' ~ '^\d{2}/\d{2}/\d{4}$'
         then (substring(d.valor->>'fecha',7,4) || '-' || substring(d.valor->>'fecha',4,2) || '-' || substring(d.valor->>'fecha',1,2))::date
         else (d.valor->>'fecha')::date end,
    d.valor->>'titulo', d.valor->>'descripcion'
from public.pacientes p cross join lateral jsonb_array_elements(p.diagnosticos) with ordinality d(valor,pos);

alter table public.pacientes drop column diagnosticos;

-- JSON es únicamente el contrato de transporte; el historial se lee de su tabla.
create or replace function public.datos_medicos() returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil();
begin
    if perfil.uid is null then raise insufficient_privilege using message = 'Perfil no autorizado'; end if;
    return jsonb_build_object(
        'pacientes', (select coalesce(jsonb_agg(to_jsonb(p) || jsonb_build_object(
            'diagnosticos', (select coalesce(jsonb_agg(jsonb_build_object(
                'id', d.id, 'fecha', d.fecha, 'titulo', d.titulo, 'descripcion', d.descripcion,
                'medicoUid', d.medico_uid) order by d.fecha desc, d.creado_en desc, d.id), '[]')
                from public.diagnosticos d where d.paciente_id = p.id)
            ) order by p.nombre, p.id), '[]')
            from public.pacientes p where perfil.rol = 'MEDICO' or p.id = perfil.paciente_id),
        'citas', (select coalesce(jsonb_agg(to_jsonb(c) order by c.fecha, c.hora, c.id), '[]')
            from public.citas c where perfil.rol = 'MEDICO' or c.paciente_id = perfil.paciente_id)
    );
end;
$$;

create function public.guardar_diagnostico(p_id text, p_paciente_id text, p_fecha date,
    p_titulo text, p_descripcion text) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil(); existente public.diagnosticos;
begin
    if perfil.rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede registrar diagnósticos';
    end if;
    if p_fecha is null or p_fecha > (now() at time zone 'America/La_Paz')::date
       or p_fecha < (select fecha_nacimiento from public.pacientes where id = p_paciente_id) then
        raise invalid_parameter_value using message = 'Fecha de atención inválida';
    end if;
    -- Solo se agregan registros. Un reintento con el mismo ID y contenido es seguro.
    insert into public.diagnosticos(id,paciente_id,fecha,titulo,descripcion,medico_uid)
    values(p_id,p_paciente_id,p_fecha,trim(p_titulo),trim(p_descripcion),perfil.uid)
    on conflict(id) do nothing;
    select * into existente from public.diagnosticos where id = p_id;
    if existente.paciente_id is distinct from p_paciente_id or existente.fecha is distinct from p_fecha
        or existente.titulo is distinct from trim(p_titulo) or existente.descripcion is distinct from trim(p_descripcion)
        or existente.medico_uid is distinct from perfil.uid then
        raise unique_violation using message = 'El diagnóstico ya existe con otros datos';
    end if;
    return public.datos_medicos();
end;
$$;
revoke all on function public.guardar_diagnostico(text,text,date,text,text) from public, anon, authenticated, service_role;

create or replace function public.guardar_paciente(p_paciente jsonb) returns jsonb
language plpgsql security definer set search_path = '' as $$
begin
    if (public.mi_perfil()).rol is distinct from 'MEDICO' then
        raise insufficient_privilege using message = 'Solo el médico puede guardar pacientes';
    end if;
    insert into public.pacientes(id, nombre, apellido_paterno, apellido_materno, ci, email, celular, fecha_nacimiento)
    values (p_paciente->>'id', trim(p_paciente->>'nombre'), trim(p_paciente->>'apellido_paterno'),
        coalesce(trim(p_paciente->>'apellido_materno'), ''), trim(p_paciente->>'ci'), trim(p_paciente->>'email'),
        trim(p_paciente->>'celular'), (p_paciente->>'fecha_nacimiento')::date)
    on conflict (id) do update set nombre = excluded.nombre, apellido_paterno = excluded.apellido_paterno,
        apellido_materno = excluded.apellido_materno, ci = excluded.ci, email = excluded.email,
        celular = excluded.celular, fecha_nacimiento = excluded.fecha_nacimiento;
    return public.datos_medicos();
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
