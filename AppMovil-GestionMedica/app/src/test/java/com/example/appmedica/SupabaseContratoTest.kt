package com.example.appmedica

import com.example.appmedica.data.remote.*
import com.example.appmedica.model.EstadoCita
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SupabaseContratoTest {
    @Test fun retrofitEnviaLaSesionFirebaseALaFuncionConElIdNulo() = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("/functions/v1/api-medica/guardar_cita", request.url.encodedPath)
            assertEquals("Bearer token-firebase-normal", request.header("Authorization"))
            val buffer = Buffer()
            request.body!!.writeTo(buffer)
            val body = JsonParser.parseString(buffer.readUtf8()).asJsonObject
            assertTrue(body["p_id"].isJsonNull)
            assertFalse(body.has("rol"))
            assertFalse(body.has("p_perfil"))
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"pacientes":[],"citas":[],"diagnosticos":[]}""".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://demo.example/").client(client)
            .addConverterFactory(GsonConverterFactory.create(SupabaseJson.gson)).build().create(SupabaseApi::class.java)
        val datos = api.guardarCita("Bearer token-firebase-normal",
            GuardarCitaPeticion(null, "p", "2030-01-01", "10:00", "Control"))
        assertTrue(datos.citas.isEmpty())
    }

    @Test fun crearCitaIncluyeIdNuloParaResolverLaFirmaRpc() {
        val body = GuardarCitaPeticion(null, "pac-1", "2030-01-01", "10:00", "Control")
        val json = JsonParser.parseString(SupabaseJson.gson.toJson(body)).asJsonObject
        assertTrue(json.has("p_id"))
        assertTrue(json["p_id"].isJsonNull)
        assertEquals("pac-1", json["p_paciente_id"].asString)
    }

    @Test fun respuestaSeMapeaAEntidadesConFechaYHoraDelServidor() {
        val json = """{"pacientes":[{"id":"p","nombre":"Demo","apellido_paterno":"Uno",
            "apellido_materno":"Dos","ci":"12345678","email":"demo@example.com","celular":"70012345",
            "fecha_nacimiento":"2000-02-29"}],
            "citas":[{"id":"c","paciente_id":"p","fecha":"2030-01-01","hora":"10:00",
            "motivo":"Control","estado":"ACEPTADA"},
            {"id":"c2","paciente_id":"p","fecha":"2030-01-02","hora":"11:00",
            "motivo":"Seguimiento","estado":"RECHAZADA","motivo_rechazo":"Viaje programado"}],"diagnosticos":[{"id":"d","paciente_id":"p","fecha":"2026-01-01",
            "titulo":"Control","descripcion":"Consulta","version":2,"creado_en":"2026-01-01T00:00:00Z"}]}"""
        val datos = SupabaseJson.gson.fromJson(json, DatosMedicosDto::class.java)
        assertEquals("Uno", datos.pacientes.single().toEntity().apellidoPaterno)
        assertEquals("2000-02-29", datos.pacientes.single().toEntity().fechaNacimiento)
        assertEquals(2, datos.citas.size)
        assertEquals("p", datos.citas[0].toEntity().pacienteId)
        assertEquals(EstadoCita.ACEPTADA, datos.citas[0].toEntity().estado)
        assertNull(datos.citas[0].toEntity().motivoRechazo)
        assertEquals(EstadoCita.RECHAZADA, datos.citas[1].toEntity().estado)
        assertEquals("Viaje programado", datos.citas[1].toEntity().motivoRechazo)
        assertEquals("p", datos.diagnosticos.single().toEntity().pacienteId)
        assertEquals(2, datos.diagnosticos.single().toEntity().version)
    }

    @Test fun vincularCuentaLlamaALaFuncionYMapeaLaFichaDelPaciente() = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("/functions/v1/api-medica/vincular_cuenta", request.url.encodedPath)
            assertEquals("Bearer token-firebase-normal", request.header("Authorization"))
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"paciente_id":"pac-1","nombre":"Camila Catorceno"}"""
                    .toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://demo.example/").client(client)
            .addConverterFactory(GsonConverterFactory.create(SupabaseJson.gson)).build().create(SupabaseApi::class.java)
        val ficha = api.vincularCuenta("Bearer token-firebase-normal")
        assertEquals("pac-1", ficha.pacienteId)
        assertEquals("Camila Catorceno", ficha.nombre)
    }

    @Test fun respuestaDePacienteNoPermiteEnviarPacienteIdNiCamposDeLaCita() {
        val json = JsonParser.parseString(SupabaseJson.gson.toJson(
            ResponderCitaPeticion("c", EstadoCita.RECHAZADA))).asJsonObject
        assertEquals(setOf("p_id", "p_estado", "p_motivo_rechazo"), json.keySet())
        assertEquals("RECHAZADA", json["p_estado"].asString)
        assertTrue(json["p_motivo_rechazo"].isJsonNull)
    }

    @Test fun rechazoDePacienteEnviaMotivoRechazoSinPacienteIdNiPerfil() = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("/functions/v1/api-medica/responder_cita", request.url.encodedPath)
            assertEquals("Bearer token", request.header("Authorization"))
            val buffer = Buffer()
            request.body!!.writeTo(buffer)
            val json = JsonParser.parseString(buffer.readUtf8()).asJsonObject
            assertEquals(setOf("p_id", "p_estado", "p_motivo_rechazo"), json.keySet())
            assertEquals("c1", json["p_id"].asString)
            assertEquals("RECHAZADA", json["p_estado"].asString)
            assertEquals("Imposible asistir", json["p_motivo_rechazo"].asString)
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"pacientes":[],"citas":[{"id":"c1","paciente_id":"p1","fecha":"2030-01-01","hora":"10:00","motivo":"Control","estado":"RECHAZADA","motivo_rechazo":"Imposible asistir"}]}""".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://demo.example/").client(client)
            .addConverterFactory(GsonConverterFactory.create(SupabaseJson.gson)).build().create(SupabaseApi::class.java)
        val datos = api.responderCita("Bearer token", ResponderCitaPeticion("c1", EstadoCita.RECHAZADA, "Imposible asistir"))
        assertEquals("Imposible asistir", datos.citas.single().toEntity().motivoRechazo)
    }
    @Test fun registrarDiagnosticoEnviaPacienteFechaYContenidoSinFalsificarAutor() = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("/functions/v1/api-medica/guardar_diagnostico", request.url.encodedPath)
            assertEquals("Bearer token", request.header("Authorization"))
            val buffer = Buffer()
            request.body!!.writeTo(buffer)
            val json = JsonParser.parseString(buffer.readUtf8()).asJsonObject
            assertEquals(setOf("p_id", "p_paciente_id", "p_fecha", "p_titulo", "p_descripcion"), json.keySet())
            assertEquals("pac-1", json["p_paciente_id"].asString)
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"pacientes":[],"citas":[],"diagnosticos":[]}""".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://demo.example/").client(client)
            .addConverterFactory(GsonConverterFactory.create(SupabaseJson.gson)).build().create(SupabaseApi::class.java)
        val datos = api.guardarDiagnostico("Bearer token", GuardarDiagnosticoPeticion("diag-1", "pac-1", "2026-12-07", "Control", "Consulta"))
        assertTrue(datos.pacientes.isEmpty())
    }
    @Test fun editarDiagnosticoEnviaVersionYMapeaLaVersionConfirmada() = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals("/functions/v1/api-medica/editar_diagnostico", request.url.encodedPath)
            assertEquals("Bearer token", request.header("Authorization"))
            val buffer = Buffer()
            request.body!!.writeTo(buffer)
            val json = JsonParser.parseString(buffer.readUtf8()).asJsonObject
            assertEquals(3, json["p_version"].asInt)
            assertEquals("d", json["p_id"].asString)
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"pacientes":[{"id":"p","nombre":"Ana","apellido_paterno":"López","apellido_materno":"",
                    "ci":"12345678","email":"ana@example.com","celular":"70000000","fecha_nacimiento":"2000-01-01",
                    "diagnosticos":[{"id":"d","fecha":"2026-01-01","titulo":"Control","descripcion":"Detalle","version":4}]}],
                    "citas":[]}""".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://demo.example/").client(client)
            .addConverterFactory(GsonConverterFactory.create(SupabaseJson.gson)).build().create(SupabaseApi::class.java)
        val datos = api.editarDiagnostico("Bearer token", EditarDiagnosticoPeticion("d", "p", "2026-01-01", "Control", "Detalle", 3))
        assertEquals("p", datos.diagnosticos.single().pacienteId)
        assertEquals(4, datos.diagnosticos.single().version)
        val diagnostico = SupabaseJson.gson.fromJson("""{"id":"d","fecha":"2026-01-01","titulo":"Control","descripcion":"Detalle","version":4}""",
            com.example.appmedica.model.Diagnostico::class.java)
        assertEquals(4, diagnostico.version)
    }
    @Test fun servidorExistenteSeLeeSinPedirUnaNuevaMigracionSql() {
        val json = """{"pacientes":[{"id":"p1","nombre":"Ana","apellido_paterno":"López",
            "apellido_materno":"","ci":"12345678","email":"ana@example.com","celular":"70000000",
            "fecha_nacimiento":"2000-01-01","diagnosticos":[{"id":"d1","fecha":"2026-01-01",
            "titulo":"Control","descripcion":"Primera visita","version":3}]},
            {"id":"p2","nombre":"Otro","apellido_paterno":"Paciente","apellido_materno":"",
            "ci":"87654321","email":"otro@example.com","celular":"70000001",
            "fecha_nacimiento":"2000-01-01","diagnosticos":[]}],"citas":[]}"""
        val datos = SupabaseJson.gson.fromJson(json, DatosMedicosDto::class.java)
        assertEquals(2, datos.pacientes.size)
        assertEquals("p1", datos.diagnosticos.single().pacienteId)
        assertEquals(3, datos.diagnosticos.single().version)
        assertEquals("Primera visita", datos.diagnosticos.single().descripcion)
        val pacienteSerializado = JsonParser.parseString(SupabaseJson.gson.toJson(datos.pacientes.first())).asJsonObject
        assertFalse(pacienteSerializado.has("diagnosticos"))
        val conListaSeparada = JsonParser.parseString(json).asJsonObject
        conListaSeparada.add("diagnosticos", com.google.gson.JsonArray())
        assertTrue(SupabaseJson.gson.fromJson(conListaSeparada, DatosMedicosDto::class.java).diagnosticos.isEmpty())
    }

    @Test fun unaRespuestaSinPacientesDelServidorExistenteEsValida() {
        val datos = SupabaseJson.gson.fromJson("""{"pacientes":[],"citas":[]}""", DatosMedicosDto::class.java)
        assertTrue(datos.diagnosticos.isEmpty())
    }

    @Test fun rechazaUnHistorialIncompletoParaNoReemplazarLaCacheConDatosFaltantes() {
        try {
            SupabaseJson.gson.fromJson("""{"pacientes":[{"id":"p"}],"citas":[]}""", DatosMedicosDto::class.java)
            fail("Debió rechazar un paciente sin historial ni colección separada")
        } catch (_: com.google.gson.JsonParseException) { }
    }
}
