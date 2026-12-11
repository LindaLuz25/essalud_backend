package pe.edu.idat.essaludmiconsulta.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.idat.essaludmiconsulta.dto.ActualizarContactoRequest;
import pe.edu.idat.essaludmiconsulta.dto.PacienteResponse;
import pe.edu.idat.essaludmiconsulta.exception.CupoNoDisponibleException;
import pe.edu.idat.essaludmiconsulta.model.Paciente;
import pe.edu.idat.essaludmiconsulta.repository.PacienteRepository;
import pe.edu.idat.essaludmiconsulta.service.NotificacionService;
import pe.edu.idat.essaludmiconsulta.service.PacienteService;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PacienteServiceImpl implements PacienteService {

    private final PacienteRepository pacienteRepository;
    private final NotificacionService notificacionService;

    @Override
    @Transactional(readOnly = true)
    public PacienteResponse obtenerPerfil(String dni) {
        return toResponse(obtenerPacienteOLanzar(dni));
    }

    @Override
    @Transactional
    public PacienteResponse actualizarContacto(String dni, ActualizarContactoRequest request) {
        Paciente paciente = obtenerPacienteOLanzar(dni);

        String correoAnterior = paciente.getCorreo();
        String correoNuevo = request.correo().trim().toLowerCase();
        String telefonoNuevo = request.telefono() == null || request.telefono().isBlank()
                ? null : request.telefono().trim();

        boolean cambioCorreo = !correoNuevo.equalsIgnoreCase(Objects.toString(correoAnterior, ""));
        boolean cambioTelefono = !Objects.equals(telefonoNuevo, vacioANull(paciente.getTelefono()));

        // Si no cambió nada, no se guarda ni se envía ningún correo.
        if (!cambioCorreo && !cambioTelefono) {
            return toResponse(paciente);
        }

        // El correo es único: no puede pertenecer a otra cuenta.
        if (cambioCorreo && pacienteRepository.existsByCorreoIgnoreCaseAndDniNot(correoNuevo, dni)) {
            throw new CupoNoDisponibleException("Ese correo electrónico ya está registrado en otra cuenta.");
        }

        // 1) Si cambia el correo, primero se avisa a la cuenta ANTERIOR que
        //    dejará de usarse (si tenía una registrada).
        if (cambioCorreo && correoAnterior != null && !correoAnterior.isBlank()) {
            notificacionService.notificarCorreoReemplazado(paciente, correoAnterior, correoNuevo);
        }

        // 2) Se realiza el cambio.
        paciente.setCorreo(correoNuevo);
        paciente.setTelefono(telefonoNuevo);
        Paciente guardado = pacienteRepository.save(paciente);

        // 3) Confirmación al correo vigente (el nuevo, si cambió).
        notificacionService.notificarDatosContactoActualizados(guardado, cambioCorreo, cambioTelefono);

        return toResponse(guardado);
    }

    private static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private Paciente obtenerPacienteOLanzar(String dni) {
        return pacienteRepository.findById(dni)
                .orElseThrow(() -> new CupoNoDisponibleException("Paciente no encontrado."));
    }

    private PacienteResponse toResponse(Paciente p) {
        return new PacienteResponse(
                p.getTipoDocumento(),
                p.getDni(),
                p.getNombres(),
                p.getApellidoPaterno(),
                p.getApellidoMaterno(),
                p.getFechaNacimiento(),
                p.getCorreo(),
                p.getTelefono());
    }
}
