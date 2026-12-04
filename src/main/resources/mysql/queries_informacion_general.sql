-- =====================================================================
-- Queries para administrar las Preguntas Frecuentes (Información General)
-- Tabla: informacion_general  (HU-08 / RF-10)
--
-- Columnas: id_informacion, titulo, contenido, categoria, orden, activo
--   - categoria: AGENDAMIENTO, GESTION_CITAS, ATENCION (agrupa las preguntas)
--   - orden:     posición dentro de su categoría (1, 2, 3...)
--   - activo:    1 = se muestra, 0 = oculta (sin borrarla)
--
-- Cómo usarlo:
--   1) Ejecuta el SELECT del paso 0 para ver el id de cada pregunta.
--   2) Copia el bloque que necesites, cambia el id / textos y ejecútalo.
-- Todas usan WHERE por id_informacion (la PK), así que funcionan con el
-- "safe updates" de Workbench activado.
-- =====================================================================

USE miconsulta_db;

-- ---------------------------------------------------------------------
-- 0) Ver todas las preguntas con su id
-- ---------------------------------------------------------------------
SELECT id_informacion, categoria, orden, activo, titulo
FROM informacion_general
ORDER BY categoria, orden;

-- ---------------------------------------------------------------------
-- 1) MODIFICAR una pregunta (título y/o respuesta)
-- ---------------------------------------------------------------------
UPDATE informacion_general
SET titulo    = '¿Nuevo título de la pregunta?',
    contenido = 'Nueva respuesta para la pregunta.'
WHERE id_informacion = 1;

-- Solo la respuesta:
UPDATE informacion_general
SET contenido = 'Nueva respuesta para la pregunta.'
WHERE id_informacion = 2;

-- Cambiar de categoría u orden:
UPDATE informacion_general
SET categoria = 'GESTION_CITAS',
    orden     = 2
WHERE id_informacion = 3;

-- ---------------------------------------------------------------------
-- 2) OCULTAR una pregunta (recomendado: se puede volver a mostrar)
-- ---------------------------------------------------------------------
UPDATE informacion_general SET activo = 0 WHERE id_informacion = 4;

-- Volver a mostrarla:
UPDATE informacion_general SET activo = 1 WHERE id_informacion = 4;

-- ---------------------------------------------------------------------
-- 3) ELIMINAR una pregunta definitivamente
-- ---------------------------------------------------------------------
DELETE FROM informacion_general WHERE id_informacion = 5;

-- Eliminar varias a la vez:
DELETE FROM informacion_general WHERE id_informacion IN (5, 6);

-- ---------------------------------------------------------------------
-- 4) AGREGAR una pregunta nueva
-- ---------------------------------------------------------------------
INSERT INTO informacion_general (titulo, contenido, categoria, orden, activo)
VALUES ('¿Texto de la nueva pregunta?',
        'Respuesta de la nueva pregunta.',
        'ATENCION', 2, 1);

-- ---------------------------------------------------------------------
-- 5) Correcciones sugeridas a las preguntas actuales
--    (los textos originales mencionan la hora de atención y "Agenda de
--    Médico"; estos los alinean con los cambios recientes)
-- ---------------------------------------------------------------------
SET SQL_SAFE_UPDATES = 0;

UPDATE informacion_general
SET contenido = 'Sí. Si ya tienes un médico de tu preferencia, ingresa a la sección "Agenda Médica" para consultar los días y horas de inicio de atención que tiene programados durante el mes. Es solo informativo: no reserva ni asigna ningún cupo, pero te sirve para planificar con anticipación cuándo agendar tu próxima cita.'
WHERE titulo = '¿Puedo ver la agenda de mi médico de cabecera?';

UPDATE informacion_general
SET contenido = 'Ingresa a la plataforma, selecciona la especialidad, elige un médico y la fecha y hora de inicio disponibles, y confirma el agendamiento. Recibirás una confirmación por correo electrónico.'
WHERE titulo = '¿Cómo agendo una cita médica?';

SET SQL_SAFE_UPDATES = 1;
