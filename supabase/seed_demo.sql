-- Opcional, solo datos ficticios. Ejecutar después de la migración de diagnósticos.
insert into public.pacientes (
    id, nombre, apellido_paterno, apellido_materno, ci, email, celular, fecha_nacimiento
) values (
    'paciente-josue-01', 'Josue', 'Balbontin', 'Perez', '8493021',
    'josue.balbontin@email.com', '70012345', '1999-05-14'
) on conflict (id) do nothing;
insert into public.diagnosticos(id,paciente_id,fecha,titulo,descripcion)
select 'diag-demo-1', 'paciente-josue-01', '2026-10-01', 'Control demo', 'Ejemplo académico ficticio'
where not exists (select 1 from public.diagnosticos where paciente_id = 'paciente-josue-01')
on conflict (id) do nothing;
