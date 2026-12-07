begin;
insert into public.pacientes(id,nombre,apellido_paterno,ci,email,celular,fecha_nacimiento)
values ('__editar','Ana','Prueba','99900003','editar@example.com','70000000','2000-01-01');
set local role authenticated;
do $$ begin
    begin
        perform public.editar_diagnostico('d','__editar','2026-01-01','Título','Descripción',1);
        raise exception 'FALLO: edición directa permitida';
    exception when insufficient_privilege then null; end;
end; $$;
set local role service_role;
do $$
declare
    medico jsonb := '{"uid":"autor","rol":"MEDICO","activo":true}';
    paciente jsonb := '{"uid":"paciente","rol":"PACIENTE","activo":true,"paciente_id":"__editar"}';
    entrada jsonb := '{"p_id":"__editar_d","p_paciente_id":"__editar","p_fecha":"2026-01-01","p_titulo":"Original","p_descripcion":"Descripción","p_version":1}';
    cambios jsonb; datos jsonb; d jsonb;
begin
    perform public.api_medica('guardar_diagnostico',medico,entrada);
    cambios := entrada || '{"p_titulo":"Corregido","p_fecha":"2026-02-01"}';
    begin
        perform public.api_medica('editar_diagnostico',paciente,cambios);
        raise exception 'FALLO: paciente editó un diagnóstico';
    exception when insufficient_privilege then null; end;
    begin
        perform public.api_medica('editar_diagnostico',medico,cambios || '{"p_paciente_id":"otro"}');
        raise exception 'FALLO: cambió de paciente';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('editar_diagnostico',medico,cambios || '{"p_fecha":"2999-01-01"}');
        raise exception 'FALLO: fecha futura';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('editar_diagnostico',medico,cambios || '{"p_titulo":" "}');
        raise exception 'FALLO: título vacío';
    exception when check_violation then null; end;
    -- Cualquier médico activo puede corregirlo; el autor original se conserva.
    medico := medico || '{"uid":"editor"}';
    perform public.api_medica('editar_diagnostico',medico,cambios);
    perform public.api_medica('editar_diagnostico',medico,cambios);
    datos := public.api_medica('datos_medicos',paciente,'{}');
    d := coalesce(datos->'diagnosticos', datos->'pacientes'->0->'diagnosticos')->0;
    if jsonb_array_length(coalesce(datos->'diagnosticos', datos->'pacientes'->0->'diagnosticos')) <> 1
        or d->>'titulo' <> 'Corregido' or d->>'fecha' <> '2026-02-01' or d->>'version' <> '2'
        or coalesce(d->>'medico_uid',d->>'medicoUid') <> 'autor' then raise exception 'FALLO: edición, versión o conservación del autor'; end if;
    begin
        perform public.api_medica('editar_diagnostico',medico,cambios || '{"p_titulo":"Edición obsoleta"}');
        raise exception 'FALLO: sobreescritura concurrente';
    exception when unique_violation then null; end;
end; $$;
reset role;
do $$ begin
    if not exists(select 1 from public.diagnosticos where id='__editar_d' and actualizado_por='editor'
        and actualizado_en is not null) then raise exception 'FALLO: no guardó el editor'; end if;
end; $$;
rollback;
