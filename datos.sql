-- =====================================================================
-- LABORATORIO DE DESARROLLO - ESTÁNDAR MIT
-- ESQUEMA DE PERSISTENCIA RELACIONAL PARA REGISTRO DE TRABAJADORES
-- ARCHIVO: datos.sql
-- =====================================================================

-- Asegurar la integridad referencial en el motor de base de datos
PRAGMA foreign_keys = ON;

-- 1. DEFINICIÓN DE LA ESTRUCTURA CENTRAL
-- Diseñada con restricciones CHECK que impiden la entrada de datos corruptos al disco.
CREATE TABLE IF NOT EXISTS trabajadores (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    nombres           TEXT NOT NULL,
    edad              INTEGER NOT NULL CHECK(edad >= 18 AND edad <= 70),
    salario           REAL NOT NULL CHECK(salario > 0.0),
    profesion         TEXT NOT NULL,
    antiguedad_meses  INTEGER NOT NULL CHECK(antiguedad_meses >= 0),
    estado            TEXT DEFAULT 'ACTIVO' CHECK(estado IN ('ACTIVO', 'INACTIVO'))
);

-- 2. OPTIMIZACIÓN MICROESTRUCTURAL (Índices B-Tree)
-- Reducen la complejidad temporal de búsquedas (O(N) a O(log N)) en la capa de lectura (Read).
CREATE INDEX IF NOT EXISTS idx_trabajadores_profesion ON trabajadores(profesion);
CREATE INDEX IF NOT EXISTS idx_trabajadores_nombres ON trabajadores(nombres);

-- 3. GESTIÓN DE TIEMPOS (ASISTENCIAS)
-- Soporta el módulo GestionAsistencia.java
CREATE TABLE IF NOT EXISTS asistencias (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    trabajador_id  INTEGER NOT NULL,
    fecha          TEXT NOT NULL, -- Formato YYYY-MM-DD
    hora_entrada   TEXT,          -- Formato HH:MM:SS
    hora_salida    TEXT,
    estado         TEXT CHECK(estado IN ('PRESENTE', 'AUSENTE', 'TARDANZA', 'PERMISO')),
    FOREIGN KEY (trabajador_id) REFERENCES trabajadores(id) ON DELETE CASCADE
);

-- 4. CONTROL FINANCIERO (NÓMINAS)
-- Soporta el módulo LiquidacionNomina.java con garantía de no duplicidad mensual
CREATE TABLE IF NOT EXISTS nominas (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    trabajador_id   INTEGER NOT NULL,
    mes             INTEGER CHECK(mes BETWEEN 1 AND 12 OR mes = 99),
    anio            INTEGER,
    salario_base    REAL NOT NULL,
    deduccion_ips   REAL NOT NULL,
    bonificaciones  REAL DEFAULT 0.0,
    salario_neto    REAL NOT NULL,
    fecha_emision   TEXT DEFAULT (CURRENT_DATE),
    FOREIGN KEY (trabajador_id) REFERENCES trabajadores(id) ON DELETE CASCADE,
    UNIQUE(trabajador_id, mes, anio) -- Impide pagar dos veces el mismo mes al mismo empleado
);

-- 5. GESTIÓN DE LICENCIAS (VACACIONES)
-- Soporta el módulo ControlVacaciones.java
CREATE TABLE IF NOT EXISTS vacaciones (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    trabajador_id  INTEGER NOT NULL,
    anio_devengado INTEGER NOT NULL,
    dias_derecho   INTEGER NOT NULL,
    dias_usados    INTEGER DEFAULT 0,
    estado         TEXT CHECK(estado IN ('PENDIENTE', 'DISFRUTANDO', 'COMPLETADO')),
    FOREIGN KEY (trabajador_id) REFERENCES trabajadores(id) ON DELETE CASCADE
);

-- 6. SEGURIDAD Y CUMPLIMIENTO (AUDITORÍA)
-- Soporta el módulo AuditoriaLegajos.java para trazabilidad total
CREATE TABLE IF NOT EXISTS auditoria_logs (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    operacion      TEXT NOT NULL, -- INSERT, UPDATE, DELETE
    tabla          TEXT NOT NULL,
    referencia_id  INTEGER,
    fecha_hora     TEXT DEFAULT (CURRENT_TIMESTAMP),
    detalles       TEXT
);

-- 7. LEGAJO DIGITAL (DOCUMENTOS)
-- Soporta el módulo SubirDocumentos.java para la gestión de archivos físicos
CREATE TABLE IF NOT EXISTS documentos_legajo (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    trabajador_id  INTEGER NOT NULL,
    nombre_archivo TEXT NOT NULL,
    tipo_documento TEXT, -- Ejemplo: 'FOTO', 'CONTRATO', 'IDENTIFICACIÓN'
    ruta_archivo   TEXT NOT NULL, -- Ruta relativa: storage/documentos/ID/archivo.ext
    fecha_subida   TEXT DEFAULT (CURRENT_TIMESTAMP),
    FOREIGN KEY (trabajador_id) REFERENCES trabajadores(id) ON DELETE CASCADE
);