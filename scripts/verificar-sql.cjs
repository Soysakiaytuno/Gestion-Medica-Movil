const { readFileSync } = require('node:fs');
const { resolve } = require('node:path');
const { PGlite } = require(process.argv[2] || '@electric-sql/pglite');

async function main() {
  const db = new PGlite();
  try {
    await db.exec(`
      create role anon;
      create role authenticated;
      create role service_role bypassrls;
      alter default privileges in schema public grant select on tables to service_role;
      create schema auth;
      create function auth.jwt() returns jsonb language sql stable as
        $$ select coalesce(nullif(current_setting('request.jwt.claims', true), ''), '{}')::jsonb $$;
      grant usage on schema auth to anon, authenticated;
      grant execute on function auth.jwt() to anon, authenticated;
    `);
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202611240001_datos_medicos.sql'), 'utf8'));
    await db.exec(`insert into public.pacientes(id,nombre,apellido_paterno,apellido_materno,ci,email,celular,fecha_nacimiento)
      values ('__pre_migracion','Antes','Demo','Prueba','89999999','previo@example.com','70000000','2000-01-01');`);
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202611240002_perfiles_firestore.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202611240003_limpieza_y_apellido_opcional.sql'), 'utf8'));
    await db.exec(`update public.pacientes set diagnosticos = '[
      {"id":"demo","fecha":"01/10/2026","titulo":"Primero","descripcion":"Visita anterior"},
      {"id":"demo","fecha":"2026-11-01","titulo":"Segundo","descripcion":"Otra visita"}]'::jsonb
      where id = '__pre_migracion';`);
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202612070001_historial_diagnosticos.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202612070002_editar_diagnosticos.sql'), 'utf8'));
    const migrados = await db.query("select fecha::text, titulo from public.diagnosticos order by fecha");
    if (JSON.stringify(migrados.rows) !== JSON.stringify([
      { fecha: '2026-10-01', titulo: 'Primero' }, { fecha: '2026-11-01', titulo: 'Segundo' }
    ])) throw new Error('No se conservaron los diagnósticos heredados');
    const columnas = await db.query("select 1 from information_schema.columns where table_schema='public' and table_name='pacientes' and column_name='diagnosticos'");
    if (columnas.rows.length) throw new Error('Quedó la columna JSON de diagnósticos');
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/permisos_firestore.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/diagnosticos.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/editar_diagnosticos.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202612070003_respuesta_medica_separada.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/permisos_firestore.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/diagnosticos.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/editar_diagnosticos.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202612070004_vencimiento_citas.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/vencimiento_citas.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202612080001_recetas_tablas.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202612080002_recetas_operaciones.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/recetas.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/vencimiento_citas.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/permisos_firestore.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/migrations/202612080003_justificativo_rechazo_cita.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/justificativo_rechazo.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/recetas.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/vencimiento_citas.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/permisos_firestore.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/diagnosticos.sql'), 'utf8'));
    await db.exec(readFileSync(resolve(__dirname, '../supabase/tests/editar_diagnosticos.sql'), 'utf8'));
    const tipos = await db.query('select count(*)::int as cantidad from public.tipos_medicamento');
    if (tipos.rows[0].cantidad !== 12) throw new Error('No se sembraron los tipos de medicamento');
    const result = await db.query('select count(*)::int as cantidad from public.pacientes');
    if (result.rows[0].cantidad !== 1) throw new Error('La migración no conservó los datos previos o las pruebas dejaron datos');
    console.log('SQL válido: contrato existente y separado compatibles, edición exclusiva de médicos y versiones, historial normalizado, recetas con horarios y reglas de edición, conservación de datos, RPC interna, roles de Firestore, apellido opcional, transiciones y rollback verificados en PostgreSQL local.');
  } finally { await db.close(); }
}
main().catch(error => { console.error(error.code, error.message); process.exitCode = 1; });
