# Despliegue de vencimiento de citas

Estado: preparado y probado localmente. Producción pendiente de revisión, aprobación y verificación.

## Antes de aplicar SQL

Iniciar sesión en Supabase Dashboard, organización Moviles, proyecto AppMedica.
En Database > Migrations revisar la lista. En SQL Editor ejecutar únicamente estas consultas de lectura
y compartir los resultados con el administrador, sin claves ni datos de pacientes:

```sql
select to_regclass('supabase_migrations.schema_migrations');
-- Ejecutar la siguiente solo si existe esa tabla:
select version, name from supabase_migrations.schema_migrations order by version;
select version();
select name, installed_version from pg_available_extensions where name = 'pg_cron';
select to_regclass('public.diagnosticos'), to_regclass('cron.job');
select pg_get_functiondef('public.datos_medicos()'::regprocedure);
select pg_get_functiondef('public.responder_cita(text,text)'::regprocedure);
select pg_get_functiondef('public.guardar_cita(text,text,date,text,text)'::regprocedure);
```

La ausencia de historial registrado no demuestra que falten tablas o funciones.
Comparar el esquema remoto con las migraciones 202611240001 hasta 202612070003.
El administrador debe confirmar la línea base antes de registrar versiones o aplicar migraciones.
Conservar respaldo y probar primero en un proyecto de staging.

## Orden aprobado de despliegue

1. Tras confirmar requisitos previos y recibir aprobación, aplicar
   `202612070004_vencimiento_citas.sql` una sola vez con el rol propietario.
   Incluye una renombrada que exige que la versión anterior esté identificada.
2. Verificar en staging la consulta con JWT de médico y paciente, así como una
   aceptación vencida. La respuesta será HTTP 200 con cita RECHAZADA, para conservar
   el cambio en la transacción. Android informa que la aceptación fue bloqueada.
3. Tras aprobación del administrador, habilitar pg_cron y aplicar
   `202612070005_programar_vencimiento.sql`. La tarea debe ejecutarse como el propietario
   autorizado de las funciones, nunca como anon ni authenticated.
4. Verificar `select jobid, jobname, schedule, active from cron.job where jobname = 'appmedica-vencer-citas';`
   y consultar `cron.job_run_details` después de dos minutos.
5. Publicar Android después de verificar el backend. Las firmas de la Edge Function
   se conservan, por lo que esta tarea no requiere desplegarla de nuevo.
6. Verificar con dos cuentas y dos dispositivos que una pendiente de prueba vence,
   llega como rechazada a ambos y aparece en Rechazadas. Usar fichas demo autorizadas.
   Confirmar que una aceptada histórica conserva su estado y queda almacenada.

## Operación y límites

- El reloj SQL usa America/La_Paz y clock_timestamp después del bloqueo de fila.
- El proceso selecciona pendientes vencidas con FOR UPDATE SKIP LOCKED.
  Una aceptación ya confirmada conserva ACEPTADA. Una fila retenida por otra transacción
  se revisa en una ejecución posterior. La respuesta del paciente bloquea la fila y vuelve
  a comprobar la hora antes de decidir.
- La función de vencimiento y la función de instantánea interna tienen EXECUTE revocado
  para public, anon, authenticated y service_role. La RPC existente continúa siendo
  la entrada de la Edge Function con el perfil verificado.
- Android conserva la última copia confirmada si falla la conexión. Filtrar por tiempo
  no escribe estados en Room. Antes de recibir servidor_ahora usa el reloj del dispositivo
  únicamente para la visualización en zona Bolivia.
- La actualización ocurre al volver al primer plano y cada 30 segundos mientras la app
  está visible. Con la app cerrada, cron continúa operando en el servidor.
- La prueba de SQL embebida no ejecuta pg_cron. La extensión y los permisos del job
  deben comprobarse en staging y producción.

## Pruebas locales reproducibles

- Ejecutar `node scripts/verificar-sql.cjs <ruta-a-@electric-sql/pglite>` para aplicar
  la línea base y probar vencimiento en Bolivia con fecha controlada, permisos e idempotencia.
- Para concurrencia, iniciar un PostgreSQL 17 desechable sin puertos publicados, llamado
  `appmedica-vencimiento-tests`, y ejecutar `python scripts/verificar-concurrencia-citas.py`.
  Requiere una base vacía. Crea exclusivamente datos demo dentro de ese contenedor.
- Ejecutar `:app:testDebugUnitTest` y `:app:connectedDebugAndroidTest` con JDK 21.
  Las pruebas nuevas inyectan el tiempo y no alteran el reloj del teléfono.
