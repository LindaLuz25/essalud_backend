package pe.edu.idat.essaludmiconsulta.dto;

import java.time.LocalDate;
import java.util.List;

// EFI: ventana permitida para reprogramar una cita (mes siguiente al de
// la cita, sin su primer día hábil) y los cupos libres de todos los médicos
// de la misma especialidad
// dentro de esa ventana.
public record OpcionesReprogramacionResponse(
        LocalDate desde,
        LocalDate hasta,
        List<HorarioResponse> horarios
) {
}
