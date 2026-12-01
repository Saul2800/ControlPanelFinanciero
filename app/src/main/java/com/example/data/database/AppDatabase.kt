package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AuraDao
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

@Database(
    entities = [
        UsuarioEntity::class,
        PeriodoContableEntity::class,
        CuentaEntity::class,
        DuenoEntity::class,
        DestinoEntity::class,
        CategoriaEntity::class,
        MovimientoEntity::class,
        GastoFijoEntity::class,
        CompromisoMesEntity::class,
        ArqueoEntity::class,
        SyncConfigEntity::class,
        AuditLogEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun auraDao(): AuraDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE gastos_fijos ADD COLUMN frecuenciaMeses INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE gastos_fijos ADD COLUMN mesInicio TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cuentas ADD COLUMN habilitada INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `usuarioId` INTEGER NOT NULL,
                        `fechaHora` TEXT NOT NULL,
                        `fechaDia` TEXT NOT NULL,
                        `mesContable` TEXT NOT NULL,
                        `accion` TEXT NOT NULL,
                        `entidadTipo` TEXT NOT NULL,
                        `entidadId` INTEGER,
                        `titulo` TEXT NOT NULL,
                        `resumenCambio` TEXT NOT NULL,
                        `valorAnterior` TEXT,
                        `valorNuevo` TEXT,
                        `duenoPrincipalId` INTEGER,
                        `duenoSecundarioId` INTEGER,
                        `cuentaId` INTEGER,
                        `destinoId` INTEGER,
                        `huboDobleConfirmacion` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_usuarioId_fechaHora` ON `audit_logs` (`usuarioId`, `fechaHora`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_duenoPrincipalId` ON `audit_logs` (`duenoPrincipalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_duenoSecundarioId` ON `audit_logs` (`duenoSecundarioId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_entidadTipo` ON `audit_logs` (`entidadTipo`)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aurafinance_database"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
