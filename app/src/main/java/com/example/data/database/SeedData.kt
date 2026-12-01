package com.example.data.database

import com.example.data.dao.AuraDao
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

object SeedData {

    suspend fun populateDemoData(dao: AuraDao) {
        // Limpiar para asegurar idempotencia
        dao.clearMovimientos()
        dao.clearCompromisos()
        dao.clearGastosFijos()
        dao.clearDestinos()
        dao.clearCuentas()
        dao.clearDuenos()
        dao.clearCategorias()
        dao.clearArqueos()

        val usuario = UsuarioEntity(id = 1, nombre = "Carlos Arenas", email = "carlos@aurafinance.app", creadoEn = "2026-11-01 09:00:00")
        dao.insertUsuario(usuario)

        dao.insertPeriodo(PeriodoContableEntity(usuarioId = 1, mesContable = "2026-11", estado = "ABIERTO"))
        dao.insertPeriodo(PeriodoContableEntity(usuarioId = 1, mesContable = "2026-10", estado = "CERRADO", fechaCierre = "2026-10-31"))

        dao.insertSyncConfig(
            SyncConfigEntity(
                id = 1,
                workerUrl = "",
                databaseId = "",
                apiSecretToken = "",
                ultimaSincronizacion = null,
                divisaBase = "MXN",
                paridadUsdMxn = 20.45,
                temaOscuro = true,
                diaRecordatorioCierre = 30,
                syncAutomatica = false,
                bloqueoBiometrico = false
            )
        )

        // 1. Dueños
        val duenoCarlosId = dao.insertDueno(DuenoEntity(id = 1, usuarioId = 1, nombre = "Carlos", esFondoAhorro = false, colorHex = "#73CC33"))
        val duenoFamiliarId = dao.insertDueno(DuenoEntity(id = 2, usuarioId = 1, nombre = "Familiar", esFondoAhorro = false, colorHex = "#86D0F7"))
        val duenoAhorroId = dao.insertDueno(DuenoEntity(id = 3, usuarioId = 1, nombre = "Bóveda Ahorro", esFondoAhorro = true, colorHex = "#C5D2F6"))

        // 2. Cuentas Físicas
        val cuentaBbvaId = dao.insertCuenta(CuentaEntity(id = 1, usuarioId = 1, nombre = "BBVA Nómina", tipo = "BANCO", moneda = "MXN", visibleEnDashboard = true, duenoPrincipalId = duenoCarlosId))
        val cuentaSantanderId = dao.insertCuenta(CuentaEntity(id = 2, usuarioId = 1, nombre = "Santander Débito", tipo = "BANCO", moneda = "MXN", visibleEnDashboard = true, duenoPrincipalId = duenoFamiliarId))
        val cuentaEfectivoId = dao.insertCuenta(CuentaEntity(id = 3, usuarioId = 1, nombre = "Efectivo en Mano", tipo = "EFECTIVO", moneda = "MXN", visibleEnDashboard = true, duenoPrincipalId = duenoFamiliarId))
        val cuentaBanorteId = dao.insertCuenta(CuentaEntity(id = 4, usuarioId = 1, nombre = "Banorte Inversión", tipo = "AHORRO", moneda = "MXN", visibleEnDashboard = true, duenoPrincipalId = duenoCarlosId))
        val cuentaUsdId = dao.insertCuenta(CuentaEntity(id = 5, usuarioId = 1, nombre = "USD Broker Cash", tipo = "AHORRO", moneda = "USD", visibleEnDashboard = true, duenoPrincipalId = duenoCarlosId))

        // 3. Presupuestos (Destinos)
        // Carlos
        val pCarlosServicios = dao.insertDestino(DestinoEntity(id = 1, usuarioId = 1, duenoId = duenoCarlosId, nombre = "Servicios", icono = "folder_open"))
        val pCarlosPersonales = dao.insertDestino(DestinoEntity(id = 2, usuarioId = 1, duenoId = duenoCarlosId, nombre = "Gastos Personales", icono = "person"))
        val pCarlosAhorro = dao.insertDestino(DestinoEntity(id = 3, usuarioId = 1, duenoId = duenoCarlosId, nombre = "Fondo Ahorro (Reserva)", icono = "savings"))

        // Familiar
        val pFamiliarServicios = dao.insertDestino(DestinoEntity(id = 4, usuarioId = 1, duenoId = duenoFamiliarId, nombre = "Servicios del Hogar", icono = "bolt"))
        val pFamiliarDespensa = dao.insertDestino(DestinoEntity(id = 5, usuarioId = 1, duenoId = duenoFamiliarId, nombre = "Despensa & Supermercado", icono = "shopping_cart"))
        val pFamiliarMantenimiento = dao.insertDestino(DestinoEntity(id = 6, usuarioId = 1, duenoId = duenoFamiliarId, nombre = "Mantenimiento Casa", icono = "home"))
        val pFamiliarSalud = dao.insertDestino(DestinoEntity(id = 7, usuarioId = 1, duenoId = duenoFamiliarId, nombre = "Salud & Farmacia", icono = "medication"))
        val pFamiliarAhorro = dao.insertDestino(DestinoEntity(id = 8, usuarioId = 1, duenoId = duenoFamiliarId, nombre = "Ahorro Familiar", icono = "savings"))

        // 4. Categorías
        val catSuper = dao.insertCategoria(CategoriaEntity(id = 1, usuarioId = 1, nombre = "Supermercado & Despensa", tipo = "GASTO", icono = "shopping_cart"))
        val catServicios = dao.insertCategoria(CategoriaEntity(id = 2, usuarioId = 1, nombre = "Servicios & Hogar", tipo = "GASTO", icono = "bolt"))
        val catTransporte = dao.insertCategoria(CategoriaEntity(id = 3, usuarioId = 1, nombre = "Transporte / Gasolina", tipo = "GASTO", icono = "directions_car"))
        val catRestaurantes = dao.insertCategoria(CategoriaEntity(id = 4, usuarioId = 1, nombre = "Restaurantes & Salidas", tipo = "GASTO", icono = "restaurant"))
        val catFarmacia = dao.insertCategoria(CategoriaEntity(id = 5, usuarioId = 1, nombre = "Farmacia & Salud", tipo = "GASTO", icono = "medication"))
        val catTelecom = dao.insertCategoria(CategoriaEntity(id = 6, usuarioId = 1, nombre = "Telecomunicaciones / Fibra", tipo = "GASTO", icono = "wifi"))
        val catNomina = dao.insertCategoria(CategoriaEntity(id = 7, usuarioId = 1, nombre = "Sueldo / Nómina", tipo = "INGRESO", icono = "work"))
        val catInversion = dao.insertCategoria(CategoriaEntity(id = 8, usuarioId = 1, nombre = "Rendimientos / Inversión", tipo = "INGRESO", icono = "trending_up"))
        val catArqueo = dao.insertCategoria(CategoriaEntity(id = 9, usuarioId = 1, nombre = "Ajuste al cuadrar", tipo = "AMBOS", icono = "fact_check"))

        // 5. Plantillas de Gastos Fijos
        dao.insertGastoFijo(GastoFijoEntity(id = 1, usuarioId = 1, nombre = "CFE Electricidad", montoEstimado = 890.0, diaVencimiento = 10, cuentaSugeridaId = cuentaBbvaId, duenoId = duenoFamiliarId, destinoId = pFamiliarServicios, categoriaId = catServicios))
        dao.insertGastoFijo(GastoFijoEntity(id = 2, usuarioId = 1, nombre = "Internet Fibra Óptica", montoEstimado = 650.0, diaVencimiento = 18, cuentaSugeridaId = cuentaBbvaId, duenoId = duenoFamiliarId, destinoId = pFamiliarServicios, categoriaId = catTelecom))
        dao.insertGastoFijo(GastoFijoEntity(id = 3, usuarioId = 1, nombre = "Recarga Gas LP", montoEstimado = 450.0, diaVencimiento = 20, cuentaSugeridaId = cuentaEfectivoId, duenoId = duenoFamiliarId, destinoId = pFamiliarServicios, categoriaId = catServicios))
        dao.insertGastoFijo(GastoFijoEntity(id = 4, usuarioId = 1, nombre = "Despensa Básica Mensual", montoEstimado = 3450.0, diaVencimiento = 1, cuentaSugeridaId = cuentaBbvaId, duenoId = duenoFamiliarId, destinoId = pFamiliarDespensa, categoriaId = catSuper))
        dao.insertGastoFijo(GastoFijoEntity(id = 5, usuarioId = 1, nombre = "Tarjeta Banorte", montoEstimado = 4810.0, diaVencimiento = 28, cuentaSugeridaId = cuentaBanorteId, duenoId = duenoCarlosId, destinoId = pCarlosPersonales, categoriaId = catServicios))

        // 6. Compromisos Pendientes del Mes
        dao.insertCompromisosMes(
            listOf(
                CompromisoMesEntity(id = 1, usuarioId = 1, gastoFijoId = 1, mesContable = "2026-11", nombre = "CFE Electricidad", montoEsperado = 890.0, diaVencimiento = 29, fechaVencimiento = "2026-11-29", cuentaId = cuentaBbvaId, duenoId = duenoFamiliarId, destinoId = pFamiliarServicios, categoriaId = catServicios, estado = "PENDIENTE"),
                CompromisoMesEntity(id = 2, usuarioId = 1, gastoFijoId = 2, mesContable = "2026-11", nombre = "Internet Fibra", montoEsperado = 650.0, diaVencimiento = 25, fechaVencimiento = "2026-11-25", cuentaId = cuentaBbvaId, duenoId = duenoFamiliarId, destinoId = pFamiliarServicios, categoriaId = catTelecom, estado = "PENDIENTE"),
                CompromisoMesEntity(id = 3, usuarioId = 1, gastoFijoId = 5, mesContable = "2026-11", nombre = "Tarjeta Banorte", montoEsperado = 4810.0, diaVencimiento = 28, fechaVencimiento = "2026-11-28", cuentaId = cuentaBanorteId, duenoId = duenoCarlosId, destinoId = pCarlosPersonales, categoriaId = catServicios, estado = "PENDIENTE")
            )
        )

        // 7. Movimientos del Libro Mayor en 4 Coordenadas
        val movs = mutableListOf<MovimientoEntity>()

        // Fondos Iniciales BBVA: $12,450 Carlos, $4,800 Familiar -> Total $17,250
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-01",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                categoriaId = catNomina,
                cuentaDestinoId = cuentaBbvaId,
                duenoDestinoId = duenoCarlosId,
                destinoDestinoId = pCarlosServicios,
                mesDestino = "2026-11",
                montoEntrada = 14850.0,
                descripcion = "Depósito Nómina Inicial Mes (Carlos)"
            )
        )
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-01",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                categoriaId = catNomina,
                cuentaDestinoId = cuentaBbvaId,
                duenoDestinoId = duenoFamiliarId,
                destinoDestinoId = pFamiliarDespensa,
                mesDestino = "2026-11",
                montoEntrada = 6000.0,
                descripcion = "Aporte Inicial Familiar en BBVA"
            )
        )

        // Fondos en Santander Débito: $8,200 (Familiar)
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-01",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                categoriaId = catNomina,
                cuentaDestinoId = cuentaSantanderId,
                duenoDestinoId = duenoFamiliarId,
                destinoDestinoId = pFamiliarServicios,
                mesDestino = "2026-11",
                montoEntrada = 8200.0,
                descripcion = "Saldo Inicial Cuenta Santander"
            )
        )

        // Efectivo en Mano: $3,400 ($2,150 Familiar, $1,250 Carlos)
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-02",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                cuentaDestinoId = cuentaEfectivoId,
                duenoDestinoId = duenoFamiliarId,
                destinoDestinoId = pFamiliarServicios,
                mesDestino = "2026-11",
                montoEntrada = 2150.0,
                descripcion = "Efectivo Fondo Hogar"
            )
        )
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-02",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                cuentaDestinoId = cuentaEfectivoId,
                duenoDestinoId = duenoCarlosId,
                destinoDestinoId = pCarlosPersonales,
                mesDestino = "2026-11",
                montoEntrada = 1250.0,
                descripcion = "Efectivo Cartera Carlos"
            )
        )

        // Banorte Inversión: $45,000 ($44,000 Carlos, $1,000 Familiar)
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-01",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                categoriaId = catInversion,
                cuentaDestinoId = cuentaBanorteId,
                duenoDestinoId = duenoCarlosId,
                destinoDestinoId = pCarlosAhorro,
                mesDestino = "2026-11",
                montoEntrada = 44000.0,
                descripcion = "Cetes / Fondo Inversión Carlos"
            )
        )
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-01",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                categoriaId = catInversion,
                cuentaDestinoId = cuentaBanorteId,
                duenoDestinoId = duenoFamiliarId,
                destinoDestinoId = pFamiliarAhorro,
                mesDestino = "2026-11",
                montoEntrada = 1000.0,
                descripcion = "Ahorro Semestral Fondo Familiar"
            )
        )

        // USD Broker Cash: $1,200 USD (Ref ~ $24,420 MXN)
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-01",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                categoriaId = catInversion,
                cuentaDestinoId = cuentaUsdId,
                duenoDestinoId = duenoCarlosId,
                destinoDestinoId = pCarlosAhorro,
                mesDestino = "2026-11",
                montoEntrada = 1200.0,
                tipoCambio = 20.45,
                descripcion = "Broker Liquidity USD"
            )
        )

        // Gastos Realizados del Mes
        // 1. Supermercado Central -$1,450.00 MXN en BBVA
        // Pagado por Familiar pero absorbido como gasto compartido donde Carlos debe su mitad ($1,450)
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-27",
                mesContable = "2026-11",
                tipoMovimiento = "GASTO",
                categoriaId = catSuper,
                cuentaOrigenId = cuentaBbvaId,
                duenoOrigenId = duenoFamiliarId,
                destinoOrigenId = pFamiliarDespensa,
                mesOrigen = "2026-11",
                montoSalida = 1450.0,
                descripcion = "Supermercado Central"
            )
        )

        // Préstamo Cruzado / Deuda registrada: Carlos debe a Familiar $1,450.00
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-27",
                mesContable = "2026-11",
                tipoMovimiento = "PRESTAMO_FAMILIAR",
                duenoOrigenId = duenoFamiliarId,
                duenoDestinoId = duenoCarlosId,
                montoSalida = 1450.0,
                montoEntrada = 1450.0,
                pendienteReponer = true,
                descripcion = "Supermercado central (50%)"
            )
        )

        // Gastos operativos adicionales de Carlos: -$2,400 en BBVA
        movs.add(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = "2026-11-20",
                mesContable = "2026-11",
                tipoMovimiento = "GASTO",
                categoriaId = catTransporte,
                cuentaOrigenId = cuentaBbvaId,
                duenoOrigenId = duenoCarlosId,
                destinoOrigenId = pCarlosPersonales,
                mesOrigen = "2026-11",
                montoSalida = 2400.0,
                descripcion = "Gasolina & Mantenimiento Auto"
            )
        )

        dao.insertMovimientos(movs)
    }
}
