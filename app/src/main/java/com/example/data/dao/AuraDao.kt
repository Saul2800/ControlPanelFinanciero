package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.ArqueoEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CategoriaEntity
import com.example.data.model.CompromisoMesEntity
import com.example.data.model.CuentaEntity
import com.example.data.model.DestinoEntity
import com.example.data.model.DuenoEntity
import com.example.data.model.GastoFijoEntity
import com.example.data.model.MovimientoEntity
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.SyncConfigEntity
import com.example.data.model.UsuarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AuraDao {

    // --- USUARIOS & PERIODOS ---
    @Query("SELECT * FROM usuarios LIMIT 1")
    fun getUsuario(): Flow<UsuarioEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsuario(usuario: UsuarioEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsuarios(usuarios: List<UsuarioEntity>)

    @Query("SELECT * FROM periodos_contables WHERE usuarioId = :usuarioId ORDER BY mesContable DESC")
    fun getPeriodos(usuarioId: Long = 1): Flow<List<PeriodoContableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriodo(periodo: PeriodoContableEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriodos(periodos: List<PeriodoContableEntity>)

    // --- CUENTAS ---
    @Query("SELECT * FROM cuentas WHERE usuarioId = :usuarioId AND activa = 1 ORDER BY id ASC")
    fun getCuentasActivas(usuarioId: Long = 1): Flow<List<CuentaEntity>>

    @Query("SELECT * FROM cuentas WHERE usuarioId = :usuarioId ORDER BY id ASC")
    suspend fun getAllCuentasRaw(usuarioId: Long = 1): List<CuentaEntity>

    @Query("SELECT * FROM cuentas WHERE id = :id LIMIT 1")
    suspend fun getCuentaById(id: Long): CuentaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCuenta(cuenta: CuentaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCuentas(cuentas: List<CuentaEntity>)

    @Update
    suspend fun updateCuenta(cuenta: CuentaEntity)

    @Query("DELETE FROM cuentas WHERE id = :id")
    suspend fun deleteCuentaById(id: Long)

    // --- DUEÑOS ---
    @Query("SELECT * FROM duenos WHERE usuarioId = :usuarioId AND activo = 1 ORDER BY id ASC")
    fun getDuenosActivos(usuarioId: Long = 1): Flow<List<DuenoEntity>>

    @Query("SELECT * FROM duenos WHERE usuarioId = :usuarioId ORDER BY id ASC")
    suspend fun getAllDuenosRaw(usuarioId: Long = 1): List<DuenoEntity>

    @Query("SELECT * FROM duenos WHERE id = :id LIMIT 1")
    suspend fun getDuenoById(id: Long): DuenoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDueno(dueno: DuenoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuenos(duenos: List<DuenoEntity>)

    @Update
    suspend fun updateDueno(dueno: DuenoEntity)

    @Query("DELETE FROM duenos WHERE id = :id")
    suspend fun deleteDuenoById(id: Long)

    // --- DESTINOS (PRESUPUESTOS) ---
    @Query("SELECT * FROM destinos WHERE usuarioId = :usuarioId AND activo = 1")
    fun getDestinos(usuarioId: Long = 1): Flow<List<DestinoEntity>>

    @Query("SELECT * FROM destinos WHERE usuarioId = :usuarioId ORDER BY id ASC")
    suspend fun getAllDestinosRaw(usuarioId: Long = 1): List<DestinoEntity>

    @Query("SELECT * FROM destinos WHERE duenoId = :duenoId AND activo = 1")
    fun getDestinosPorDueno(duenoId: Long): Flow<List<DestinoEntity>>

    @Query("SELECT * FROM destinos WHERE id = :id LIMIT 1")
    suspend fun getDestinoById(id: Long): DestinoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDestino(destino: DestinoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDestinos(destinos: List<DestinoEntity>)

    @Update
    suspend fun updateDestino(destino: DestinoEntity)

    @Query("DELETE FROM destinos WHERE id = :id")
    suspend fun deleteDestinoById(id: Long)

    // --- CATEGORÍAS ---
    @Query("SELECT * FROM categorias WHERE usuarioId = :usuarioId AND activa = 1")
    fun getCategorias(usuarioId: Long = 1): Flow<List<CategoriaEntity>>

    @Query("SELECT * FROM categorias WHERE usuarioId = :usuarioId ORDER BY id ASC")
    suspend fun getAllCategoriasRaw(usuarioId: Long = 1): List<CategoriaEntity>

    @Query("SELECT * FROM categorias WHERE id = :id LIMIT 1")
    suspend fun getCategoriaById(id: Long): CategoriaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoria(categoria: CategoriaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategorias(categorias: List<CategoriaEntity>)

    @Update
    suspend fun updateCategoria(categoria: CategoriaEntity)

    @Query("DELETE FROM categorias WHERE id = :id")
    suspend fun deleteCategoriaById(id: Long)

    @Query("SELECT COUNT(*) FROM movimientos WHERE categoriaId = :categoriaId")
    suspend fun countMovimientosForCategoria(categoriaId: Long): Int

    @Query("SELECT COUNT(*) FROM gastos_fijos WHERE categoriaId = :categoriaId")
    suspend fun countGastosFijosForCategoria(categoriaId: Long): Int

    @Query("SELECT COUNT(*) FROM compromisos_mes WHERE categoriaId = :categoriaId")
    suspend fun countCompromisosForCategoria(categoriaId: Long): Int

    @Query("UPDATE movimientos SET categoriaId = :targetCategoriaId WHERE categoriaId = :sourceCategoriaId")
    suspend fun reassignMovimientosCategoria(sourceCategoriaId: Long, targetCategoriaId: Long)

    @Query("UPDATE gastos_fijos SET categoriaId = :targetCategoriaId WHERE categoriaId = :sourceCategoriaId")
    suspend fun reassignGastosFijosCategoria(sourceCategoriaId: Long, targetCategoriaId: Long)

    @Query("UPDATE compromisos_mes SET categoriaId = :targetCategoriaId WHERE categoriaId = :sourceCategoriaId")
    suspend fun reassignCompromisosCategoria(sourceCategoriaId: Long, targetCategoriaId: Long)

    // --- MOVIMIENTOS (LIBRO MAYOR) ---
    @Query("SELECT * FROM movimientos WHERE usuarioId = :usuarioId ORDER BY fechaOperacion DESC, id DESC")
    fun getAllMovimientos(usuarioId: Long = 1): Flow<List<MovimientoEntity>>

    @Query("SELECT * FROM movimientos WHERE usuarioId = :usuarioId AND mesContable = :mes ORDER BY fechaOperacion DESC, id DESC")
    fun getMovimientosPorMes(mes: String, usuarioId: Long = 1): Flow<List<MovimientoEntity>>

    @Query("""
        SELECT * FROM movimientos 
        WHERE (cuentaOrigenId = :cuentaId OR cuentaDestinoId = :cuentaId)
        ORDER BY fechaOperacion DESC, id DESC
    """)
    fun getMovimientosPorCuenta(cuentaId: Long): Flow<List<MovimientoEntity>>

    @Query("SELECT COUNT(*) FROM movimientos WHERE duenoOrigenId = :duenoId OR duenoDestinoId = :duenoId")
    suspend fun countMovimientosForDueno(duenoId: Long): Int

    @Query("SELECT COUNT(*) FROM movimientos WHERE cuentaOrigenId = :cuentaId OR cuentaDestinoId = :cuentaId")
    suspend fun countMovimientosForCuenta(cuentaId: Long): Int

    @Query("SELECT COUNT(*) FROM movimientos WHERE destinoOrigenId = :destinoId OR destinoDestinoId = :destinoId")
    suspend fun countMovimientosForDestino(destinoId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovimiento(movimiento: MovimientoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovimientos(movimientos: List<MovimientoEntity>): List<Long>

    @Update
    suspend fun updateMovimiento(movimiento: MovimientoEntity)

    @Query("SELECT * FROM movimientos WHERE id = :id LIMIT 1")
    suspend fun getMovimientoById(id: Long): MovimientoEntity?

    @Query("SELECT * FROM movimientos WHERE operacionPadreId = :operacionPadreId")
    suspend fun getMovimientosByOperacionPadre(operacionPadreId: String): List<MovimientoEntity>

    @Query("DELETE FROM movimientos WHERE id = :id")
    suspend fun deleteMovimiento(id: Long)

    @Query("DELETE FROM movimientos WHERE id IN (:ids)")
    suspend fun deleteMovimientosByIds(ids: List<Long>)

    @Query("SELECT * FROM compromisos_mes WHERE movimientoId = :movimientoId LIMIT 1")
    suspend fun getCompromisoByMovimientoId(movimientoId: Long): CompromisoMesEntity?

    @Query("SELECT * FROM compromisos_mes WHERE gastoFijoId = :gastoFijoId")
    suspend fun getCompromisosByGastoFijoId(gastoFijoId: Long): List<CompromisoMesEntity>

    @Query("DELETE FROM arqueos WHERE id = :id")
    suspend fun deleteArqueoById(id: Long)

    // --- GASTOS FIJOS (PLANTILLAS) ---
    @Query("SELECT * FROM gastos_fijos WHERE usuarioId = :usuarioId ORDER BY diaVencimiento ASC")
    fun getGastosFijos(usuarioId: Long = 1): Flow<List<GastoFijoEntity>>

    @Query("SELECT * FROM gastos_fijos WHERE id = :id LIMIT 1")
    suspend fun getGastoFijoById(id: Long): GastoFijoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGastoFijo(gastoFijo: GastoFijoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGastosFijos(gastosFijos: List<GastoFijoEntity>)

    @Update
    suspend fun updateGastoFijo(gastoFijo: GastoFijoEntity)

    @Query("DELETE FROM gastos_fijos WHERE id = :id")
    suspend fun deleteGastoFijo(id: Long)

    @Query("DELETE FROM gastos_fijos WHERE duenoId = :duenoId")
    suspend fun deleteGastosFijosByDueno(duenoId: Long)

    @Query("DELETE FROM gastos_fijos WHERE cuentaSugeridaId = :cuentaId")
    suspend fun deleteGastosFijosByCuenta(cuentaId: Long)

    @Query("DELETE FROM gastos_fijos WHERE destinoId = :destinoId")
    suspend fun deleteGastosFijosByDestino(destinoId: Long)

    // --- COMPROMISOS DEL MES ---
    @Query("SELECT * FROM compromisos_mes WHERE usuarioId = :usuarioId AND mesContable = :mes ORDER BY diaVencimiento ASC")
    fun getCompromisosPorMes(mes: String, usuarioId: Long = 1): Flow<List<CompromisoMesEntity>>

    @Query("SELECT * FROM compromisos_mes WHERE usuarioId = :usuarioId ORDER BY diaVencimiento ASC")
    fun getAllCompromisos(usuarioId: Long = 1): Flow<List<CompromisoMesEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompromisosMes(compromisos: List<CompromisoMesEntity>)

    @Update
    suspend fun updateCompromisoMes(compromiso: CompromisoMesEntity)

    @Query("DELETE FROM compromisos_mes WHERE duenoId = :duenoId AND estado != 'PENDIENTE'")
    suspend fun deleteNonPendingCompromisosByDueno(duenoId: Long)

    @Query("DELETE FROM compromisos_mes WHERE cuentaId = :cuentaId AND estado != 'PENDIENTE'")
    suspend fun deleteNonPendingCompromisosByCuenta(cuentaId: Long)

    @Query("DELETE FROM compromisos_mes WHERE destinoId = :destinoId AND estado != 'PENDIENTE'")
    suspend fun deleteNonPendingCompromisosByDestino(destinoId: Long)

    @Query("DELETE FROM compromisos_mes WHERE duenoId = :duenoId AND estado = 'PENDIENTE'")
    suspend fun deletePendingCompromisosByDueno(duenoId: Long)

    @Query("DELETE FROM compromisos_mes WHERE cuentaId = :cuentaId AND estado = 'PENDIENTE'")
    suspend fun deletePendingCompromisosByCuenta(cuentaId: Long)

    @Query("DELETE FROM compromisos_mes WHERE destinoId = :destinoId AND estado = 'PENDIENTE'")
    suspend fun deletePendingCompromisosByDestino(destinoId: Long)

    // --- ARQUEOS ---
    @Query("SELECT * FROM arqueos WHERE usuarioId = :usuarioId ORDER BY fechaArqueo DESC, id DESC")
    fun getArqueos(usuarioId: Long = 1): Flow<List<ArqueoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArqueo(arqueo: ArqueoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArqueos(arqueos: List<ArqueoEntity>)

    // --- CONFIGURACIÓN DE SINCRONIZACIÓN ---
    @Query("SELECT * FROM sync_config WHERE id = 1 LIMIT 1")
    fun getSyncConfig(): Flow<SyncConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncConfig(config: SyncConfigEntity)

    // --- AUDITORÍA HISTÓRICA ---
    @Query("SELECT * FROM audit_logs WHERE usuarioId = :usuarioId ORDER BY fechaHora DESC, id DESC")
    fun getAuditLogs(usuarioId: Long = 1): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE usuarioId = :usuarioId ORDER BY fechaHora DESC, id DESC")
    suspend fun getAllAuditLogsRaw(usuarioId: Long = 1): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    // --- LIMPIEZA COMPLETA (PARA REINICIO) ---
    @Query("DELETE FROM movimientos")
    suspend fun clearMovimientos()

    @Query("DELETE FROM compromisos_mes")
    suspend fun clearCompromisos()

    @Query("DELETE FROM gastos_fijos")
    suspend fun clearGastosFijos()

    @Query("DELETE FROM destinos")
    suspend fun clearDestinos()

    @Query("DELETE FROM cuentas")
    suspend fun clearCuentas()

    @Query("DELETE FROM duenos")
    suspend fun clearDuenos()

    @Query("DELETE FROM categorias")
    suspend fun clearCategorias()

    @Query("DELETE FROM arqueos")
    suspend fun clearArqueos()

    @Query("DELETE FROM periodos_contables")
    suspend fun clearPeriodos()

    @Query("DELETE FROM usuarios")
    suspend fun clearUsuarios()

    @Transaction
    suspend fun replaceAllBackupData(
        usuarios: List<UsuarioEntity>,
        periodos: List<PeriodoContableEntity>,
        duenos: List<DuenoEntity>,
        cuentas: List<CuentaEntity>,
        destinos: List<DestinoEntity>,
        categorias: List<CategoriaEntity>,
        gastosFijos: List<GastoFijoEntity>,
        compromisos: List<CompromisoMesEntity>,
        arqueos: List<ArqueoEntity>,
        movimientos: List<MovimientoEntity>,
        updatedSyncConfig: SyncConfigEntity,
        auditLogs: List<AuditLogEntity> = emptyList()
    ) {
        clearAuditLogs()
        clearMovimientos()
        clearCompromisos()
        clearGastosFijos()
        clearDestinos()
        clearCuentas()
        clearDuenos()
        clearCategorias()
        clearArqueos()
        clearPeriodos()
        clearUsuarios()

        if (usuarios.isNotEmpty()) insertUsuarios(usuarios)
        if (periodos.isNotEmpty()) insertPeriodos(periodos)
        if (duenos.isNotEmpty()) insertDuenos(duenos)
        if (cuentas.isNotEmpty()) insertCuentas(cuentas)
        if (destinos.isNotEmpty()) insertDestinos(destinos)
        if (categorias.isNotEmpty()) insertCategorias(categorias)
        if (gastosFijos.isNotEmpty()) insertGastosFijos(gastosFijos)
        if (compromisos.isNotEmpty()) insertCompromisosMes(compromisos)
        if (arqueos.isNotEmpty()) insertArqueos(arqueos)
        if (movimientos.isNotEmpty()) insertMovimientos(movimientos)
        if (auditLogs.isNotEmpty()) insertAuditLogs(auditLogs)
        insertSyncConfig(updatedSyncConfig)
    }
}
