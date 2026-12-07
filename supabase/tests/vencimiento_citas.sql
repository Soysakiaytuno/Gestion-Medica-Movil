begin;
insert into public.pacientes(id,nombre,apellido_paterno,apellido_materno,ci,email,celular,fecha_nacimiento)
values ('__vence','Prueba','Tiempo','','90123456','vence@example.org','70000000','2000-01-01'),
       ('__ajeno','Otro','Paciente','','90123457','ajeno@example.org','70000000','2000-01-01');
insert into public.citas(id,paciente_id,fecha,hora,motivo,estado) values
('ayer','__vence','2030-01-01','23:59','Control','PENDIENTE'),
('pasada','__vence','2030-01-02','09:59','Control','PENDIENTE'),
('exacta','__vence','2030-01-02','10:00','Control','PENDIENTE'),
('hoy_futura','__vence','2030-01-02','10:01','Control','PENDIENTE'),
('futura','__vence','2030-01-03','10:00','Control','PENDIENTE'),
('aceptada','__vence','2030-01-01','10:00','Control','ACEPTADA'),
('manual','__vence','2030-01-01','10:00','Control','RECHAZADA'),
('ajena','__ajeno','2030-01-01','10:00','Control','PENDIENTE');
do $$
begin
    if public.vencer_citas('2030-01-02 14:00:00+00','__vence') <> 3 then raise exception 'Límite Bolivia incorrecto'; end if;
    if public.vencer_citas('2030-01-02 14:00:00+00','__vence') <> 0 then raise exception 'No idempotente'; end if;
    if (select estado from public.citas where id='aceptada') <> 'ACEPTADA'
        or (select estado from public.citas where id='manual') <> 'RECHAZADA'
        or (select estado from public.citas where id='futura') <> 'PENDIENTE'
        or (select estado from public.citas where id='hoy_futura') <> 'PENDIENTE'
        or (select estado from public.citas where id='ajena') <> 'PENDIENTE'
        or (select count(*) from public.citas where paciente_id='__vence') <> 7 then
        raise exception 'Se alteró historia o aislamiento';
    end if;
end;
$$;
insert into public.citas(id,paciente_id,fecha,hora,motivo)
values ('aceptacion_vencida','__vence','2000-01-01','10:00','Control');
set local role service_role;
select public.api_medica('responder_cita','{"uid":"prueba","rol":"PACIENTE","activo":true,"paciente_id":"__vence"}',
    '{"p_id":"aceptacion_vencida","p_estado":"ACEPTADA"}');
set local role none;
do $$
begin
    if (select estado from public.citas where id='aceptacion_vencida') <> 'RECHAZADA' then
        raise exception 'Se aceptó una cita vencida';
    end if;
end;
$$;
set local role authenticated;
do $$ begin
    begin
        perform public.vencer_citas();
        raise exception 'Acceso cliente a vencimiento';
    exception when insufficient_privilege then null; end;
end; $$;
rollback;
