-- =====================================================================
-- Migración: solo hora de inicio, tipo de documento (DNI / C.E.) y
-- centro asistencial único.
-- Ejecutar UNA sola vez contra tu base de datos existente (miconsulta_db).
-- Recomendado: haz un respaldo antes (Server > Data Export en Workbench).
--
-- Qué hace:
--   1) horario_medico: elimina la columna hora_fin (y su CHECK). Las citas
--      solo manejan hora de inicio, porque la duración real de la
--      atención no se conoce de antemano.
--   2) paciente: agrega tipo_documento (DNI / CE) y digito_verificador,
--      amplía el número de documento a 12 caracteres (el C.E. tiene de 9
--      a 12 dígitos) y elimina tipo_seguro.
--   3) Deja un solo centro asistencial para todos los médicos.
--   4) Cambia "Agenda de Médico" por "Agenda Médica" en Información General.
-- =====================================================================

USE miconsulta_db;

SET SQL_SAFE_UPDATES = 0;

-- ---------------------------------------------------------------------
-- 1) Quitar hora_fin
-- ---------------------------------------------------------------------
ALTER TABLE horario_medico DROP CONSTRAINT chk_horario_rango;
ALTER TABLE horario_medico DROP COLUMN hora_fin;

-- ---------------------------------------------------------------------
-- 2) Tipo de documento en paciente
--    Para ampliar paciente.dni hay que soltar temporalmente las FK que
--    apuntan a esa columna y volver a crearlas al final.
-- ---------------------------------------------------------------------
ALTER TABLE usuario      DROP FOREIGN KEY fk_usuario_paciente;
ALTER TABLE cita         DROP FOREIGN KEY fk_cita_paciente;
ALTER TABLE lista_espera DROP FOREIGN KEY fk_espera_paciente;

ALTER TABLE paciente DROP CONSTRAINT chk_dni_formato;

ALTER TABLE paciente
    MODIFY COLUMN dni VARCHAR(12) NOT NULL,
    ADD COLUMN tipo_documento ENUM('DNI', 'CE') NOT NULL DEFAULT 'DNI' AFTER dni,
    ADD COLUMN digito_verificador VARCHAR(1) NULL AFTER tipo_documento,
    DROP COLUMN tipo_seguro;

ALTER TABLE usuario      MODIFY COLUMN dni_paciente VARCHAR(12) NULL;
ALTER TABLE cita         MODIFY COLUMN dni_paciente VARCHAR(12) NOT NULL;
ALTER TABLE lista_espera MODIFY COLUMN dni_paciente VARCHAR(12) NOT NULL;

ALTER TABLE paciente ADD CONSTRAINT chk_documento_formato CHECK (
    (tipo_documento = 'DNI' AND dni REGEXP '^[0-9]{8}$')
    OR (tipo_documento = 'CE' AND dni REGEXP '^[0-9]{9,12}$')
);

ALTER TABLE usuario
    ADD CONSTRAINT fk_usuario_paciente FOREIGN KEY (dni_paciente) REFERENCES paciente(dni);
ALTER TABLE cita
    ADD CONSTRAINT fk_cita_paciente FOREIGN KEY (dni_paciente) REFERENCES paciente(dni);
ALTER TABLE lista_espera
    ADD CONSTRAINT fk_espera_paciente FOREIGN KEY (dni_paciente) REFERENCES paciente(dni);

-- ---------------------------------------------------------------------
-- 3) Un solo centro asistencial (antes: Pol. Chincha, Pol. Metropolitano
--    Arequipa, etc.). Si prefieres otro centro, cambia el texto aquí.
-- ---------------------------------------------------------------------
UPDATE medico
SET centro_asistencial = 'Hospital Nacional Edgardo Rebagliati Martins - Jesús María, Lima';

UPDATE paciente
SET centro_asistencial = 'Hospital Nacional Edgardo Rebagliati Martins - Jesús María, Lima'
WHERE centro_asistencial IS NOT NULL;

-- ---------------------------------------------------------------------
-- 4) "Agenda de Médico" -> "Agenda Médica" en las preguntas frecuentes
-- ---------------------------------------------------------------------
UPDATE informacion_general
SET titulo    = REPLACE(titulo,    'Agenda de Médico', 'Agenda Médica'),
    contenido = REPLACE(contenido, 'Agenda de Médico', 'Agenda Médica');

SET SQL_SAFE_UPDATES = 1;

-- Verificación rápida
SELECT DISTINCT centro_asistencial FROM medico;
SELECT dni, tipo_documento, digito_verificador FROM paciente LIMIT 10;
