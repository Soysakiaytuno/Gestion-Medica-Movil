begin;

insert into public.pacientes(id,nombre,apellido_paterno,apellido_materno,ci,email,celular,fecha_nacimiento)
values ('__justif','Prueba','Justificativo','','90234567','justif@example.org','70000000','2000-01-01');

insert into public.citas(id,paciente_id,fecha,hora,motivo,estado) values
('__justif_rechazar','__justif',current_date + 2,'10:00','Control rechazo','PENDIENTE'),
('__justif_aceptar','__justif',current_date + 2,'11:00','Control aceptar','PENDIENTE'),
('__justif_vencida','__justif','2000-01-01','10:00','Control vencida','PENDIENTE');

set local role authenticated;
do $$ begin
    begin
        perform public.responder_cita('__justif_rechazar', 'RECHAZADA', 'Motivo');
        raise exception 'FALLO: cliente accedió directamente a responder_cita';
    exception when insufficient_privilege then null; end;
end; $$;

set local role service_role;
do $$
declare
    paciente jsonb := '{"uid":"prueba-justif","rol":"PACIENTE","activo":true,"paciente_id":"__justif"}';
    datos jsonb;
    motivo_guardado text;
begin
    -- Rechazo sin justificativo, vacío o solo espacios debe fallar con invalid_parameter_value.
    begin
        perform public.api_medica('responder_cita', paciente, '{"p_id":"__justif_rechazar","p_estado":"RECHAZADA"}');
        raise exception 'FALLO: permitió rechazo sin p_motivo_rechazo';
    exception when invalid_parameter_value then null; end;

    begin
        perform public.api_medica('responder_cita', paciente, '{"p_id":"__justif_rechazar","p_estado":"RECHAZADA","p_motivo_rechazo":""}');
        raise exception 'FALLO: permitió rechazo con justificativo vacío';
    exception when invalid_parameter_value then null; end;

    begin
        perform public.api_medica('responder_cita', paciente, '{"p_id":"__justif_rechazar","p_estado":"RECHAZADA","p_motivo_rechazo":"     "}');
        raise exception 'FALLO: permitió rechazo con justificativo solo de espacios';
    exception when invalid_parameter_value then null; end;

    begin
        perform public.api_medica('responder_cita', paciente, E'{"p_id":"__justif_rechazar","p_estado":"RECHAZADA","p_motivo_rechazo":"\\n\\t "}');
        raise exception 'FALLO: permitió rechazo con justificativo solo de saltos y tabulaciones';
    exception when invalid_parameter_value then null; end;

    if (select estado from public.citas where id = '__justif_rechazar') <> 'PENDIENTE'
        or (select motivo_rechazo from public.citas where id = '__justif_rechazar') is not null then
        raise exception 'FALLO: los intentos inválidos modificaron la cita';
    end if;

    -- Rechazo con justificativo válido recorta espacios y persiste en public.citas y en datos_medicos.
    datos := public.api_medica('responder_cita', paciente,
        '{"p_id":"__justif_rechazar","p_estado":"RECHAZADA","p_motivo_rechazo":"  No podré asistir por viaje  "}');
    if (select estado from public.citas where id = '__justif_rechazar') <> 'RECHAZADA'
        or (select motivo_rechazo from public.citas where id = '__justif_rechazar') <> 'No podré asistir por viaje' then
        raise exception 'FALLO: no se guardó el justificativo recortado';
    end if;
    select c->>'motivo_rechazo' into motivo_guardado
    from jsonb_array_elements(datos->'citas') c
    where c->>'id' = '__justif_rechazar';
    if motivo_guardado <> 'No podré asistir por viaje' then
        raise exception 'FALLO: datos_medicos no expuso motivo_rechazo';
    end if;

    -- Aceptar deja motivo_rechazo nulo aunque se envíe texto residual.
    perform public.api_medica('responder_cita', paciente,
        '{"p_id":"__justif_aceptar","p_estado":"ACEPTADA","p_motivo_rechazo":"Ignorar"}');
    if (select estado from public.citas where id = '__justif_aceptar') <> 'ACEPTADA'
        or (select motivo_rechazo from public.citas where id = '__justif_aceptar') is not null then
        raise exception 'FALLO: aceptar no dejó motivo_rechazo nulo';
    end if;

    -- Cita vencida vence automáticamente sin exigir justificativo y mantiene motivo_rechazo nulo.
    perform public.api_medica('responder_cita', paciente,
        '{"p_id":"__justif_vencida","p_estado":"RECHAZADA"}');
    if (select estado from public.citas where id = '__justif_vencida') <> 'RECHAZADA'
        or (select motivo_rechazo from public.citas where id = '__justif_vencida') is not null then
        raise exception 'FALLO: vencimiento automático alteró motivo_rechazo o estado';
    end if;
end; $$;
reset role;

rollback;
select 'Comprobaciones de justificativo de rechazo completadas' as resultado;
