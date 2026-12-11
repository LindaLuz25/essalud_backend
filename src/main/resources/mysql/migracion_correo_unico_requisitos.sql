-- =====================================================================
-- Migración: correo único por cuenta + requisitos y recomendaciones por
-- especialidad.
-- Ejecutar contra tu base de datos (miconsulta_db). Se puede ejecutar
-- más de una vez sin duplicar los requisitos.
-- =====================================================================

USE miconsulta_db;

SET SQL_SAFE_UPDATES = 0;

-- ---------------------------------------------------------------------
-- 1) CORREO ÚNICO
-- ---------------------------------------------------------------------
-- Normaliza los correos (minúsculas, sin espacios) y deja NULL los vacíos.
UPDATE paciente SET correo = LOWER(TRIM(correo)) WHERE correo IS NOT NULL;
UPDATE paciente SET correo = NULL WHERE correo = '';

-- Revisa si hay correos repetidos ANTES de crear la restricción.
-- Si esta consulta devuelve filas, cambia el correo de esas cuentas
-- (UPDATE paciente SET correo = '...' WHERE dni = '...') y vuelve a
-- ejecutar el script; si no devuelve nada, todo está bien.
SELECT correo, COUNT(*) AS cuentas, GROUP_CONCAT(dni) AS documentos
FROM paciente
WHERE correo IS NOT NULL
GROUP BY correo
HAVING COUNT(*) > 1;

-- Crea la restricción (solo si todavía no existe).
SET @existe := (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'paciente'
                  AND CONSTRAINT_NAME = 'uq_paciente_correo');
SET @sql := IF(@existe = 0,
               'ALTER TABLE paciente ADD CONSTRAINT uq_paciente_correo UNIQUE (correo)',
               'SELECT ''uq_paciente_correo ya existe'' AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------
-- 2) REQUISITOS Y RECOMENDACIONES
--    obligatorio = 1 -> se muestra como "obligatorio"
--    obligatorio = 0 -> se muestra como "recomendado"
-- ---------------------------------------------------------------------
INSERT IGNORE INTO requisito (nombre, descripcion) VALUES
    ('Documento de identidad',             'DNI o Carné de Extranjería vigente'),
    ('Llegar con anticipación',            'Preséntate 15 minutos antes de tu hora de inicio'),
    ('Lista de medicamentos actuales',     'Nombre y dosis de los medicamentos que tomas actualmente'),
    ('Exámenes cardiológicos previos',     'Electrocardiogramas, ecocardiogramas u otros resultados anteriores, si los tienes'),
    ('Piel sin cremas ni maquillaje',      'Evita aplicar cremas, maquillaje o esmalte en la zona a evaluar'),
    ('Fotos de la evolución de la lesión', 'Si la lesión cambió con el tiempo, trae fotos de cómo se veía antes'),
    ('Fecha de última menstruación',       'Ten presente la fecha de tu última menstruación'),
    ('Resultados ginecológicos previos',   'Papanicolaou, ecografías u otros resultados anteriores, si los tienes'),
    ('Exámenes de laboratorio recientes',  'Resultados de análisis de los últimos 3 meses, si los tienes'),
    ('Higiene bucal previa',               'Cepíllate los dientes antes de tu cita'),
    ('Radiografías dentales previas',      'Si tienes radiografías dentales anteriores, tráelas'),
    ('Carné de vacunación / CRED',         'Carné de vacunación o de control de crecimiento y desarrollo del menor'),
    ('Documento de identidad del menor',   'DNI o Carné de Extranjería del menor'),
    ('Acompañamiento de un adulto',        'El menor debe asistir con su padre, madre o apoderado'),
    ('Radiografías o imágenes previas',    'Radiografías, tomografías o resonancias de la zona afectada, si las tienes'),
    ('Ropa cómoda',                        'Usa ropa holgada que permita evaluar la zona afectada');

INSERT IGNORE INTO especialidad_requisito (id_especialidad, id_requisito, obligatorio)
SELECT e.id_especialidad, r.id_requisito, x.obligatorio
FROM (
    -- Para todas las especialidades
    SELECT 'Cardiología'      AS esp, 'Documento de identidad' AS req, 1 AS obligatorio UNION ALL
    SELECT 'Dermatología',     'Documento de identidad', 1 UNION ALL
    SELECT 'Ginecología',      'Documento de identidad', 1 UNION ALL
    SELECT 'Medicina General', 'Documento de identidad', 1 UNION ALL
    SELECT 'Odontología',      'Documento de identidad', 1 UNION ALL
    SELECT 'Pediatría',        'Documento de identidad', 1 UNION ALL
    SELECT 'Traumatología',    'Documento de identidad', 1 UNION ALL
    SELECT 'Cardiología',      'Llegar con anticipación', 0 UNION ALL
    SELECT 'Dermatología',     'Llegar con anticipación', 0 UNION ALL
    SELECT 'Ginecología',      'Llegar con anticipación', 0 UNION ALL
    SELECT 'Medicina General', 'Llegar con anticipación', 0 UNION ALL
    SELECT 'Odontología',      'Llegar con anticipación', 0 UNION ALL
    SELECT 'Pediatría',        'Llegar con anticipación', 0 UNION ALL
    SELECT 'Traumatología',    'Llegar con anticipación', 0 UNION ALL
    -- Cardiología
    SELECT 'Cardiología',      'Exámenes cardiológicos previos', 0 UNION ALL
    SELECT 'Cardiología',      'Lista de medicamentos actuales', 0 UNION ALL
    -- Dermatología
    SELECT 'Dermatología',     'Piel sin cremas ni maquillaje', 0 UNION ALL
    SELECT 'Dermatología',     'Fotos de la evolución de la lesión', 0 UNION ALL
    -- Ginecología
    SELECT 'Ginecología',      'Fecha de última menstruación', 0 UNION ALL
    SELECT 'Ginecología',      'Resultados ginecológicos previos', 0 UNION ALL
    -- Medicina General
    SELECT 'Medicina General', 'Lista de medicamentos actuales', 0 UNION ALL
    SELECT 'Medicina General', 'Exámenes de laboratorio recientes', 0 UNION ALL
    -- Odontología
    SELECT 'Odontología',      'Higiene bucal previa', 0 UNION ALL
    SELECT 'Odontología',      'Radiografías dentales previas', 0 UNION ALL
    -- Pediatría
    SELECT 'Pediatría',        'Documento de identidad del menor', 1 UNION ALL
    SELECT 'Pediatría',        'Carné de vacunación / CRED', 1 UNION ALL
    SELECT 'Pediatría',        'Acompañamiento de un adulto', 1 UNION ALL
    -- Traumatología
    SELECT 'Traumatología',    'Radiografías o imágenes previas', 0 UNION ALL
    SELECT 'Traumatología',    'Ropa cómoda', 0
) AS x
JOIN especialidad e ON e.nombre = x.esp
JOIN requisito r    ON r.nombre = x.req;

SET SQL_SAFE_UPDATES = 1;

-- Verificación
SELECT e.nombre AS especialidad, r.nombre AS requisito,
       IF(er.obligatorio = 1, 'obligatorio', 'recomendado') AS tipo
FROM especialidad_requisito er
JOIN especialidad e ON e.id_especialidad = er.id_especialidad
JOIN requisito r    ON r.id_requisito = er.id_requisito
ORDER BY e.nombre, er.obligatorio DESC, r.nombre;
