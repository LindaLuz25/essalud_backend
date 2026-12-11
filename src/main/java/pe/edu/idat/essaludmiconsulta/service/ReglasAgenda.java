package pe.edu.idat.essaludmiconsulta.service;

import pe.edu.idat.essaludmiconsulta.model.HorarioMedico;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * Reglas de fechas del agendamiento, en un solo lugar para que backend
 * y pantallas se comporten igual.
 *
 * - Un cupo solo se ofrece si su fecha y hora de inicio todavía no pasan.
 * - EFI programa cupos con hasta 4 meses de anticipación (según la
 *   entrevista al personal de admisión).
 * - Las reprogramaciones se ofrecen en el mes siguiente al de la cita,
 *   a partir del día posterior al primer día hábil (lunes a viernes) de
 *   ese mes.
 */
public final class ReglasAgenda {

    public static final int MESES_MAXIMOS_ANTICIPACION = 4;

    private ReglasAgenda() {
    }

    /** true si la fecha y hora de inicio del cupo todavía no han pasado. */
    public static boolean esFuturo(HorarioMedico h) {
        return LocalDateTime.of(h.getFecha(), h.getHoraInicio()).isAfter(LocalDateTime.now());
    }

    /** Última fecha en la que EFI puede crear un cupo. */
    public static LocalDate fechaMaximaCreacion() {
        return LocalDate.now().plusMonths(MESES_MAXIMOS_ANTICIPACION);
    }

    /** Primer día de la ventana de reprogramación para una cita en esa fecha. */
    public static LocalDate inicioVentanaReprogramacion(LocalDate fechaCita) {
        YearMonth mesSiguiente = YearMonth.from(fechaCita).plusMonths(1);
        LocalDate primerDiaHabil = siguienteDiaHabil(mesSiguiente.atDay(1));
        // El primer día hábil queda deshabilitado: la ventana empieza el
        // siguiente día hábil (ej. 1 de enero viernes -> lunes 4 de enero).
        return siguienteDiaHabil(primerDiaHabil.plusDays(1));
    }

    // Devuelve la misma fecha si es de lunes a viernes, o el lunes siguiente.
    private static LocalDate siguienteDiaHabil(LocalDate fecha) {
        LocalDate d = fecha;
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }

    /** Último día de la ventana de reprogramación (fin del mes siguiente). */
    public static LocalDate finVentanaReprogramacion(LocalDate fechaCita) {
        return YearMonth.from(fechaCita).plusMonths(1).atEndOfMonth();
    }

    public static boolean dentroDeVentanaReprogramacion(LocalDate fechaCita, LocalDate fechaOpcion) {
        return !fechaOpcion.isBefore(inicioVentanaReprogramacion(fechaCita))
                && !fechaOpcion.isAfter(finVentanaReprogramacion(fechaCita));
    }
}
