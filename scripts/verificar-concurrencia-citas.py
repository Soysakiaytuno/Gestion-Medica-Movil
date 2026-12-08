"""Ejecutar sobre un contenedor PostgreSQL efímero y vacío, nunca en producción."""
import subprocess
import time
from pathlib import Path

root = Path(__file__).resolve().parent.parent
base = ["docker", "exec", "-i", "appmedica-vencimiento-tests", "psql", "-U", "postgres", "-v", "ON_ERROR_STOP=1", "-At", "-c"]

def query(sql):
    result = subprocess.run(base + [sql], text=True, capture_output=True)
    if result.returncode:
        raise RuntimeError(result.stderr)
    return result.stdout.strip()

query("create role anon; create role authenticated; create role service_role; create schema auth; create function auth.jwt() returns jsonb language sql as $$ select '{}'::jsonb $$;")
for path in sorted((root / "supabase/migrations").glob("*.sql")):
    if "programar_vencimiento" not in path.name:
        query(path.read_text(encoding="utf-8"))
query((root / "supabase/tests/vencimiento_citas.sql").read_text(encoding="utf-8"))
query("""insert into public.pacientes(id,nombre,apellido_paterno,apellido_materno,ci,email,celular,fecha_nacimiento)
values ('race','Demo','Prueba','','99999990','race@example.org','70000000','2000-01-01');
insert into public.citas(id,paciente_id,fecha,hora,motivo)
values ('race','race',(clock_timestamp() at time zone 'America/La_Paz')::date+1,'12:00','Control');""")
accept = """select public.api_medica('responder_cita','{"uid":"demo","rol":"PACIENTE","activo":true,"paciente_id":"race"}','{"p_id":"race","p_estado":"ACEPTADA"}');"""

def transaction(sql):
    process = subprocess.Popen(base + ["begin; set application_name='race-test'; " + sql + " select pg_sleep(3); commit;"], text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    for _ in range(100):
        if query("select count(*) from pg_stat_activity where application_name='race-test' and wait_event='PgSleep'") == "1":
            return process
        if process.poll() is not None:
            raise RuntimeError(process.communicate()[1])
        time.sleep(.05)
    raise RuntimeError("No se observó la barrera de bloqueo")

def finish(process):
    _, error = process.communicate(timeout=15)
    if process.returncode:
        raise RuntimeError(error)

first = transaction(accept)
assert query("select public.vencer_citas(clock_timestamp()+interval '2 days');") == "0"
finish(first)
assert query("select estado from public.citas where id='race'") == "ACEPTADA"
query("update public.citas set estado='PENDIENTE' where id='race'")
first = transaction("select public.vencer_citas(clock_timestamp()+interval '2 days');")
second = subprocess.run(base + [accept], text=True, capture_output=True, timeout=15)
finish(first)
assert second.returncode != 0
assert query("select estado from public.citas where id='race'") == "RECHAZADA"
assert query("select count(*) from public.citas where id='race'") == "1"
print("PostgreSQL real: ambas carreras de aceptación/vencimiento y conservación de historia correctas.")
