-- Requiere revisión del administrador y pg_cron disponible en el proyecto.
begin;
create extension if not exists pg_cron with schema pg_catalog;
select cron.schedule('appmedica-vencer-citas', '* * * * *', 'select public.vencer_citas();');
commit;
