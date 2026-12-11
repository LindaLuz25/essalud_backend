package pe.edu.idat.essaludmiconsulta.dto;

import pe.edu.idat.essaludmiconsulta.model.enums.EstadoHorario;

import java.time.LocalDate;
import java.time.LocalTime;

// EFI "Gestionar cupos": un cupo de un médico con su estado y, si está
// asignado, a qué cita/asegurado corresponde.
public record HorarioAdminResponse(
        Long idHorario,
        LocalDate fecha,
        LocalTime horaInicio,
        EstadoHorario estado,
        // Cita por atender que ocupa el cupo (null si no hay)
        Long idCita,
        String pacienteAsignado,
        // true si está reservado como opción de una propuesta de reprogramación
        Boolean opcionDeReprogramacion,
        // true si se puede borrar de la BD (libre y sin ningún historial)
        Boolean eliminable,
        // true si el cupo libre se puede cancelar (tiene historial y no se puede borrar)
        Boolean cancelable
) {
}
