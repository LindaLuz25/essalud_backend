-- =====================================================================
-- Migración: estados de la cita y eliminación de reglas de 24 horas.
-- Ejecutar UNA sola vez contra tu base de datos (miconsulta_db), después
-- de migracion_hora_inicio_documento_centro.sql.
--
-- Qué hace:
--   1) Elimina el estado CONFIRMADA (ya no existe la confirmación por
--      llamada). Las citas que estaban CONFIRMADA pasan a PENDIENTE
--      ("Pendiente de asistencia").
--   2) Elimina la columna fecha_confirmacion (ya no se usa).
--   3) Actualiza las preguntas frecuentes: quita la de confirmación y
--      las menciones al plazo de 24 horas.
-- =====================================================================

USE miconsulta_db;

SET SQL_SAFE_UPDATES = 0;

-- 1) Estados
UPDATE cita SET estado = 'PENDIENTE' WHERE estado = 'CONFIRMADA';

ALTER TABLE cita
    MODIFY COLUMN estado ENUM('PENDIENTE', 'CANCELADA', 'ASISTIO', 'NO_ASISTIO', 'PENDIENTE_REPROGRAMACION')
        NOT NULL DEFAULT 'PENDIENTE';

-- 2) Columna sin uso
ALTER TABLE cita DROP COLUMN fecha_confirmacion;

-- 3) Preguntas frecuentes
DELETE FROM informacion_general
WHERE titulo = '¿Qué pasa si no confirmo mi cita?';

UPDATE informacion_general
SET contenido = 'Sí, puedes cancelarla tú mismo desde "Mis Citas" mientras la fecha de tu cita todavía no haya llegado. Si necesitas otro horario, puedes agendar una cita nueva.'
WHERE titulo = '¿Puedo cancelar mi cita?';

UPDATE informacion_general
SET contenido = 'Ingresa a la plataforma, selecciona la especialidad, elige un médico y la fecha y hora de inicio disponibles, y agenda tu cita. Recibirás el detalle de tu cita en tu correo electrónico.'
WHERE titulo = '¿Cómo agendo una cita médica?';

UPDATE informacion_general
SET contenido = 'Si el médico no va a atender en la fecha programada (por ejemplo, por vacaciones), el área administrativa te propondrá una o varias opciones de nuevo horario y te llegará un correo avisándote. Ingresa a EsSalud Mi Consulta y ve a "Mis Citas": verás tu cita como "Reprogramación pendiente", con esas opciones para que elijas la que prefieras, o rechaces todas si ninguna te sirve.'
WHERE titulo = '¿Qué pasa si el centro de salud me propone reprogramar mi cita?';

SET SQL_SAFE_UPDATES = 1;

-- Verificación
SELECT estado, COUNT(*) FROM cita GROUP BY estado;
SELECT id_informacion, titulo FROM informacion_general ORDER BY categoria, orden;
