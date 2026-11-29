# Blueprint Maestro: App Financiera Multi-Cuenta (Web/Android + Cloudflare Workers + D1)

Este documento constituye la especificación técnica y de diseño UI/UX definitiva para construir tu sistema de administración financiera personal y familiar. Está diseñado para ser consumido directamente por **Google Stitch** (diseño de interfaz y prototipado) y **Google AI Studio** (generación de código frontend y backend serverless), eliminando ambigüedades técnicas y errores comunes de implementación.

## 1. Arquitectura General del Sistema

La aplicación sigue una arquitectura **Mobile-First Web App** optimizada para dispositivos Android, conectada a un backend serverless en el borde (**Cloudflare Workers**) y una base de datos relacional **Cloudflare D1** (SQLite distribuido).

```text
+-------------------------------------------------------------------+
|                     DISPOSITIVO ANDROID                           |
|  [ Interfaz Web / App ] (HTML5 + Tailwind CSS + Vanilla JS/TS)    |
|   - Interfaz y paleta visual diseñadas en Google Stitch           |
|   - Lógica de cliente y caché offline ligera                      |
+---------------------------------+---------------------------------+
                                  | HTTPS / JSON (Authorization: Bearer <TOKEN>)
                                  v
+-------------------------------------------------------------------+
|                   CLOUDFLARE EDGE NETWORK                         |
|  [ Cloudflare Worker ] (TypeScript + Hono Router)                 |
|   - Validación estricta de esquemas y periodos abiertos           |
|   - Ejecución atómica mediante env.DB.batch()                     |
|   - Endpoints de analítica y exportación CSV bajo demanda         |
+---------------------------------+---------------------------------+
                                  | D1 Native Binding (env.DB)
                                  v
+-------------------------------------------------------------------+
|                   CLOUDFLARE D1 (SQLite Edge)                     |
|  - Libro mayor de 4 coordenadas (cuenta x dueño x presupuesto x mes) |
|  - Catálogos 100% personalizables por usuario (sin datos fijos)   |
+-----------------------------------+
```

### Reglas Arquitectónicas Inamovibles

1. **Nunca exponer D1 directamente:** El cliente Android jamás se conecta a la API REST administrativa de Cloudflare D1. Toda petición pasa por el Cloudflare Worker usando un secreto (`API_SECRET_TOKEN`) validado en cabecera HTTP.
2. **Transacciones Atómicas en D1:** Cloudflare D1 **no soporta** sentencias SQL crudas `BEGIN TRANSACTION` ni `COMMIT` dentro de `prepare()`. Toda operación compuesta (ingresos divididos, cuadres con ajuste, préstamos compuestos, cierre de mes) debe ejecutarse obligatoriamente usando `await env.DB.batch([...statements])`.
3. **Aritmética Monetaria Segura:** Para evitar errores de coma flotante en JavaScript (ej. `0.1 + 0.2 = 0.30000000000000004`), el backend redondea todo cálculo a 2 decimales (`Math.round(val * 100) / 100`) y SQLite aplica `ROUND(..., 2)` en sus vistas.
4. **Cero Datos Precargados (100% Configurable):** La base de datos nace vacía. Cada usuario crea, renombra o archiva sus propias cuentas, dueños, presupuestos (destinos) y categorías desde la aplicación sin romper la integridad del historial, ya que todas las relaciones operan mediante identificadores numéricos (`id`).

---

## 2. Glosario Oficial de Términos (UI vs. Base de Datos)

Para garantizar una experiencia cotidiana, clara y sin fricción cognitiva en la aplicación móvil, se establece el siguiente estándar de vocabulario que mapea los conceptos contables/técnicos de la base de datos hacia términos naturales en la interfaz:

| Término en UI (Usuario) | Identificador en BD / Código | Definición y Uso Cotidiano |
| :--- | :--- | :--- |
| **Presupuesto** *(anteriormente Destino)* | `destinos`, `destino_id` | **¿De qué bolsa o sobre sale el dinero?** Asignación presupuestal para separar propósitos (ej. *Servicios*, *Despensa*, *Gastos Personales*). |
| **Categoría** | `categorias`, `categoria_id` | **¿En qué concepto específico se gastó o ingresó?** Etiqueta analítica transversal (ej. *Supermercado*, *Gasolina*, *Farmacia*). |
| **Cuadrar Cuenta** | `arqueos`, `POST /arqueos` | Acción de conciliar el dinero físico real contado con el saldo teórico registrado. |
| **Transferir Entre Cuentas** | `tipo_movimiento = 'MOVIMIENTO_INTERNO'` | Movimiento de fondos físicos entre contenedores (ej. de *BBVA* a *Efectivo Cartera*). |
| **Mover Entre Presupuestos** *(Reasignar)* | `tipo_movimiento = 'REASIGNACION'` | Paso de saldo entre sobres presupuestales sin alterar el saldo físico de la cuenta. |
| **Disponible Real** | `saldo_libre_real` | Dinero físico en cuenta descontando los pagos y compromisos fijos pendientes. |
| **Pagos Pendientes** | `compromisos_mes` | Gastos fijos programados del periodo que aún no se han liquidado. |
| **Préstamo entre Dueños** | `pendiente_reponer = 1`, `PRESTAMO_FAMILIAR` | Fondos tomados temporalmente de otro titular para cubrir un faltante presupuestal. |
| **Bóveda de Ahorro** | `duenos.es_fondo_ahorro = 1` | Perfil especial reservado para acumular remanentes mensuales al cierre de periodo. |

---

## 3. Contrato de Base de Datos en Cloudflare D1 (`schema.sql`)

Cada unidad monetaria en el sistema queda definida por exactamente **4 coordenadas**:
`[cuenta] x [dueño] x [presupuesto] x [mes_origen]`

* **`cuenta`:** Ubicación física o bancaria creada por el usuario (bancos, efectivo, cajas de ahorro, tarjetas).
* **`dueño`:** Propietario lógico del dinero definido por el usuario (ej. capital propio, capital familiar/negocio, o fondo de ahorro acumulativo marcado con `es_fondo_ahorro = 1`).
* **`presupuesto` (`destino` en BD):** Etiqueta presupuestal asignada al recibir el dinero (creada libremente por cada dueño para separar el propósito de cada ingreso).
* **`mes_origen`:** Cohorte mensual en formato `YYYY-MM` que rastrea de qué mes proviene el dinero (mantiene separados los remanentes mensuales dentro del fondo de ahorro).

### Script SQL Completo para D1

```sql
PRAGMA foreign_keys = ON;

-- 1. Usuarios del sistema
CREATE TABLE IF NOT EXISTS usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    email TEXT UNIQUE,
    creado_en TEXT NOT NULL DEFAULT (datetime('now'))
);

-- 2. Control de apertura y cierre de periodos mensuales por usuario
CREATE TABLE IF NOT EXISTS periodos_contables (
    usuario_id INTEGER NOT NULL,
    mes_contable TEXT NOT NULL,             -- Formato 'YYYY-MM'
    estado TEXT NOT NULL DEFAULT 'ABIERTO' CHECK (estado IN ('ABIERTO', 'CERRADO')),
    fecha_cierre TEXT,
    PRIMARY KEY (usuario_id, mes_contable),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

-- 3. Contenedores físicos o bancarios personalizados (Dónde está el dinero)
CREATE TABLE IF NOT EXISTS cuentas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('BANCO', 'EFECTIVO', 'AHORRO', 'CREDITO')),
    moneda TEXT NOT NULL DEFAULT 'MXN',
    activa INTEGER NOT NULL DEFAULT 1,      -- 1 = Activa, 0 = Archivada
    UNIQUE (usuario_id, nombre),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

-- 4. Dueños lógicos del capital personalizados (De quién es)
CREATE TABLE IF NOT EXISTS duenos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    es_fondo_ahorro INTEGER NOT NULL DEFAULT 0, -- 1 = recibe remanentes al cierre de mes
    activo INTEGER NOT NULL DEFAULT 1,
    UNIQUE (usuario_id, nombre),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

-- 5. Presupuestos o etiquetas presupuestales personalizadas por dueño (Para qué se asignó)
-- En el código y esquema D1 se mantiene la tabla 'destinos' mapeada conceptualmente a 'Presupuestos'
CREATE TABLE IF NOT EXISTS destinos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    dueno_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    activo INTEGER NOT NULL DEFAULT 1,
    UNIQUE (dueno_id, nombre),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    FOREIGN KEY (dueno_id) REFERENCES duenos(id)
);

-- 6. Categorías analíticas personalizadas por usuario (En qué se gastó o de qué ingresó)
CREATE TABLE IF NOT EXISTS categorias (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('INGRESO', 'GASTO', 'AMBOS')),
    activa INTEGER NOT NULL DEFAULT 1,
    UNIQUE (usuario_id, nombre),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

-- 7. Historial de cuadres físicos (en UI: "Cuadrar Cuenta")
CREATE TABLE IF NOT EXISTS arqueos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    fecha_arqueo TEXT NOT NULL,             -- 'YYYY-MM-DD'
    creado_en TEXT NOT NULL DEFAULT (datetime('now')),
    mes_contable TEXT NOT NULL,
    cuenta_id INTEGER NOT NULL,
    saldo_teorico REAL NOT NULL,
    saldo_fisico_real REAL NOT NULL,
    diferencia REAL NOT NULL,               -- Negativo = faltante, Positivo = sobrante
    resuelto INTEGER NOT NULL DEFAULT 1,
    FOREIGN KEY (usuario_id, mes_contable) REFERENCES periodos_contables(usuario_id, mes_contable),
    FOREIGN KEY (cuenta_id) REFERENCES cuentas(id)
);

-- 8. Libro mayor único de movimientos
CREATE TABLE IF NOT EXISTS movimientos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    operacion_padre_id TEXT,                -- UUID para agrupar ingresos divididos o asientos compuestos
    arqueo_id INTEGER,                      -- ID del arqueo si nació de un ajuste físico
    fecha_operacion TEXT NOT NULL,          -- 'YYYY-MM-DD' Fecha real del evento (soporta retroactivos)
    creado_en TEXT NOT NULL DEFAULT (datetime('now')), -- Timestamp auditoría
    mes_contable TEXT NOT NULL,             -- Derivado de fecha_operacion ('YYYY-MM')
    tipo_movimiento TEXT NOT NULL CHECK (
        tipo_movimiento IN (
            'INGRESO',
            'GASTO',
            'MOVIMIENTO_INTERNO',
            'REASIGNACION',
            'PRESTAMO_FAMILIAR',
            'LIQUIDACION_PRESTAMO',
            'CAMBIO_DIVISA',
            'CIERRE_MES',
            'AJUSTE'
        )
    ),
    categoria_id INTEGER,

    -- Coordenadas Origen (De dónde sale el dinero)
    cuenta_origen_id INTEGER,
    dueno_origen_id INTEGER,
    destino_origen_id INTEGER,              -- Presupuesto de origen
    mes_origen TEXT,                        -- Lote mensual del dinero que sale
    monto_salida REAL,

    -- Coordenadas Destino (A dónde entra el dinero)
    cuenta_destino_id INTEGER,
    dueno_destino_id INTEGER,
    destino_destino_id INTEGER,             -- Presupuesto receptor
    mes_destino TEXT,                       -- Lote mensual al que entra
    monto_entrada REAL,

    -- Control cambiario y deuda cruzada
    tipo_cambio REAL NOT NULL DEFAULT 1.0,
    pendiente_reponer INTEGER NOT NULL DEFAULT 0, -- 1 si capital propio tomó dinero de otro dueño
    descripcion TEXT,

    FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    FOREIGN KEY (arqueo_id) REFERENCES arqueos(id),
    FOREIGN KEY (usuario_id, mes_contable) REFERENCES periodos_contables(usuario_id, mes_contable),
    FOREIGN KEY (categoria_id) REFERENCES categorias(id),
    FOREIGN KEY (cuenta_origen_id) REFERENCES cuentas(id),
    FOREIGN KEY (dueno_origen_id) REFERENCES duenos(id),
    FOREIGN KEY (destino_origen_id) REFERENCES destinos(id),
    FOREIGN KEY (cuenta_destino_id) REFERENCES cuentas(id),
    FOREIGN KEY (dueno_destino_id) REFERENCES duenos(id),
    FOREIGN KEY (destino_destino_id) REFERENCES destinos(id)
);

-- 9. Plantillas de gastos fijos mensuales
CREATE TABLE IF NOT EXISTS gastos_fijos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    nombre TEXT NOT NULL,
    monto_estimado REAL NOT NULL,
    dia_vencimiento INTEGER,                -- 1 al 31
    cuenta_sugerida_id INTEGER NOT NULL,
    dueno_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,            -- Presupuesto asignado
    categoria_id INTEGER NOT NULL,
    activo INTEGER NOT NULL DEFAULT 1,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    FOREIGN KEY (cuenta_sugerida_id) REFERENCES cuentas(id),
    FOREIGN KEY (dueno_id) REFERENCES duenos(id),
    FOREIGN KEY (destino_id) REFERENCES destinos(id),
    FOREIGN KEY (categoria_id) REFERENCES categorias(id)
);

-- 10. Compromisos pendientes o pagados del mes
CREATE TABLE IF NOT EXISTS compromisos_mes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL,
    gasto_fijo_id INTEGER,                  -- NULL si es un compromiso eventual del mes
    mes_contable TEXT NOT NULL,
    nombre TEXT NOT NULL,
    monto_esperado REAL NOT NULL,
    fecha_vencimiento TEXT,                 -- 'YYYY-MM-DD'
    cuenta_id INTEGER NOT NULL,
    dueno_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,            -- Presupuesto asignado
    categoria_id INTEGER NOT NULL,
    estado TEXT NOT NULL DEFAULT 'PENDIENTE' CHECK (estado IN ('PENDIENTE', 'PAGADO', 'OMITIDO')),
    movimiento_id INTEGER,                  -- Se llena al ejecutarse el pago real
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    FOREIGN KEY (gasto_fijo_id) REFERENCES gastos_fijos(id),
    FOREIGN KEY (usuario_id, mes_contable) REFERENCES periodos_contables(usuario_id, mes_contable),
    FOREIGN KEY (cuenta_id) REFERENCES cuentas(id),
    FOREIGN KEY (dueno_id) REFERENCES duenos(id),
    FOREIGN KEY (destino_id) REFERENCES destinos(id),
    FOREIGN KEY (categoria_id) REFERENCES categorias(id),
    FOREIGN KEY (movimiento_id) REFERENCES movimientos(id)
);

-- Índices de rendimiento
CREATE INDEX IF NOT EXISTS idx_mov_usuario_fecha ON movimientos(usuario_id, fecha_operacion);
CREATE INDEX IF NOT EXISTS idx_mov_usuario_mes ON movimientos(usuario_id, mes_contable);
CREATE INDEX IF NOT EXISTS idx_mov_padre ON movimientos(operacion_padre_id);
CREATE INDEX IF NOT EXISTS idx_comp_usuario_mes ON compromisos_mes(usuario_id, mes_contable, estado);

-- Vista Maestra de Saldos en 4 Coordenadas por Usuario
CREATE VIEW IF NOT EXISTS vista_saldos_4d AS
WITH flujos AS (
    SELECT
        usuario_id,
        cuenta_destino_id AS cuenta_id,
        dueno_destino_id AS dueno_id,
        destino_destino_id AS destino_id,
        mes_destino AS mes_origen,
        monto_entrada AS delta
    FROM movimientos
    WHERE cuenta_destino_id IS NOT NULL
    UNION ALL
    SELECT
        usuario_id,
        cuenta_origen_id AS cuenta_id,
        dueno_origen_id AS dueno_id,
        destino_origen_id AS destino_id,
        mes_origen AS mes_origen,
        -monto_salida AS delta
    FROM movimientos
    WHERE cuenta_origen_id IS NOT NULL
)
SELECT
    f.usuario_id,
    f.cuenta_id,
    c.nombre AS cuenta,
    c.tipo AS tipo_cuenta,
    c.moneda,
    f.dueno_id,
    du.nombre AS dueno,
    du.es_fondo_ahorro,
    f.destino_id,
    de.nombre AS presupuesto,
    f.mes_origen,
    ROUND(SUM(f.delta), 2) AS saldo_actual
FROM flujos f
JOIN cuentas c ON f.cuenta_id = c.id
JOIN duenos du ON f.dueno_id = du.id
JOIN destinos de ON f.destino_id = de.id
GROUP BY f.usuario_id, f.cuenta_id, f.dueno_id, f.destino_id, f.mes_origen
HAVING ROUND(SUM(f.delta), 2) <> 0;
```

---

## 4. Especificación de Endpoints del Cloudflare Worker

El Worker debe exponerse bajo prefijo `/api/v1` usando **Hono** (framework nativo para Cloudflare Workers).

### Seguridad y Cabeceras CORS

* **Autenticación:** Middleware global en `/api/v1/*` que exige `Authorization: Bearer <API_SECRET_TOKEN>`. Si falta o no coincide, retorna `401 Unauthorized`.
* **CORS:** Responder a peticiones `OPTIONS` con `Access-Control-Allow-Origin: *` (o el dominio de Cloudflare Pages), `Access-Control-Allow-Methods: GET, POST, PATCH, OPTIONS` y `Access-Control-Allow-Headers: Content-Type, Authorization`.

### Catálogo de Endpoints Críticos

#### 0. `GET / POST / PATCH /api/v1/catalogos/:entidad` (`cuentas`, `duenos`, `destinos`, `categorias`, `gastos-fijos`)

Permite al usuario administrar sus propios nombres, divisas y presupuestos en cualquier momento sin afectar registros históricos.

**Regla de Creación Progresiva en UI:**
1. Primero se crea el **Dueño** (el toggle *"Fondo de ahorro"* permanece bloqueado en gris inicialmente para evitar transferencias automáticas confusas).
2. Luego se crea la **Cuenta Física** asociada al dueño con su saldo inicial.
3. Solo después de tener al menos una cuenta con saldo se pueden crear **Presupuestos**, seleccionando primero de qué cuenta física se aparta el fondo inicial.
4. Las **Categorías** son transversales (`GASTO`, `INGRESO` o `AMBOS`) y cuentan con íconos táctiles predefinidos.

#### 1. `GET /api/v1/dashboard?usuario_id=1&mes=YYYY-MM`

Devuelve el estado completo de la aplicación en una sola llamada para minimizar latencia móvil:

* `saldos_fisicos_cuentas`: Suma total por `cuenta_id` (para cuadrar contra el saldo real de cada cuenta).
* `disponible_4d`: Filas activas de `vista_saldos_4d` agrupadas por `cuenta_id`, `dueno_id`, `destino_id` (presupuesto) y `mes_origen`.
* `compromisos_pendientes`: Lista de `compromisos_mes` del mes consultado con `estado = 'PENDIENTE'`.
* `saldo_libre_real`: Cálculo por cada cuenta y dueño: $\text{Disponible Real} = \text{Saldo Físico} - \sum \text{Compromisos Pendientes}$.
* `deuda_cruzada_pendiente`: Suma neta de `PRESTAMO_FAMILIAR` menos `LIQUIDACION_PRESTAMO`.

#### 2. `GET /api/v1/cuentas/:id/detalle?usuario_id=1&mes=YYYY-MM`

Devuelve toda la información necesaria al entrar a la tarjeta de una cuenta específica (drill-down desde la pestaña **Dueños**):

* Resumen de saldo físico total de la cuenta vs. disponible real (descontando pagos pendientes asociados a esa cuenta).
* Desglose interno por `dueno` (cuánto pertenece a cada propietario dentro de esa misma cuenta), `presupuesto` (apartados o sobres etiquetados) y `mes_origen` (lotes mensuales guardados).
* Historial cronológico filtrado de movimientos de esa cuenta, incluyendo ingresos, gastos, movimientos entre presupuestos, cambios de divisa y transferencias hacia/desde otras cuentas.

#### 3. `POST /api/v1/movimientos/ingreso-dividido`

Permite registrar un depósito único y repartirlo en múltiples presupuestos en una sola transacción atómica (`db.batch()`).

* **Payload JSON:**

  ```json
  {
    "usuario_id": 1,
    "fecha_operacion": "2026-11-27",
    "cuenta_destino_id": 1,
    "dueno_destino_id": 2,
    "categoria_id": 1,
    "descripcion": "Ingreso distribuido en múltiples presupuestos",
    "asignaciones": [
      { "destino_destino_id": 1, "monto": 500.00 },
      { "destino_destino_id": 2, "monto": 500.00 }
    ]
  }
  ```

#### 4. `POST /api/v1/movimientos/gasto`

Registra un gasto real (soporta fecha actual o retroactiva).

* **Payload JSON:**

  ```json
  {
    "usuario_id": 1,
    "fecha_operacion": "2026-11-24",
    "cuenta_origen_id": 2,
    "dueno_origen_id": 1,
    "destino_origen_id": 1,
    "mes_origen": "2026-11",
    "monto": 185.50,
    "categoria_id": 2,
    "usar_prestamo_si_no_alcanza": true,
    "dueno_respaldo_id": 2,
    "destino_respaldo_id": 2,
    "descripcion": "Gasto registrado de fecha anterior"
  }
  ```

* **Lógica Atómica:**
  1. Consultar saldo actual en `vista_saldos_4d` para `[cuenta_origen_id, dueno_origen_id, destino_origen_id, mes_origen]`.
  2. Si `saldo_actual >= monto`: insertar directamente el `GASTO`.
  3. Si `saldo_actual < monto` y `usar_prestamo_si_no_alcanza == true`:
     * Calcular el faltante: $\text{Faltante} = \text{Monto} - \text{Saldo Disponible}$.
     * Ejecutar en `db.batch()`:
       1. Insertar `PRESTAMO_FAMILIAR` por el `faltante` desde `[cuenta_origen, dueno_respaldo_id, destino_respaldo_id, mes_origen]` hacia `[cuenta_origen, dueno_origen_id, destino_origen_id, mes_origen]` marcando `pendiente_reponer = 1`.
       2. Insertar el `GASTO` completo por `monto` en `[cuenta_origen, dueno_origen_id, destino_origen_id, mes_origen]`.

#### 5. `POST /api/v1/movimientos/reasignar` (En UI: "Mover Entre Presupuestos")

Mueve dinero entre presupuestos (`destino_origen_id` $\rightarrow$ `destino_destino_id`) sin alterar el saldo físico bancario.

* **Payload JSON:**

  ```json
  {
    "usuario_id": 1,
    "fecha_operacion": "2026-11-27",
    "cuenta_id": 1,
    "dueno_id": 2,
    "destino_origen_id": 1,
    "destino_destino_id": 2,
    "mes_origen": "2026-11",
    "monto": 300.00,
    "descripcion": "Movimiento de saldo entre presupuestos"
  }
  ```

#### 6. `POST /api/v1/movimientos/cambio-divisa`

Registra salidas de cuentas en moneda extranjera hacia cuentas en moneda local (o viceversa).

#### 7. `POST /api/v1/arqueos` (en UI: "Cuadrar Cuenta")

Resuelve diferencias entre el saldo teórico del sistema y el saldo físico real contado en mano o en banco.

#### 8. `POST /api/v1/compromisos/:id/pagar`

Convierte un pago fijo pendiente en un gasto real ejecutado.

#### 9. `POST /api/v1/periodos/:mes/cerrar`

Ejecuta el cierre de mes acumulativo por lotes transfiriendo remanentes a la Bóveda de Ahorro (`es_fondo_ahorro = 1`).

#### 10. `GET /api/v1/reportes/csv?usuario_id=1&mes=YYYY-MM&dueno_id=all`

Genera y devuelve un archivo `text/csv; charset=utf-8` con BOM (`\uFEFF`).

---

## 5. Sistema de Diseño Android-First (`DESIGN.md` para Google Stitch)

### Paleta de Colores Oficial y Tema

* **Fondo general de la aplicación:** `#14213D` (Azul marino profundo).
* **Contenedores y tarjetas principales:** `#06698C` (Azul petróleo / cerúleo medio).
* **Sub-tarjetas / ítems secundarios:** `#055573` (Azul petróleo oscuro).
* **Acentos interactivos, estados activos y botones de confirmación:** `#73cc33` (Verde activo / superávit).
* **Alertas y discrepancias (faltantes/deudas):** Rojo coral suave / crimson.
* **Tipografía:** Texto primario blanco (`#FFFFFF`) y secundario `#E5E5E5` / `#94A3B8`.

### Reglas Visuales y Ergonomía Android

* **Viewport Base:** `390px x 844px` (móvil vertical estándar Android), con `max-width: 480px` centrado en pantallas de escritorio.
* **Tipografía Numérica:** Fuente `Inter` o `Roboto` con `font-variant-numeric: tabular-nums` obligatorio en todos los saldos y montos.
* **Barra de navegación inferior fija (`64px`):** 4 pestañas: `Inicio`, `Dueños`, `Gráficas`, `Ajustes`, y un botón flotante central elevado (`FAB` de `56px`) con el ícono `+`.
* **Menú Radial (Speed Dial):** Al presionar el botón `+`:
  1. **Gasto Rápido** (Verde `#73cc33`)
  2. **Ingreso** (Verde medio)
  3. **Mover / Reasignar** (Azul grisáceo)
  4. **Cuadrar** (Azul `#06698C`)

### Arquitectura de Pantallas y Flujos

1. **Dashboard (`Inicio`):**
   * Selector compacto de mes, indicador de sincronización y píldora de alerta de préstamo entre dueños con botón rápido `Liquidar`.
   * Arriba: Tarjetas resumen mostrando el Disponible Real de cada dueño con su píldora `(X/Y cuentas)`.
   * **Modal "Configurar Cuentas Visibles":** Selector táctil con checkboxes a la derecha y conversión de divisas.
   * Debajo: Comparativa de Ingreso vs. Egreso, Presupuestos del Mes y Pagos Pendientes con botón rápido `Pagar`.

2. **Dueños (`Dueños`) y Drill-Down de Cuenta (`Detalle de Cuenta`):**
   * Pestaña **Dueños**: Se selecciona el perfil (*Carlos* o *Familiar*) mostrando únicamente sus cuentas físicas y su neto personal.
   * Al tocar cualquier tarjeta de cuenta: abre **Detalle de Cuenta** con saldo físico, disponible real, desglose por dueño, presupuestos y lotes de ahorro, e historial filtrable.

3. **Flujos de Captura en 3 Zonas Ergonómicas:**
   * **Zona 1 (Superior):** Monto prominente tabular, moneda, saldo disponible vivo en la cuenta y saldo resultante.
   * **Zona 2 (Media):** Concepto/título del movimiento + 2 tarjetas táctiles compactas: **Cuenta** y **Dueño**.
   * **Zona 3 (Inferior):**
     * *En Gasto:* Presupuesto asignado (sobre de donde sale), categoría analítica (en qué se gastó), selector de fecha y campo de **Notas adicionales (opcional)**.
     * *En Ingreso:* Presupuestos divididos (asignación porcentual/monetaria), origen del ingreso y notas adicionales.

4. **Gráficas & Reportes (`Gráficas`):**
   * **Vista Global:** Flujo de caja total, distribución global de gastos por categoría y presupuesto, y comparación de ahorros entre dueños.
   * **Vista Filtrada por Dueño:** Selector superior para filtrar analítica individual (ej. *Carlos*), tasa de ahorro personal y exportación de **Reporte Individual PDF** y **Libro Mayor CSV**.

5. **Ajustes Generales (`Ajustes`):**
   * Configuración global del sistema (conexión Worker, token de seguridad, moneda base y preferencias).
