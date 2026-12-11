USE miconsulta_db;

-- Cambia aquí el id de la especialidad a eliminar
SET @id_especialidad := 2;

-- =====================================================================
-- PASO 1: VER QUÉ ESTÁ LIGADO (solo consulta, no borra nada)
-- =====================================================================
SELECT cmp, CONCAT(nombres, ' ', apellido_paterno, ' ', apellido_materno) AS medico
FROM medico WHERE id_especialidad = @id_especialidad;

SELECT COUNT(*) AS horarios
FROM horario_medico h JOIN medico m ON m.cmp = h.cmp_medico
WHERE m.id_especialidad = @id_especialidad;

SELECT c.id_cita, c.dni_paciente, c.estado, h.fecha, h.hora_inicio
FROM cita c
JOIN horario_medico h ON h.id_horario = c.id_horario
JOIN medico m ON m.cmp = h.cmp_medico
WHERE m.id_especialidad = @id_especialidad;

-- =====================================================================
-- PASO 2: ELIMINAR (en orden, dentro de una transacción)
-- =====================================================================
SET SQL_SAFE_UPDATES = 0;
START TRANSACTION;

-- 2.1 Opciones de reprogramación que usan horarios de esos médicos,
--     o que pertenecen a citas en horarios de esos médicos
DELETE o FROM cita_opcion_reprogramacion o
JOIN horario_medico h ON h.id_horario = o.id_horario
JOIN medico m ON m.cmp = h.cmp_medico
WHERE m.id_especialidad = @id_especialidad;

DELETE o FROM cita_opcion_reprogramacion o
JOIN cita c ON c.id_cita = o.id_cita
JOIN horario_medico h ON h.id_horario = c.id_horario
JOIN medico m ON m.cmp = h.cmp_medico
WHERE m.id_especialidad = @id_especialidad;

-- 2.2 Citas en horarios de esos médicos
DELETE c FROM cita c
JOIN horario_medico h ON h.id_horario = c.id_horario
JOIN medico m ON m.cmp = h.cmp_medico
WHERE m.id_especialidad = @id_especialidad;

-- 2.3 Horarios de esos médicos
DELETE h FROM horario_medico h
JOIN medico m ON m.cmp = h.cmp_medico
WHERE m.id_especialidad = @id_especialidad;

-- 2.4 Usuarios de login de esos médicos (si tuvieran)
DELETE u FROM usuario u
JOIN medico m ON m.cmp = u.cmp_medico
WHERE m.id_especialidad = @id_especialidad;

-- 2.5 Médicos
DELETE FROM medico WHERE id_especialidad = @id_especialidad;

-- 2.6 Requisitos vinculados y lista de espera
DELETE FROM especialidad_requisito WHERE id_especialidad = @id_especialidad;
DELETE FROM lista_espera WHERE id_especialidad = @id_especialidad;

-- 2.7 La especialidad
DELETE FROM especialidad WHERE id_especialidad = @id_especialidad;

COMMIT;
SET SQL_SAFE_UPDATES = 1;

-- Verificación: debe devolver 0
SELECT COUNT(*) AS queda FROM especialidad WHERE id_especialidad = @id_especialidad;
