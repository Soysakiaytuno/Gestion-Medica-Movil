import { test } from 'node:test';
import assert from 'node:assert/strict';
import { crearHandler } from './index.ts';

const config = { firebaseProjectId: 'proyecto-test', supabaseUrl: 'https://datos.example', serviceKey: 'solo-servidor' };
const snapshot = { pacientes: [], citas: [] };
const perfil = (rol = 'PACIENTE', activo = true) => ({ fields: {
  rol: { stringValue: rol }, activo: { booleanValue: activo }, pacienteId: { stringValue: 'pac-propio' },
} });
const token = (cambios = {}) => ['header', Buffer.from(JSON.stringify({
  sub: 'usuario-cualquiera', aud: config.firebaseProjectId,
  iss: `https://securetoken.google.com/${config.firebaseProjectId}`, exp: Math.floor(Date.now() / 1000) + 300,
  ...cambios,
})).toString('base64url'), 'firma-que-debe-validar-firestore'].join('.');

function entorno({ documento = perfil(), firestoreStatus = 200, dbStatus = 200, fichas = [], fichasStatus = 200 } = {}) {
  const llamadas = [];
  const handler = crearHandler(config, async (url, options) => {
    llamadas.push({ url, options });
    if (url.startsWith('https://firestore.googleapis.com/')) return Response.json(documento, { status: firestoreStatus });
    if (url.startsWith(`${config.supabaseUrl}/rest/v1/pacientes`)) return Response.json(fichas, { status: fichasStatus });
    return Response.json(snapshot, { status: dbStatus });
  });
  const request = (operacion = 'datos_medicos', body = {}, authorization = `Bearer ${token()}`) =>
    handler(new Request(`https://edge.example/functions/v1/api-medica/${operacion}`, {
      method: 'POST', headers: authorization ? { Authorization: authorization } : {}, body: JSON.stringify(body),
    }));
  return { llamadas, request, handler };
}

test('usa UID de la sesión y rol de Firestore sin claim especial ni perfiles PostgreSQL', async () => {
  const env = entorno();
  const response = await env.request('datos_medicos', { uid: 'otro', rol: 'MEDICO', p_perfil: { rol: 'MEDICO' } });
  assert.equal(response.status, 200);
  const recibido = await response.json();
  assert.deepEqual(recibido, snapshot);
  assert.match(env.llamadas[0].url, /documents\/perfiles\/usuario-cualquiera$/);
  assert.match(env.llamadas[0].options.headers.Authorization, /^Bearer header\./);
  const rpc = JSON.parse(env.llamadas[1].options.body);
  assert.deepEqual(rpc.p_perfil, { uid: 'usuario-cualquiera',
    rol: 'PACIENTE', activo: true, paciente_id: 'pac-propio' });
  assert.deepEqual(rpc.p_datos, {});
  assert.equal(env.llamadas[1].options.headers.apikey, config.serviceKey);
  assert.equal(JSON.stringify(recibido).includes(config.serviceKey), false);
});

test('un UID decodificado no autoriza si Firestore rechaza la firma', async () => {
  const env = entorno({ firestoreStatus: 401 });
  assert.equal((await env.request()).status, 401);
  assert.equal(env.llamadas.length, 1);
});

test('sin token no consulta Firestore ni la base', async () => {
  const env = entorno();
  assert.equal((await env.request('datos_medicos', {}, '')).status, 401);
  assert.equal(env.llamadas.length, 0);
});

test('rechaza tokens vencidos o de otro proyecto', async () => {
  for (const cambios of [{ exp: 1 }, { aud: 'otro' }, { iss: 'https://ajeno.example' }]) {
    const env = entorno();
    assert.equal((await env.request('datos_medicos', {}, `Bearer ${token(cambios)}`)).status, 401);
    assert.equal(env.llamadas.length, 0);
  }
});

test('rechaza perfiles desactivados, ausentes y sin paciente vinculado', async () => {
  for (const options of [{ documento: perfil('PACIENTE', false) }, { firestoreStatus: 404 },
    { documento: { fields: { rol: { stringValue: 'PACIENTE' }, activo: { booleanValue: true } } } }]) {
    const env = entorno(options);
    assert.equal((await env.request()).status, 403);
    assert.equal(env.llamadas.length, 1);
  }
});

test('paciente no puede guardar ni eliminar aunque envíe rol MEDICO', async () => {
  for (const operation of ['guardar_cita', 'eliminar_cita', 'guardar_paciente', 'guardar_diagnostico', 'editar_diagnostico']) {
    const env = entorno();
    assert.equal((await env.request(operation, { rol: 'MEDICO' })).status, 403);
    assert.equal(env.llamadas.length, 1);
  }
});

test('respuesta de paciente ignora el pacienteId y perfil enviados por el cliente', async () => {
  const env = entorno();
  assert.equal((await env.request('responder_cita', { p_id: 'cita-1', p_estado: 'ACEPTADA',
    p_paciente_id: 'ajeno', p_perfil: { rol: 'MEDICO' } })).status, 200);
  const rpc = JSON.parse(env.llamadas[1].options.body);
  assert.deepEqual(rpc.p_datos, { p_id: 'cita-1', p_estado: 'ACEPTADA', p_motivo_rechazo: null });
  assert.equal(rpc.p_perfil.paciente_id, 'pac-propio');
});

test('rechazo de paciente reenvia p_motivo_rechazo e ignora pacienteId y perfil falsificados', async () => {
  const env = entorno();
  assert.equal((await env.request('responder_cita', {
    p_id: 'cita-1',
    p_estado: 'RECHAZADA',
    p_motivo_rechazo: 'No podré asistir',
    p_paciente_id: 'ajeno',
    p_perfil: { rol: 'MEDICO' },
  })).status, 200);
  const rpc = JSON.parse(env.llamadas[1].options.body);
  assert.equal(rpc.p_operacion, 'responder_cita');
  assert.deepEqual(rpc.p_datos, {
    p_id: 'cita-1',
    p_estado: 'RECHAZADA',
    p_motivo_rechazo: 'No podré asistir',
  });
  assert.equal(rpc.p_perfil.paciente_id, 'pac-propio');
});

test('médico guarda citas con ID nulo y no puede responder como paciente', async () => {
  const env = entorno({ documento: perfil('MEDICO') });
  assert.equal((await env.request('guardar_cita', { p_paciente_id: 'p', p_fecha: '2030-01-01',
    p_hora: '10:00', p_motivo: 'Demo' })).status, 200);
  const rpc = JSON.parse(env.llamadas[1].options.body);
  assert.equal(rpc.p_datos.p_id, null);
  assert.equal(rpc.p_perfil.paciente_id, null);
  assert.equal((await env.request('responder_cita', { p_id: 'c' })).status, 403);
});

test('fallos de servicios no filtran claves ni habilitan consultas sin perfil', async () => {
  const env = entorno({ firestoreStatus: 503 });
  assert.equal((await env.request()).status, 502);
  assert.equal(env.llamadas.length, 1);
  const db = entorno({ dbStatus: 409 });
  const result = await db.request();
  assert.equal(result.status, 409);
  assert.equal((await result.text()).includes(config.serviceKey), false);
});

const sinPerfil = { documento: { error: { code: 404, status: 'NOT_FOUND' } }, firestoreStatus: 404 };
const fichaCamila = { id: 'pac-camila', nombre: 'Camila', apellido_paterno: 'Catorceno', email: 'Camila@Example.com ' };
const tokenVerificado = (cambios = {}) =>
  `Bearer ${token({ email: 'camila@example.com', email_verified: true, ...cambios })}`;

test('cuenta sin perfil y con correo verificado se vincula con la ficha de ese correo', async () => {
  const env = entorno({ ...sinPerfil, fichas: [fichaCamila] });
  const response = await env.request('vincular_cuenta', { paciente_id: 'ajeno' }, tokenVerificado());
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { paciente_id: 'pac-camila', nombre: 'Camila Catorceno' });
  assert.equal(env.llamadas.length, 2);
  assert.match(env.llamadas[1].url, /\/rest\/v1\/pacientes\?select=id,nombre,apellido_paterno,email&email=ilike\.camila%40example\.com$/);
  assert.equal(env.llamadas[1].options.headers.apikey, config.serviceKey);
});

test('paciente vinculado por correo consulta solo sus datos y no modifica los del médico', async () => {
  const env = entorno({ ...sinPerfil, fichas: [fichaCamila] });
  assert.equal((await env.request('datos_medicos', {}, tokenVerificado())).status, 200);
  const rpc = JSON.parse(env.llamadas[2].options.body);
  assert.deepEqual(rpc.p_perfil, { uid: 'usuario-cualquiera',
    rol: 'PACIENTE', activo: true, paciente_id: 'pac-camila' });
  for (const operation of ['guardar_cita', 'eliminar_cita', 'guardar_paciente', 'guardar_diagnostico', 'editar_diagnostico']) {
    const otro = entorno({ ...sinPerfil, fichas: [fichaCamila] });
    assert.equal((await otro.request(operation, { rol: 'MEDICO' }, tokenVerificado())).status, 403);
    assert.equal(otro.llamadas.length, 2);
  }
});

test('sin correo verificado no se busca ninguna ficha', async () => {
  for (const cambios of [{ email_verified: false }, { email: undefined }]) {
    const env = entorno({ ...sinPerfil, fichas: [fichaCamila] });
    assert.equal((await env.request('vincular_cuenta', {}, tokenVerificado(cambios))).status, 403);
    assert.equal(env.llamadas.length, 1);
  }
});

test('sin una ficha con exactamente ese correo la cuenta no se vincula', async () => {
  for (const fichas of [[], [{ ...fichaCamila, email: 'otra@example.com' }],
    [fichaCamila, { ...fichaCamila, id: 'pac-duplicada' }]]) {
    const env = entorno({ ...sinPerfil, fichas });
    assert.equal((await env.request('vincular_cuenta', {}, tokenVerificado())).status, 403);
  }
  const caido = entorno({ ...sinPerfil, fichasStatus: 503 });
  assert.equal((await caido.request('vincular_cuenta', {}, tokenVerificado())).status, 502);
});

test('los comodines del correo se escapan en la búsqueda', async () => {
  const env = entorno({ ...sinPerfil, fichas: [{ ...fichaCamila, email: 'ana_maria%1@example.com' }] });
  const response = await env.request('vincular_cuenta', {},
    tokenVerificado({ email: 'Ana_Maria%1@example.com' }));
  assert.equal(response.status, 200);
  assert.match(env.llamadas[1].url, /email=ilike\.ana%5C_maria%5C%251%40example\.com$/);
});

test('cuentas con perfil en Firestore no usan vincular_cuenta', async () => {
  const env = entorno();
  assert.equal((await env.request('vincular_cuenta', {}, tokenVerificado())).status, 409);
  assert.equal(env.llamadas.length, 1);
});

test('rechaza métodos y operaciones desconocidas', async () => {
  const env = entorno();
  assert.equal((await env.handler(new Request('https://edge.example/api-medica/datos_medicos'))).status, 405);
  assert.equal((await env.request('ejecutar_sql')).status, 404);
  assert.equal((await env.request('eliminar_paciente')).status, 404);
  assert.equal(env.llamadas.length, 0);
});

test('registrar diagnóstico usa autor de la sesión e ignora permisos enviados por el cliente', async () => {
  const env = entorno({ documento: perfil('MEDICO') });
  const entrada = { p_id: 'diag-1', p_paciente_id: 'p', p_fecha: '2026-01-01',
    p_titulo: 'Control', p_descripcion: 'Visita', medico_uid: 'falso', rol: 'MEDICO' };
  assert.equal((await env.request('guardar_diagnostico', entrada)).status, 200);
  const rpc = JSON.parse(env.llamadas[1].options.body);
  assert.equal(rpc.p_operacion, 'guardar_diagnostico');
  assert.equal(rpc.p_perfil.uid, 'usuario-cualquiera');
  assert.deepEqual(Object.keys(rpc.p_datos), ['p_id','p_paciente_id','p_fecha','p_titulo','p_descripcion']);
  assert.equal(rpc.p_datos.p_id, 'diag-1');
});

test('edición de diagnóstico permite al médico y conserva versión sin aceptar autor falsificado', async () => {
  const env = entorno({ documento: perfil('MEDICO') });
  const body = { p_id: 'd', p_paciente_id: 'p', p_fecha: '2026-01-01', p_titulo: 'Corregido',
    p_descripcion: 'Detalle', p_version: 2, actualizado_por: 'falso', p_perfil: { rol: 'MEDICO' } };
  assert.equal((await env.request('editar_diagnostico', body)).status, 200);
  const rpc = JSON.parse(env.llamadas[1].options.body);
  assert.equal(rpc.p_operacion, 'editar_diagnostico');
  assert.equal(rpc.p_datos.p_version, 2);
  assert.equal(rpc.p_perfil.uid, 'usuario-cualquiera');
  assert.equal('actualizado_por' in rpc.p_datos, false);
  assert.equal('p_perfil' in rpc.p_datos, false);
});
