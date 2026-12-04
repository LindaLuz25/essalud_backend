package pe.edu.idat.essaludmiconsulta.model.enums;

public enum EstadoCita {
    // Cita agendada que todavía no ocurre ("Cita por Atender").
    PENDIENTE,
    CANCELADA,
    ASISTIO,
    NO_ASISTIO,
    // HU-11: el área administrativa (EFI) propuso un nuevo horario para
    // esta cita (ej. el médico no atenderá ese día) y está a la espera de
    // que el paciente acepte o rechace desde Mi Consulta. Las opciones
    // viven en Cita.opcionesReprogramacion y el motivo en motivoReprogramacion.
    PENDIENTE_REPROGRAMACION
}
