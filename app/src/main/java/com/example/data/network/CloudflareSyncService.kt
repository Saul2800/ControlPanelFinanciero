package com.example.data.network

import com.example.data.model.ArqueoEntity
import com.example.data.model.CategoriaEntity
import com.example.data.model.CompromisoMesEntity
import com.example.data.model.CuentaEntity
import com.example.data.model.DestinoEntity
import com.example.data.model.DuenoEntity
import com.example.data.model.GastoFijoEntity
import com.example.data.model.MovimientoEntity
import com.example.data.model.PeriodoContableEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SyncResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L
)

class CloudflareSyncService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun normalizeBaseUrl(rawUrl: String): String {
        return rawUrl.trim().trimEnd('/')
    }

    suspend fun testConnection(workerUrl: String, apiToken: String): SyncResult = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(workerUrl)
        if (base.isEmpty()) {
            return@withContext SyncResult(false, "Configura la URL del Cloudflare Worker primero.")
        }
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            return@withContext SyncResult(false, "La URL debe comenzar con https://")
        }
        if (apiToken.isBlank()) {
            return@withContext SyncResult(false, "Ingresa tu API Secret Token para autenticar el Worker.")
        }

        val targetUrl = if (base.endsWith("/api/v1")) "$base/health" else "$base/api/v1/health"
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url(targetUrl)
                .get()
                .addHeader("Authorization", "Bearer ${apiToken.trim()}")
                .build()

            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.isSuccessful) {
                    SyncResult(true, "Conexión exitosa con Cloudflare D1 (${elapsed}ms)", elapsed)
                } else if (resp.code == 401 || resp.code == 403) {
                    SyncResult(false, "Token inválido o no autorizado (HTTP ${resp.code})", elapsed)
                } else {
                    SyncResult(false, "Worker respondió HTTP ${resp.code}", elapsed)
                }
            }
        } catch (e: Exception) {
            SyncResult(false, "No se pudo conectar al Worker: ${e.localizedMessage ?: "Error de red"}")
        }
    }

    suspend fun syncLedger(
        workerUrl: String,
        databaseId: String,
        apiToken: String,
        periodos: List<PeriodoContableEntity>,
        cuentas: List<CuentaEntity>,
        duenos: List<DuenoEntity>,
        destinos: List<DestinoEntity>,
        categorias: List<CategoriaEntity>,
        movimientos: List<MovimientoEntity>,
        gastosFijos: List<GastoFijoEntity>,
        compromisos: List<CompromisoMesEntity>,
        arqueos: List<ArqueoEntity>
    ): SyncResult = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(workerUrl)
        if (base.isEmpty() || apiToken.isBlank()) {
            return@withContext SyncResult(false, "Configura URL del Worker y Token en Ajustes antes de sincronizar.")
        }

        val targetUrl = if (base.endsWith("/api/v1")) "$base/sync" else "$base/api/v1/sync"
        val payload = JSONObject().apply {
            put("database_id", databaseId.trim())
            put("usuario_id", 1)
            put("periodos_contables", JSONArray().apply {
                periodos.forEach { p ->
                    put(JSONObject().apply {
                        put("usuario_id", p.usuarioId)
                        put("mes_contable", p.mesContable)
                        put("estado", p.estado)
                        put("fecha_cierre", p.fechaCierre)
                    })
                }
            })
            put("cuentas", JSONArray().apply {
                cuentas.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("usuario_id", c.usuarioId)
                        put("nombre", c.nombre)
                        put("tipo", c.tipo)
                        put("moneda", c.moneda)
                        put("activa", if (c.activa) 1 else 0)
                        put("visible_en_dashboard", if (c.visibleEnDashboard) 1 else 0)
                        put("habilitada", if (c.habilitada) 1 else 0)
                    })
                }
            })
            put("duenos", JSONArray().apply {
                duenos.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("usuario_id", d.usuarioId)
                        put("nombre", d.nombre)
                        put("es_fondo_ahorro", if (d.esFondoAhorro) 1 else 0)
                        put("activo", if (d.activo) 1 else 0)
                    })
                }
            })
            put("destinos", JSONArray().apply {
                destinos.forEach { dest ->
                    put(JSONObject().apply {
                        put("id", dest.id)
                        put("usuario_id", dest.usuarioId)
                        put("dueno_id", dest.duenoId)
                        put("nombre", dest.nombre)
                        put("activo", if (dest.activo) 1 else 0)
                    })
                }
            })
            put("categorias", JSONArray().apply {
                categorias.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("usuario_id", cat.usuarioId)
                        put("nombre", cat.nombre)
                        put("tipo", cat.tipo)
                        put("activa", if (cat.activa) 1 else 0)
                    })
                }
            })
            put("gastos_fijos", JSONArray().apply {
                gastosFijos.forEach { gf ->
                    put(JSONObject().apply {
                        put("id", gf.id)
                        put("usuario_id", gf.usuarioId)
                        put("nombre", gf.nombre)
                        put("monto_estimado", gf.montoEstimado)
                        put("dia_vencimiento", gf.diaVencimiento)
                        put("cuenta_sugerida_id", gf.cuentaSugeridaId)
                        put("dueno_id", gf.duenoId)
                        put("destino_id", gf.destinoId)
                        put("categoria_id", gf.categoriaId)
                        put("activo", if (gf.activo) 1 else 0)
                        put("frecuencia_meses", gf.frecuenciaMeses)
                        put("mes_inicio", gf.mesInicio)
                    })
                }
            })
            put("compromisos_mes", JSONArray().apply {
                compromisos.forEach { cm ->
                    put(JSONObject().apply {
                        put("id", cm.id)
                        put("usuario_id", cm.usuarioId)
                        put("gasto_fijo_id", cm.gastoFijoId)
                        put("mes_contable", cm.mesContable)
                        put("nombre", cm.nombre)
                        put("monto_esperado", cm.montoEsperado)
                        put("fecha_vencimiento", cm.fechaVencimiento)
                        put("cuenta_id", cm.cuentaId)
                        put("dueno_id", cm.duenoId)
                        put("destino_id", cm.destinoId)
                        put("categoria_id", cm.categoriaId)
                        put("estado", cm.estado)
                        put("movimiento_id", cm.movimientoId)
                    })
                }
            })
            put("arqueos", JSONArray().apply {
                arqueos.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("usuario_id", a.usuarioId)
                        put("fecha_arqueo", a.fechaArqueo)
                        put("mes_contable", a.mesContable)
                        put("cuenta_id", a.cuentaId)
                        put("saldo_teorico", a.saldoTeorico)
                        put("saldo_fisico_real", a.saldoFisicoReal)
                        put("diferencia", a.diferencia)
                        put("resuelto", if (a.resuelto) 1 else 0)
                    })
                }
            })
            put("movimientos", JSONArray().apply {
                movimientos.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("usuario_id", m.usuarioId)
                        put("operacion_padre_id", m.operacionPadreId)
                        put("arqueo_id", m.arqueoId)
                        put("fecha_operacion", m.fechaOperacion)
                        put("mes_contable", m.mesContable)
                        put("tipo_movimiento", m.tipoMovimiento)
                        put("categoria_id", m.categoriaId)
                        put("cuenta_origen_id", m.cuentaOrigenId)
                        put("dueno_origen_id", m.duenoOrigenId)
                        put("destino_origen_id", m.destinoOrigenId)
                        put("mes_origen", m.mesOrigen)
                        put("monto_salida", m.montoSalida)
                        put("cuenta_destino_id", m.cuentaDestinoId)
                        put("dueno_destino_id", m.duenoDestinoId)
                        put("destino_destino_id", m.destinoDestinoId)
                        put("mes_destino", m.mesDestino)
                        put("monto_entrada", m.montoEntrada)
                        put("tipo_cambio", m.tipoCambio)
                        put("pendiente_reponer", if (m.pendienteReponer) 1 else 0)
                        put("descripcion", m.descripcion)
                    })
                }
            })
        }

        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url(targetUrl)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .addHeader("Authorization", "Bearer ${apiToken.trim()}")
                .build()

            client.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                if (resp.isSuccessful) {
                    SyncResult(true, "Sincronizado con Cloudflare D1 (${elapsed}ms)", elapsed)
                } else {
                    SyncResult(false, "Error al sincronizar: HTTP ${resp.code}", elapsed)
                }
            }
        } catch (e: Exception) {
            SyncResult(false, "Sin conexión con Cloudflare D1: ${e.localizedMessage ?: "Error de red"}")
        }
    }

    companion object {
        const val D1_SCHEMA_SQL = """PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    email TEXT UNIQUE,
    creado_en TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS periodos_contables (
    usuario_id INTEGER NOT NULL,
    mes_contable TEXT NOT NULL,
    estado TEXT NOT NULL DEFAULT 'ABIERTO' CHECK (estado IN ('ABIERTO', 'CERRADO')),
    fecha_cierre TEXT,
    PRIMARY KEY (usuario_id, mes_contable)
);

CREATE TABLE IF NOT EXISTS cuentas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('BANCO', 'EFECTIVO', 'AHORRO', 'CREDITO')),
    moneda TEXT NOT NULL DEFAULT 'MXN',
    activa INTEGER NOT NULL DEFAULT 1,
    visible_en_dashboard INTEGER NOT NULL DEFAULT 1,
    habilitada INTEGER NOT NULL DEFAULT 1,
    UNIQUE (usuario_id, nombre)
);

CREATE TABLE IF NOT EXISTS duenos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    es_fondo_ahorro INTEGER NOT NULL DEFAULT 0,
    activo INTEGER NOT NULL DEFAULT 1,
    UNIQUE (usuario_id, nombre)
);

CREATE TABLE IF NOT EXISTS destinos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    dueno_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    activo INTEGER NOT NULL DEFAULT 1,
    UNIQUE (dueno_id, nombre)
);

CREATE TABLE IF NOT EXISTS categorias (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('INGRESO', 'GASTO', 'AMBOS')),
    activa INTEGER NOT NULL DEFAULT 1,
    UNIQUE (usuario_id, nombre)
);

CREATE TABLE IF NOT EXISTS arqueos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    fecha_arqueo TEXT NOT NULL,
    creado_en TEXT NOT NULL DEFAULT (datetime('now')),
    mes_contable TEXT NOT NULL,
    cuenta_id INTEGER NOT NULL,
    saldo_teorico REAL NOT NULL,
    saldo_fisico_real REAL NOT NULL,
    diferencia REAL NOT NULL,
    resuelto INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS movimientos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    operacion_padre_id TEXT,
    arqueo_id INTEGER,
    fecha_operacion TEXT NOT NULL,
    creado_en TEXT NOT NULL DEFAULT (datetime('now')),
    mes_contable TEXT NOT NULL,
    tipo_movimiento TEXT NOT NULL,
    categoria_id INTEGER,
    cuenta_origen_id INTEGER,
    dueno_origen_id INTEGER,
    destino_origen_id INTEGER,
    mes_origen TEXT,
    monto_salida REAL,
    cuenta_destino_id INTEGER,
    dueno_destino_id INTEGER,
    destino_destino_id INTEGER,
    mes_destino TEXT,
    monto_entrada REAL,
    tipo_cambio REAL NOT NULL DEFAULT 1.0,
    pendiente_reponer INTEGER NOT NULL DEFAULT 0,
    descripcion TEXT
);

CREATE TABLE IF NOT EXISTS gastos_fijos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    monto_estimado REAL NOT NULL,
    dia_vencimiento INTEGER,
    cuenta_sugerida_id INTEGER NOT NULL,
    dueno_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,
    categoria_id INTEGER NOT NULL,
    activo INTEGER NOT NULL DEFAULT 1,
    frecuencia_meses INTEGER NOT NULL DEFAULT 1,
    mes_inicio TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS compromisos_mes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    gasto_fijo_id INTEGER,
    mes_contable TEXT NOT NULL,
    nombre TEXT NOT NULL,
    monto_esperado REAL NOT NULL,
    fecha_vencimiento TEXT,
    cuenta_id INTEGER NOT NULL,
    dueno_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,
    categoria_id INTEGER NOT NULL,
    estado TEXT NOT NULL DEFAULT 'PENDIENTE',
    movimiento_id INTEGER
);"""
    }
}
