-- Tras las cuatro migraciones. No deja datos de prueba.
begin;
insert into public.pacientes(id,nombre,apellido_paterno,ci,email,celular,fecha_nacimiento)
values ('__diag_a','Ana','Prueba','99900001','diag-a@example.com','70000000','2000-01-01'),
       ('__diag_b','Otro','Prueba','99900002','diag-b@example.com','70000000','2000-01-01');
set local role authenticated;
do $$ begin
    begin
        perform count(*) from public.diagnosticos;
        raise exception 'FALLO: lectura directa de diagnósticos';
    exception when insufficient_privilege then null; end;
    begin
        perform public.guardar_diagnostico('intruso','__diag_a','2026-01-01','Título','Descripción');
        raise exception 'FALLO: llamada directa de diagnóstico';
    exception when insufficient_privilege then null; end;
end; $$;
set local role service_role;
do $$
declare
    medico jsonb := '{"uid":"medico-real","rol":"MEDICO","activo":true}';
    paciente jsonb := '{"uid":"paciente","rol":"PACIENTE","activo":true,"paciente_id":"__diag_a"}';
    entrada jsonb := '{"p_id":"__diag_1","p_paciente_id":"__diag_a","p_fecha":"2026-01-01","p_titulo":" Primero ","p_descripcion":" Visita uno "}';
    datos jsonb; historial jsonb;
begin
    begin
        perform public.api_medica('guardar_diagnostico',paciente,entrada);
        raise exception 'FALLO: paciente creó un diagnóstico';
    exception when insufficient_privilege then null; end;
    perform public.api_medica('guardar_diagnostico',medico,entrada);
    perform public.api_medica('guardar_diagnostico',medico,entrada); -- Reintento idéntico.
    perform public.api_medica('guardar_diagnostico',medico,entrada || '{"p_id":"__diag_2","p_fecha":"2026-02-01","p_titulo":"Segundo"}');
    perform public.api_medica('guardar_diagnostico',medico,entrada || '{"p_id":"__diag_otro","p_paciente_id":"__diag_b"}');
    -- Guardar la ficha no borra ni cambia el historial aunque el cliente envíe JSON.
    perform public.api_medica('guardar_paciente',medico,'{"p_paciente":{"id":"__diag_a",
      "nombre":"Ana","apellido_paterno":"Prueba","ci":"99900001","email":"diag-a@example.com",
      "celular":"70000000","fecha_nacimiento":"2000-01-01","diagnosticos":[]}}');
    datos := public.api_medica('datos_medicos',paciente,'{}');
    historial := coalesce(datos->'diagnosticos', datos->'pacientes'->0->'diagnosticos');
    if jsonb_array_length(datos->'pacientes') <> 1 or jsonb_array_length(historial) <> 2
        or historial->0->>'titulo' <> 'Segundo' or historial->1->>'titulo' <> 'Primero'
        or coalesce(historial->0->>'medico_uid', historial->0->>'medicoUid') <> 'medico-real' then
        raise exception 'FALLO: historial completo, autor, orden o aislamiento';
    end if;
    if datos ? 'diagnosticos' and ((datos->'pacientes'->0) ? 'diagnosticos' or historial->0->>'paciente_id' <> '__diag_a') then
        raise exception 'FALLO: respuesta no separada o historial ajeno';
    end if;
    begin
        perform public.api_medica('guardar_diagnostico',medico,entrada || '{"p_titulo":"Sobrescrito"}');
        raise exception 'FALLO: se sobrescribió el historial';
    exception when unique_violation then null; end;
    begin
        perform public.api_medica('guardar_diagnostico',medico,entrada || '{"p_id":"futuro","p_fecha":"2999-01-01"}');
        raise exception 'FALLO: fecha futura';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_diagnostico',medico,entrada || '{"p_id":"antes","p_fecha":"1999-01-01"}');
        raise exception 'FALLO: fecha anterior al nacimiento';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_diagnostico',medico,entrada || '{"p_id":"vacio","p_titulo":" "}');
        raise exception 'FALLO: título vacío';
    exception when check_violation then null; end;
    begin
        perform public.api_medica('guardar_diagnostico',medico,entrada || '{"p_id":"huerfano","p_paciente_id":"no-existe"}');
        raise exception 'FALLO: diagnóstico sin paciente';
    exception when foreign_key_violation then null; end;
end; $$;
reset role;
rollback;
