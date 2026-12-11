package pe.edu.idat.essaludmiconsulta.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.idat.essaludmiconsulta.dto.AgendaMedicoResponse;
import pe.edu.idat.essaludmiconsulta.dto.CrearHorarioRequest;
import pe.edu.idat.essaludmiconsulta.dto.HorarioAdminResponse;
import pe.edu.idat.essaludmiconsulta.dto.HorarioResponse;
import pe.edu.idat.essaludmiconsulta.exception.CupoNoDisponibleException;
import pe.edu.idat.essaludmiconsulta.model.Cita;
import pe.edu.idat.essaludmiconsulta.model.HorarioMedico;
import pe.edu.idat.essaludmiconsulta.model.Medico;
import pe.edu.idat.essaludmiconsulta.model.enums.EstadoCita;
import pe.edu.idat.essaludmiconsulta.model.enums.EstadoHorario;
import pe.edu.idat.essaludmiconsulta.repository.CitaOpcionReprogramacionRepository;
import pe.edu.idat.essaludmiconsulta.repository.CitaRepository;
import pe.edu.idat.essaludmiconsulta.repository.HorarioMedicoRepository;
import pe.edu.idat.essaludmiconsulta.repository.MedicoRepository;
import pe.edu.idat.essaludmiconsulta.service.HorarioService;
import pe.edu.idat.essaludmiconsulta.service.ReglasAgenda;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HorarioServiceImpl implements HorarioService {

    private final HorarioMedicoRepository horarioMedicoRepository;
    private final MedicoRepository medicoRepository;
    private final CitaRepository citaRepository;
    private final CitaOpcionReprogramacionRepository opcionRepository;

    private static final List<EstadoCita> CITAS_ACTIVAS =
            List.of(EstadoCita.PENDIENTE, EstadoCita.PENDIENTE_REPROGRAMACION);

    @Override
    @Transactional(readOnly = true)
    public List<HorarioResponse> buscarDisponibles(Integer idEspecialidad, String cmpMedico,
                                                   LocalDate fecha, LocalDate desde) {

        if (cmpMedico != null && fecha != null) {
            // HU-03: cupos de un médico y una fecha exactos.
            return horarioMedicoRepository
                    .findByMedico_CmpAndFechaAndEstadoOrderByHoraInicioAsc(cmpMedico, fecha, EstadoHorario.DISPONIBLE)
                    .stream()
                    .filter(ReglasAgenda::esFuturo)   // no se ofrecen horas que ya pasaron
                    .map(this::toResponse)
                    .toList();
        }

        if (idEspecialidad != null) {
            // Búsqueda por especialidad (usada también en HU-11/HU-12 del Sprint 3
            // para mostrar disponibilidad general, incluyendo cupos liberados).
            LocalDate fechaDesde = (desde != null) ? desde : LocalDate.now();
            return horarioMedicoRepository
                    .buscarDisponiblesPorEspecialidad(idEspecialidad, fechaDesde)
                    .stream()
                    .filter(ReglasAgenda::esFuturo)   // no se ofrecen días ni horas que ya pasaron
                    .map(this::toResponse)
                    .toList();
        }

        throw new IllegalArgumentException(
                "Debe indicar 'idEspecialidad', o 'cmpMedico' junto con 'fecha'.");
    }

    @Override
    @Transactional
    public HorarioResponse crearHorario(CrearHorarioRequest request) {
        Medico medico = medicoRepository.findById(request.cmpMedico())
                .orElseThrow(() -> new IllegalArgumentException("El médico indicado no existe."));

        if (!Boolean.TRUE.equals(medico.getActivo())) {
            throw new IllegalArgumentException("El médico indicado no está activo.");
        }

        if (request.fecha().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("No se puede crear un horario en una fecha pasada.");
        }

        if (!LocalDateTime.of(request.fecha(), request.horaInicio()).isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("No se puede crear un horario en una hora que ya pasó.");
        }

        // Las citas se programan con hasta 4 meses de anticipación.
        if (request.fecha().isAfter(ReglasAgenda.fechaMaximaCreacion())) {
            throw new IllegalArgumentException("Solo se pueden crear horarios con hasta "
                    + ReglasAgenda.MESES_MAXIMOS_ANTICIPACION + " meses de anticipación.");
        }

        if (horarioMedicoRepository.existsByMedico_CmpAndFechaAndHoraInicio(
                request.cmpMedico(), request.fecha(), request.horaInicio())) {
            throw new CupoNoDisponibleException(
                    "Ya existe un horario para ese médico en esa fecha y hora.");
        }

        HorarioMedico horario = HorarioMedico.builder()
                .medico(medico)
                .fecha(request.fecha())
                .horaInicio(request.horaInicio())
                .estado(EstadoHorario.DISPONIBLE)
                .liberadoPorCancelacion(false)
                .version(0)
                .build();

        return toResponse(horarioMedicoRepository.save(horario));
    }

    // -----------------------------------------------------------------
    // HU-13: agenda institucional vigente de un médico para el mes
    // consultado — solo lectura, no reserva ni asigna ningún cupo.
    // -----------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<AgendaMedicoResponse> consultarAgendaMensual(String cmpMedico, int anio, int mes) {
        Medico medico = medicoRepository.findById(cmpMedico)
                .orElseThrow(() -> new IllegalArgumentException("El médico indicado no existe."));

        if (!Boolean.TRUE.equals(medico.getActivo())) {
            throw new IllegalArgumentException("El médico indicado no está activo.");
        }

        YearMonth mesConsultado = YearMonth.of(anio, mes);
        LocalDate desde = mesConsultado.atDay(1);
        LocalDate hasta = mesConsultado.atEndOfMonth();

        return horarioMedicoRepository.buscarPorMedicoYRangoFechas(cmpMedico, desde, hasta).stream()
                // Mismo criterio que el patrón semanal de HU-02: un horario
                // CANCELADO/BLOQUEADO no es parte de la agenda vigente.
                .filter(h -> h.getEstado() != EstadoHorario.CANCELADO && h.getEstado() != EstadoHorario.BLOQUEADO)
                .filter(ReglasAgenda::esFuturo)   // días u horas que ya pasaron no se muestran
                .map(this::toAgendaResponse)
                .toList();
    }

    // -----------------------------------------------------------------
    // EFI: gestión de cupos
    // -----------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<HorarioAdminResponse> listarParaAdmin(String cmpMedico, LocalDate desde, LocalDate hasta) {
        if (cmpMedico == null || cmpMedico.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el médico.");
        }
        return horarioMedicoRepository.buscarPorMedicoYRangoFechas(cmpMedico, desde, hasta).stream()
                .filter(ReglasAgenda::esFuturo)
                .map(this::toAdminResponse)
                .toList();
    }

    // Un cupo LIBRE (sin asegurado) se borra de la BD, siempre que nunca
    // haya sido usado por una cita ni ofrecido en una reprogramación (si
    // no, se rompería el historial).
    @Override
    @Transactional
    public void eliminarHorario(Long idHorario) {
        HorarioMedico h = horarioMedicoRepository.buscarPorIdConBloqueo(idHorario)
                .orElseThrow(() -> new CupoNoDisponibleException("El cupo no existe."));

        if (h.getEstado() == EstadoHorario.RESERVADO) {
            throw new CupoNoDisponibleException(
                    "Este cupo está asignado a un asegurado: cancela la cita en lugar de eliminar el cupo.");
        }
        if (!ReglasAgenda.esFuturo(h)) {
            throw new CupoNoDisponibleException("No se puede eliminar un cupo de una fecha u hora que ya pasó.");
        }
        if (tieneHistorial(h)) {
            throw new CupoNoDisponibleException(
                    "Este cupo tiene historial de citas, por eso no se puede eliminar. Puedes cancelarlo.");
        }
        horarioMedicoRepository.delete(h);
    }

    // Para cupos libres que no se pueden borrar (tienen historial): quedan
    // CANCELADOS y ya no se ofrecen a nadie.
    @Override
    @Transactional
    public void cancelarHorario(Long idHorario) {
        HorarioMedico h = horarioMedicoRepository.buscarPorIdConBloqueo(idHorario)
                .orElseThrow(() -> new CupoNoDisponibleException("El cupo no existe."));

        if (h.getEstado() != EstadoHorario.DISPONIBLE) {
            throw new CupoNoDisponibleException("Solo se pueden cancelar cupos disponibles (sin asegurado).");
        }
        if (!ReglasAgenda.esFuturo(h)) {
            throw new CupoNoDisponibleException("No se puede cancelar un cupo de una fecha u hora que ya pasó.");
        }
        h.setEstado(EstadoHorario.CANCELADO);
        h.setLiberadoPorCancelacion(false);
        horarioMedicoRepository.save(h);
    }

    private boolean tieneHistorial(HorarioMedico h) {
        return citaRepository.existsByHorario_IdHorario(h.getIdHorario())
                || opcionRepository.existsByHorario_IdHorario(h.getIdHorario());
    }

    private HorarioAdminResponse toAdminResponse(HorarioMedico h) {
        Cita cita = citaRepository.findByHorario_IdHorarioAndEstadoIn(h.getIdHorario(), CITAS_ACTIVAS).orElse(null);
        boolean libre = h.getEstado() == EstadoHorario.DISPONIBLE;
        boolean historial = libre && tieneHistorial(h);
        boolean esOpcion = h.getEstado() == EstadoHorario.RESERVADO && cita == null
                && opcionRepository.existsByHorario_IdHorario(h.getIdHorario());
        return new HorarioAdminResponse(
                h.getIdHorario(),
                h.getFecha(),
                h.getHoraInicio(),
                h.getEstado(),
                cita != null ? cita.getIdCita() : null,
                cita != null
                        ? cita.getPaciente().getNombres() + " " + cita.getPaciente().getApellidoPaterno()
                          + " (" + cita.getPaciente().getDni() + ")"
                        : null,
                esOpcion,
                libre && !historial,
                libre && historial);
    }

    private AgendaMedicoResponse toAgendaResponse(HorarioMedico h) {
        return new AgendaMedicoResponse(
                h.getFecha(),
                h.getFecha().getDayOfWeek(),
                h.getHoraInicio(),
                h.getEstado() == EstadoHorario.DISPONIBLE);
    }

    // Mapeo a DTO dentro de la transacción: evita exponer la entidad JPA
    // (y sus relaciones LAZY) directamente en la respuesta HTTP.
    private HorarioResponse toResponse(HorarioMedico h) {
        return new HorarioResponse(
                h.getIdHorario(),
                h.getMedico().getCmp(),
                h.getMedico().getNombres() + " " + h.getMedico().getApellidoPaterno() + " "
                        + h.getMedico().getApellidoMaterno(),
                h.getMedico().getEspecialidad().getIdEspecialidad(),
                h.getMedico().getEspecialidad().getNombre(),
                h.getMedico().getCentroAsistencial(),
                h.getFecha(),
                h.getHoraInicio(),
                h.getFechaActualizacion(),
                h.getLiberadoPorCancelacion());
    }
}
