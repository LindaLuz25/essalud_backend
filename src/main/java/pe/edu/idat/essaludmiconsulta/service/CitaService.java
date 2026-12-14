package pe.edu.idat.essaludmiconsulta.service;

import pe.edu.idat.essaludmiconsulta.dto.CitaResponse;
import pe.edu.idat.essaludmiconsulta.dto.OpcionesReprogramacionResponse;

import java.time.LocalDate;
import java.util.List;

public interface CitaService {

    /**
     * Agenda una nueva cita tomando un horario DISPONIBLE.
     * Debe fallar de forma controlada (CupoNoDisponibleException) si
     * otro paciente tomó el cupo en el mismo instante (concurrencia).
     */
    CitaResponse agendarCita(String dniPaciente, Long idHorario);

    /**
     * Cancelación por parte del paciente. Solo se permite mientras la
     * cita todavía no ha ocurrido.
     * Dispara el algoritmo de liberación inmediata del cupo.
     * @param dniSolicitante DNI del paciente autenticado (del token JWT);
     *                       se valida que sea el dueño de la cita.
     */
    CitaResponse cancelarCita(Long idCita, String motivo, String dniSolicitante);

    /**
     * RN-07/HU-10: mueve una cita PENDIENTE a un nuevo horario DISPONIBLE.
     * El horario anterior se libera igual que en una cancelación. La cita
     * sigue PENDIENTE (Cita por Atender) sobre el nuevo horario.
     */
    CitaResponse reprogramarCita(Long idCita, Long idNuevoHorario, String dniSolicitante);

    /**
     * HU-11: el área administrativa (EFI) propone una o varias opciones de
     * horario para una cita PENDIENTE (ej. el médico no
     * atenderá ese día) e indica el motivo. La cita pasa a
     * PENDIENTE_REPROGRAMACION y TODOS los horarios propuestos quedan
     * RESERVADO (nadie más puede tomarlos) mientras el paciente decide
     * cuál prefiere. No cambia el horario actual todavía — eso ocurre
     * recién si el paciente acepta una de las opciones.
     */
    CitaResponse proponerReprogramacion(Long idCita, List<Long> idsHorarios, String motivo);

    /**
     * HU-11: el paciente acepta UNA de las opciones propuestas. El horario
     * original se libera (mismo algoritmo FIFO de lista de espera que una
     * cancelación), las demás opciones no elegidas también se liberan, y
     * la cita pasa a tener el horario elegido y vuelve a quedar PENDIENTE
     * (Cita por Atender).
     * @param idHorarioElegido horario elegido por el paciente; debe ser una
     *                         de las opciones propuestas para esta cita.
     * @param dniSolicitante DNI del paciente autenticado; se valida titularidad.
     */
    CitaResponse aceptarReprogramacion(Long idCita, Long idHorarioElegido, String dniSolicitante);

    /**
     * HU-11: el paciente rechaza TODAS las opciones propuestas. Cada
     * horario propuesto se libera (algoritmo FIFO habitual) y la cita
     * queda CANCELADA — en la práctica el horario original ya no es
     * viable (por eso se propuso reprogramar), así que no tiene sentido
     * dejarla "activa" sobre un horario que el médico no va a atender.
     * @param dniSolicitante DNI del paciente autenticado; se valida titularidad.
     */
    CitaResponse rechazarReprogramacion(Long idCita, String dniSolicitante);

    /**
     * HU-11 / EFI: citas por atender en un rango de fechas,
     * para que el administrativo decida cuáles reprogramar (ej. el médico
     * avisó que no atenderá esos días). Si cmpMedico es null o vacío, trae las de TODOS
     * los médicos en ese rango (vista por defecto de EFI, ej. "citas del
     * mes"); si viene informado, acota a ese médico.
     */
    List<CitaResponse> buscarActivasPorMedicoYRango(String cmpMedico, LocalDate desde, LocalDate hasta);

    /**
     * RN-07 / RN-08: libera en milisegundos el horario asociado a una cita
     * cancelada y, de forma atómica:
     *   1. Marca el horario como DISPONIBLE nuevamente (visible para
     *      cualquier asegurado en la búsqueda de horarios).
     *   2. Notifica por correo a TODOS los asegurados en espera activa de
     *      esa especialidad — no se le asigna a nadie automáticamente,
     *      cada uno debe agendarlo por su cuenta; gana quien lo haga
     *      primero (protegido por el bloqueo pesimista de agendarCita).
     */
    void liberarYReasignarCupo(Long idHorario);

    List<CitaResponse> listarCitasPorPaciente(String dni);

    /**
     * EFI: ventana permitida para reprogramar la cita (mes siguiente al de
     * la cita, sin su primer día hábil) y los cupos libres de todos los
     * médicos de la misma especialidad
     * en esa ventana.
     */
    OpcionesReprogramacionResponse obtenerOpcionesReprogramacion(Long idCita);

    /**
     * EFI: cancela una cita por atender. El cupo queda CANCELADO (no se
     * vuelve a ofrecer) y se avisa al asegurado por correo.
     */
    CitaResponse cancelarCitaPorAdmin(Long idCita, String motivo);
}
