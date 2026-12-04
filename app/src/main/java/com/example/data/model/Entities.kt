package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val email: String? = null,
    val creadoEn: String = ""
)

@Entity(
    tableName = "periodos_contables",
    primaryKeys = ["usuarioId", "mesContable"]
)
data class PeriodoContableEntity(
    val usuarioId: Long = 1,
    val mesContable: String, // 'YYYY-MM'
    val estado: String = "ABIERTO", // 'ABIERTO', 'CERRADO'
    val fechaCierre: String? = null
)

@Entity(
    tableName = "cuentas",
    indices = [Index(value = ["usuarioId", "nombre"], unique = true)]
)
data class CuentaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val nombre: String,
    val tipo: String, // 'BANCO', 'EFECTIVO', 'AHORRO', 'CREDITO'
    val moneda: String = "MXN",
    val activa: Boolean = true,
    val visibleEnDashboard: Boolean = true,
    val habilitada: Boolean = true,
    val duenoPrincipalId: Long? = null
)

@Entity(
    tableName = "duenos",
    indices = [Index(value = ["usuarioId", "nombre"], unique = true)]
)
data class DuenoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val nombre: String,
    val esFondoAhorro: Boolean = false, // 1 = recibe remanentes al cierre de mes
    val activo: Boolean = true,
    val colorHex: String = "#73CC33"
)

@Entity(
    tableName = "destinos", // En UI: Presupuestos
    indices = [Index(value = ["duenoId", "nombre"], unique = true)]
)
data class DestinoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val duenoId: Long,
    val nombre: String,
    val icono: String = "folder_open",
    val activo: Boolean = true
)

@Entity(
    tableName = "categorias",
    indices = [Index(value = ["usuarioId", "nombre"], unique = true)]
)
data class CategoriaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val nombre: String,
    val tipo: String = "AMBOS", // 'INGRESO', 'GASTO', 'AMBOS'
    val icono: String = "category",
    val activa: Boolean = true
)

@Entity(
    tableName = "movimientos",
    indices = [
        Index(value = ["usuarioId", "fechaOperacion"]),
        Index(value = ["usuarioId", "mesContable"]),
        Index(value = ["operacionPadreId"])
    ]
)
data class MovimientoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val operacionPadreId: String? = null,
    val arqueoId: Long? = null,
    val fechaOperacion: String, // 'YYYY-MM-DD'
    val creadoEn: String = "",
    val mesContable: String, // 'YYYY-MM'
    val tipoMovimiento: String, // 'INGRESO', 'GASTO', 'MOVIMIENTO_INTERNO', 'REASIGNACION', 'PRESTAMO_FAMILIAR', 'LIQUIDACION_PRESTAMO', 'CAMBIO_DIVISA', 'CIERRE_MES', 'AJUSTE'
    val categoriaId: Long? = null,

    // Coordenadas Origen (De dónde sale)
    val cuentaOrigenId: Long? = null,
    val duenoOrigenId: Long? = null,
    val destinoOrigenId: Long? = null, // Presupuesto de origen
    val mesOrigen: String? = null,
    val montoSalida: Double? = null,

    // Coordenadas Destino (A dónde entra)
    val cuentaDestinoId: Long? = null,
    val duenoDestinoId: Long? = null,
    val destinoDestinoId: Long? = null, // Presupuesto de destino
    val mesDestino: String? = null,
    val montoEntrada: Double? = null,

    val tipoCambio: Double = 1.0,
    val pendienteReponer: Boolean = false,
    val descripcion: String = ""
)

@Entity(tableName = "gastos_fijos")
data class GastoFijoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val nombre: String,
    val montoEstimado: Double,
    val diaVencimiento: Int = 1, // 1..31
    val cuentaSugeridaId: Long,
    val duenoId: Long,
    val destinoId: Long, // Presupuesto asignado
    val categoriaId: Long,
    val activo: Boolean = true,
    val frecuenciaMeses: Int = 1, // 1=Mensual, 2=Bimestral, 3=Trimestral, 6=Semestral, 12=Anual, etc.
    val mesInicio: String = "" // 'YYYY-MM'
)

@Entity(
    tableName = "compromisos_mes",
    indices = [Index(value = ["usuarioId", "mesContable", "estado"])]
)
data class CompromisoMesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val gastoFijoId: Long? = null,
    val mesContable: String,
    val nombre: String,
    val montoEsperado: Double,
    val fechaVencimiento: String? = null,
    val diaVencimiento: Int = 1,
    val cuentaId: Long,
    val duenoId: Long,
    val destinoId: Long,
    val categoriaId: Long,
    val estado: String = "PENDIENTE", // 'PENDIENTE', 'PAGADO', 'OMITIDO'
    val movimientoId: Long? = null
)

@Entity(tableName = "arqueos")
data class ArqueoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val fechaArqueo: String,
    val creadoEn: String = "",
    val mesContable: String,
    val cuentaId: Long,
    val saldoTeorico: Double,
    val saldoFisicoReal: Double,
    val diferencia: Double,
    val nota: String? = null,
    val resuelto: Boolean = true
)

@Entity(tableName = "sync_config")
data class SyncConfigEntity(
    @PrimaryKey val id: Int = 1,
    val workerUrl: String = "",
    val databaseId: String = "",
    val apiSecretToken: String = "",
    val ultimaSincronizacion: String? = null,
    val divisaBase: String = "MXN",
    val paridadUsdMxn: Double = 20.45,
    val temaOscuro: Boolean = true,
    val diaRecordatorioCierre: Int = 30,
    val syncAutomatica: Boolean = false,
    val bloqueoBiometrico: Boolean = false
)

@Entity(
    tableName = "audit_logs",
    indices = [
        Index(value = ["usuarioId", "fechaHora"]),
        Index(value = ["duenoPrincipalId"]),
        Index(value = ["duenoSecundarioId"]),
        Index(value = ["entidadTipo"])
    ]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val usuarioId: Long = 1,
    val fechaHora: String,          // 'YYYY-MM-DD HH:mm:ss'
    val fechaDia: String,           // 'YYYY-MM-DD'
    val mesContable: String,        // 'YYYY-MM'
    val accion: String,             // 'CREADO', 'EDITADO', 'CANCELADO', 'ELIMINADO'
    val entidadTipo: String,        // 'MOVIMIENTO', 'CUENTA', 'APARTADO', 'DUENO', 'CATEGORIA', 'GASTO_FIJO'
    val entidadId: Long? = null,
    val titulo: String,
    val resumenCambio: String,
    val valorAnterior: String? = null,
    val valorNuevo: String? = null,
    val duenoPrincipalId: Long? = null,
    val duenoSecundarioId: Long? = null,
    val cuentaId: Long? = null,
    val destinoId: Long? = null,
    val huboDobleConfirmacion: Boolean = false
)

// DTOs y modelos proyectados para la interfaz
data class Saldo4D(
    val cuentaId: Long,
    val duenoId: Long,
    val destinoId: Long,
    val mesOrigen: String,
    val saldo: Double
)

data class CuentaResumen(
    val cuenta: CuentaEntity,
    val saldoFisico: Double,
    val saldoDisponibleReal: Double, // Saldo físico - compromisos pendientes de esa cuenta
    val desglosePorDueno: Map<Long, Double> = emptyMap(),
    val desglosePorPresupuesto: Map<Long, Double> = emptyMap(),
    val visiblePorDueno: Map<Long, Boolean> = emptyMap(),
    val habilitadaPorDueno: Map<Long, Boolean> = emptyMap()
)

fun CuentaResumen.belongsToOwner(duenoId: Long): Boolean {
    return cuenta.duenoPrincipalId == duenoId ||
        desglosePorDueno.containsKey(duenoId) ||
        (desglosePorDueno.isEmpty() && cuenta.duenoPrincipalId == null)
}

fun CuentaResumen.isVisiblePara(duenoId: Long?): Boolean {
    if (duenoId == null || duenoId <= 0L) return cuenta.visibleEnDashboard
    return visiblePorDueno[duenoId] ?: cuenta.visibleEnDashboard
}

fun CuentaResumen.isHabilitadaPara(duenoId: Long?): Boolean {
    if (duenoId == null || duenoId <= 0L) return cuenta.habilitada
    return habilitadaPorDueno[duenoId] ?: cuenta.habilitada
}

fun CuentaResumen.saldoPara(duenoId: Long?): Double {
    if (duenoId == null || duenoId <= 0L) return saldoFisico
    return when {
        desglosePorDueno.containsKey(duenoId) -> desglosePorDueno[duenoId] ?: 0.0
        desglosePorDueno.isEmpty() && (cuenta.duenoPrincipalId == duenoId || cuenta.duenoPrincipalId == null) -> saldoFisico
        else -> 0.0
    }
}

data class DuenoResumen(
    val dueno: DuenoEntity,
    val saldoFisicoTotal: Double,
    val dineroLibre: Double,
    val compromisosFijos: Double,
    val porcentajePatrimonio: Float,
    val cuentasCount: Int,
    val cuentasActivasSumadasCount: Int = cuentasCount,
    val gastoMes: Double = 0.0,
    val ingresoMes: Double = 0.0,
    val limitePresupuesto: Double = 0.0,
    val gastadoPresupuesto: Double = 0.0
)

data class PresupuestoResumen(
    val destino: DestinoEntity,
    val duenoNombre: String,
    val saldoDisponible: Double,
    val asignadoMes: Double,
    val gastadoMes: Double,
    val limite: Double,
    val respaldosFisicos: List<RespaldoFisico> = emptyList()
)

data class RespaldoFisico(
    val cuentaNombre: String,
    val monto: Double,
    val porcentaje: Float,
    val monedaOriginal: String = "MXN",
    val montoOriginal: Double = monto
)

data class DeudaCruzada(
    val duenoDeudorId: Long,
    val duenoDeudorNombre: String,
    val duenoAcreedorId: Long,
    val duenoAcreedorNombre: String,
    val montoTotal: Double,
    val descripcion: String = "Supermercado central (50%)"
)

data class DeudaRelacionDetalle(
    val duenoDeudorId: Long,
    val duenoDeudorNombre: String,
    val duenoAcreedorId: Long,
    val duenoAcreedorNombre: String,
    val montoPendiente: Double,
    val descripcionReciente: String,
    val historial: List<MovimientoEntity> = emptyList()
)

