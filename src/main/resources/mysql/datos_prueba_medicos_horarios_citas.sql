-- =====================================================================
-- Datos de prueba: especialidades, médicos, horarios y citas
-- Para poder probar EFI (buscar citas por atender, reprogramar y crear
-- horarios) y Mi Consulta (agendar).
--
-- Se puede ejecutar varias veces: no duplica nada.
--   - Especialidades: se identifican por nombre.
--   - Médicos: se identifican por nombres + apellidos (si ya existen con
--     otro CMP, se respetan y NO se crean de nuevo).
--   - Horarios: la BD impide repetir médico + fecha + hora de inicio.
--   - Citas: solo se crea una si ese paciente no tiene ya una por atender.
-- Requiere haber corrido antes las migraciones
-- (migracion_hora_inicio_documento_centro.sql y migracion_estados_cita.sql).
-- =====================================================================

USE miconsulta_db;

-- ---------------------------------------------------------------------
-- 1) ESPECIALIDADES
-- ---------------------------------------------------------------------
INSERT IGNORE INTO especialidad (nombre, descripcion, activo) VALUES
    ('Cardiología',      'Diagnóstico y tratamiento de enfermedades del corazón', 1),
    ('Dermatología',     'Enfermedades de la piel, cabello y uñas', 1),
    ('Ginecología',      'Salud del sistema reproductor femenino', 1),
    ('Medicina General', 'Atención primaria y evaluación general', 1),
    ('Odontología',      'Salud bucal y dental', 1),
    ('Pediatría',        'Atención médica de niños y adolescentes', 1),
    ('Traumatología',    'Lesiones y enfermedades de huesos y articulaciones', 1);

-- Por si alguna existía desactivada
UPDATE especialidad SET activo = 1
WHERE nombre IN ('Cardiología', 'Dermatología', 'Ginecología', 'Medicina General',
                 'Odontología', 'Pediatría', 'Traumatología');

-- Opcional: ocultar la especialidad de pruebas "QA Cupo Anticipado"
-- UPDATE especialidad SET activo = 0 WHERE nombre = 'QA Cupo Anticipado';

-- ---------------------------------------------------------------------
-- 2) MÉDICOS (todos en el mismo centro)
-- ---------------------------------------------------------------------
INSERT INTO medico (cmp, nombres, apellido_paterno, apellido_materno, id_especialidad, centro_asistencial, activo)
SELECT n.cmp, n.nombres, n.ap, n.am, e.id_especialidad,
       'Hospital Nacional Edgardo Rebagliati Martins - Jesús María, Lima', 1
FROM (
    SELECT '071001' AS cmp, 'Rosa'     AS nombres, 'Delgado'  AS ap, 'Salinas'   AS am, 'Cardiología'      AS esp UNION ALL
    SELECT '071002', 'Manuel',   'Torres',   'Vega',      'Cardiología'      UNION ALL
    SELECT '071003', 'Jorge',    'Aguilar',  'Ponce',     'Dermatología'     UNION ALL
    SELECT '071004', 'Patricia', 'Salazar',  'Ibañez',    'Dermatología'     UNION ALL
    SELECT '071005', 'Maritza',  'Flores',   'Rosado',    'Ginecología'      UNION ALL
    SELECT '071006', 'Elena',    'Castro',   'Nuñez',     'Ginecología'      UNION ALL
    SELECT '071007', 'Carlos',   'Ramírez',  'Soto',      'Medicina General' UNION ALL
    SELECT '071008', 'Luis',     'Cardenas', 'Mendoza',   'Odontología'      UNION ALL
    SELECT '071009', 'Carmen',   'Rios',     'Paredes',   'Odontología'      UNION ALL
    SELECT '071010', 'Sandra',   'Manrique', 'Vizcardo',  'Pediatría'        UNION ALL
    SELECT '071011', 'Julia',    'Obando',   'Rojas',     'Pediatría'        UNION ALL
    SELECT '071012', 'Fernando', 'Guerra',   'Silva',     'Traumatología'    UNION ALL
    SELECT '071013', 'Diana',    'Espinoza', 'Cueva',     'Traumatología'
) AS n
JOIN especialidad e ON e.nombre = n.esp
WHERE NOT EXISTS (
    SELECT 1 FROM medico m
    WHERE m.nombres = n.nombres AND m.apellido_paterno = n.ap AND m.apellido_materno = n.am
)
AND NOT EXISTS (SELECT 1 FROM medico m2 WHERE m2.cmp = n.cmp);

-- ---------------------------------------------------------------------
-- 3) HORARIOS (cupos DISPONIBLES)
--    Para cada médico activo: de lunes a viernes, desde mañana y por los
--    próximos 30 días, 5 cupos al día (solo hora de inicio):
--    08:00, 09:30, 11:00, 15:00 y 16:30.
-- ---------------------------------------------------------------------
INSERT IGNORE INTO horario_medico (cmp_medico, fecha, hora_inicio, estado, liberado_por_cancelacion, version)
SELECT m.cmp, d.fecha, h.hora, 'DISPONIBLE', 0, 0
FROM medico m
CROSS JOIN (
    SELECT CURDATE() + INTERVAL (u.n + t.n * 10 + 1) DAY AS fecha
    FROM (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) u
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2) t
) AS d
CROSS JOIN (
    SELECT TIME('08:00:00') AS hora UNION ALL
    SELECT TIME('09:30:00') UNION ALL
    SELECT TIME('11:00:00') UNION ALL
    SELECT TIME('15:00:00') UNION ALL
    SELECT TIME('16:30:00')
) AS h
WHERE m.activo = 1
  AND DAYOFWEEK(d.fecha) BETWEEN 2 AND 6;   -- 2 = lunes ... 6 = viernes

-- ---------------------------------------------------------------------
-- 4) PACIENTES DE PRUEBA + SU USUARIO
--    Login en Mi Consulta: usuario = número de DNI, contraseña = Admin123!
--    (mismo hash bcrypt que el usuario admin de migracion_HU11_reprogramacion.sql)
--    CAMBIA los correos por uno tuyo si quieres ver llegar las
--    notificaciones (por ejemplo, la propuesta de reprogramación).
-- ---------------------------------------------------------------------
INSERT IGNORE INTO paciente
    (dni, tipo_documento, digito_verificador, nombres, apellido_paterno, apellido_materno,
     fecha_nacimiento, correo, telefono, afiliacion_activa)
VALUES
    ('70000001', 'DNI', '1', 'Ana',    'Quispe',  'Huamán', '1990-03-15', 'paciente1@example.com', '987654321', 1),
    ('70000002', 'DNI', '2', 'Pedro',  'Mamani',  'Torres', '1985-07-22', 'paciente2@example.com', '987654322', 1),
    ('70000003', 'DNI', '3', 'Lucía',  'Gonzales','Ríos',   '1998-11-05', 'paciente3@example.com', '987654323', 1),
    ('70000004', 'DNI', '4', 'Miguel', 'Chávez',  'Flores', '1979-01-30', 'paciente4@example.com', '987654324', 1);

INSERT IGNORE INTO usuario (username, password_hash, rol, dni_paciente, activo) VALUES
    ('70000001', '$2b$10$uMmEAdY8y23WDg4Pe8Gml.cjapJGmlwG2Z.BmBsg2tqtw6sMnspUS', 'PACIENTE', '70000001', 1),
    ('70000002', '$2b$10$uMmEAdY8y23WDg4Pe8Gml.cjapJGmlwG2Z.BmBsg2tqtw6sMnspUS', 'PACIENTE', '70000002', 1),
    ('70000003', '$2b$10$uMmEAdY8y23WDg4Pe8Gml.cjapJGmlwG2Z.BmBsg2tqtw6sMnspUS', 'PACIENTE', '70000003', 1),
    ('70000004', '$2b$10$uMmEAdY8y23WDg4Pe8Gml.cjapJGmlwG2Z.BmBsg2tqtw6sMnspUS', 'PACIENTE', '70000004', 1);

-- ---------------------------------------------------------------------
-- 5) CITAS POR ATENDER (para que EFI tenga citas que mostrar/reprogramar)
--    Cada paciente toma el primer cupo libre de un médico distinto,
--    a partir de 3 días desde hoy.
-- ---------------------------------------------------------------------
INSERT INTO cita (dni_paciente, id_horario, estado, fecha_registro)
SELECT p.dni, (
    SELECT h.id_horario
    FROM horario_medico h
    JOIN medico m ON m.cmp = h.cmp_medico
    WHERE m.nombres = p.med_nombres AND m.apellido_paterno = p.med_ap
      AND h.estado = 'DISPONIBLE'
      AND h.fecha >= CURDATE() + INTERVAL 3 DAY
      AND NOT EXISTS (SELECT 1 FROM cita c2 WHERE c2.id_horario = h.id_horario)
    ORDER BY h.fecha, h.hora_inicio
    LIMIT 1
), 'PENDIENTE', NOW()
FROM (
    SELECT '70000001' AS dni, 'Rosa'   AS med_nombres, 'Delgado' AS med_ap UNION ALL
    SELECT '70000002', 'Carlos', 'Ramírez' UNION ALL
    SELECT '70000003', 'Sandra', 'Manrique' UNION ALL
    SELECT '70000004', 'Fernando', 'Guerra'
) AS p
WHERE NOT EXISTS (
    SELECT 1 FROM cita c
    WHERE c.dni_paciente = p.dni AND c.estado IN ('PENDIENTE', 'PENDIENTE_REPROGRAMACION')
);

-- Los cupos que quedaron con cita pasan a RESERVADO
SET SQL_SAFE_UPDATES = 0;
UPDATE horario_medico h
JOIN cita c ON c.id_horario = h.id_horario
SET h.estado = 'RESERVADO'
WHERE c.estado IN ('PENDIENTE', 'PENDIENTE_REPROGRAMACION')
  AND h.estado = 'DISPONIBLE';
SET SQL_SAFE_UPDATES = 1;

-- ---------------------------------------------------------------------
-- Verificación
-- ---------------------------------------------------------------------
SELECT e.nombre AS especialidad, m.cmp, CONCAT(m.nombres, ' ', m.apellido_paterno, ' ', m.apellido_materno) AS medico,
       SUM(h.estado = 'DISPONIBLE') AS cupos_disponibles
FROM medico m
JOIN especialidad e ON e.id_especialidad = m.id_especialidad
LEFT JOIN horario_medico h ON h.cmp_medico = m.cmp AND h.fecha > CURDATE()
GROUP BY e.nombre, m.cmp, medico
ORDER BY e.nombre, medico;

SELECT c.id_cita, c.dni_paciente, e.nombre AS especialidad,
       CONCAT(m.nombres, ' ', m.apellido_paterno) AS medico, h.fecha, h.hora_inicio, c.estado
FROM cita c
JOIN horario_medico h ON h.id_horario = c.id_horario
JOIN medico m ON m.cmp = h.cmp_medico
JOIN especialidad e ON e.id_especialidad = m.id_especialidad
WHERE c.estado = 'PENDIENTE'
ORDER BY h.fecha;
