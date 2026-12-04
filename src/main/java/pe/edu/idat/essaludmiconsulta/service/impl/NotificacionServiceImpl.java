package pe.edu.idat.essaludmiconsulta.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import pe.edu.idat.essaludmiconsulta.model.Cita;
import pe.edu.idat.essaludmiconsulta.model.HorarioMedico;
import pe.edu.idat.essaludmiconsulta.model.ListaEspera;
import pe.edu.idat.essaludmiconsulta.model.Medico;
import pe.edu.idat.essaludmiconsulta.model.Paciente;
import pe.edu.idat.essaludmiconsulta.model.enums.EstadoCita;
import pe.edu.idat.essaludmiconsulta.service.NotificacionService;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

// RF-05 / RN-08: notificaciones por correo electrónico al asegurado.
//
// Diseño: el envío NUNCA lanza una excepción hacia el llamador. Si el
// paciente no tiene correo registrado, o el servidor SMTP falla, se
// registra en el log (consola del backend) y el flujo de negocio continúa:
// una notificación fallida no debe revertir una operación ya guardada.
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacionServiceImpl implements NotificacionService {

    private static final Locale ES_PE = Locale.forLanguageTag("es-PE");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", ES_PE);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("hh:mm a", ES_PE);

    private final JavaMailSender mailSender;

    @Override
    public void notificarCupoLiberado(ListaEspera registroEnEspera, HorarioMedico horarioLiberado) {
        String correo = registroEnEspera.getPaciente().getCorreo();
        if (sinCorreo(correo, "cupo liberado", registroEnEspera.getPaciente().getDni())) return;

        String asunto = "EsSalud Mi Consulta: se liberó un cupo para "
                + registroEnEspera.getEspecialidad().getNombre();
        String cuerpo = "Hola " + registroEnEspera.getPaciente().getNombres() + ",\n\n"
                + "Se liberó un cupo para " + registroEnEspera.getEspecialidad().getNombre()
                + " que podría interesarte:\n"
                + detalleHorario(horarioLiberado) + "\n"
                + "Este cupo NO está reservado para ti: ingresa a la plataforma y agéndalo "
                + "cuanto antes, porque otro asegurado podría tomarlo primero.";

        enviar(correo, asunto, cuerpo);
    }

    @Override
    public void notificarCitaRegistrada(Cita cita) {
        String correo = cita.getPaciente().getCorreo();
        if (sinCorreo(correo, "registro de cita " + cita.getIdCita(), cita.getPaciente().getDni())) return;

        String asunto = "EsSalud Mi Consulta: tu cita médica fue agendada";
        String cuerpo = "Hola " + cita.getPaciente().getNombres() + ",\n\n"
                + "Tu cita médica fue agendada correctamente:\n\n"
                + detalleHorario(cita.getHorario()) + "\n"
                + "Puedes revisarla en EsSalud Mi Consulta, en la sección \"Mis Citas\". "
                + "Si ya no puedes asistir, ingresa ahí para cancelarla.";

        enviar(correo, asunto, cuerpo);
    }

    @Override
    public void notificarCambioDeCita(Cita cita) {
        String correo = cita.getPaciente().getCorreo();
        if (sinCorreo(correo, "cambio de cita " + cita.getIdCita(), cita.getPaciente().getDni())) return;

        boolean cancelada = cita.getEstado() == EstadoCita.CANCELADA;
        String asunto = cancelada
                ? "EsSalud Mi Consulta: tu cita médica fue cancelada"
                : "EsSalud Mi Consulta: tu cita médica fue reprogramada";
        String cuerpo = "Hola " + cita.getPaciente().getNombres() + ",\n\n"
                + (cancelada
                    ? "Tu cita médica fue cancelada:\n\n"
                    : "Tu cita médica fue reprogramada. Estos son los nuevos datos:\n\n")
                + detalleHorario(cita.getHorario())
                + (cancelada && cita.getMotivoCancelacion() != null
                    ? "Motivo: " + cita.getMotivoCancelacion() + "\n" : "")
                + "\nSi tienes dudas, ingresa a EsSalud Mi Consulta, en la sección \"Mis Citas\".";

        enviar(correo, asunto, cuerpo);
    }

    @Override
    public void notificarPropuestaReprogramacion(Cita cita) {
        String correo = cita.getPaciente().getCorreo();
        if (sinCorreo(correo, "propuesta de reprogramación " + cita.getIdCita(), cita.getPaciente().getDni())) return;

        StringBuilder opciones = new StringBuilder();
        int i = 1;
        for (var opcion : cita.getOpcionesReprogramacion()) {
            HorarioMedico h = opcion.getHorario();
            opciones.append("  ").append(i++).append(") ")
                    .append(fecha(h)).append(", ").append(hora(h))
                    .append(" — ").append(nombreMedico(h.getMedico())).append("\n");
        }

        String asunto = "EsSalud Mi Consulta: propuesta de reprogramación de tu cita médica";
        String cuerpo = "Hola " + cita.getPaciente().getNombres() + ",\n\n"
                + "Tu cita médica de " + cita.getHorario().getMedico().getEspecialidad().getNombre()
                + " del " + fecha(cita.getHorario()) + ", " + hora(cita.getHorario())
                + " tiene que reprogramarse.\n"
                + "Motivo: " + (cita.getMotivoReprogramacion() != null ? cita.getMotivoReprogramacion() : "No especificado") + "\n\n"
                + "Opciones disponibles para tu nueva cita:\n" + opciones
                + "\nIngresa a EsSalud Mi Consulta y ve a la sección \"Mis Citas\" (pestaña Pendientes): "
                + "verás esta cita como \"Reprogramación pendiente\" con estas opciones. "
                + "Elige la que más te convenga y presiona \"Aceptar esta opción\", "
                + "o \"Rechazar todas\" si ninguna te sirve.";

        enviar(correo, asunto, cuerpo);
    }

    @Override
    public void notificarCorreoReemplazado(Paciente paciente, String correoAnterior, String correoNuevo) {
        String asunto = "EsSalud Mi Consulta: este correo dejará de usarse en tu cuenta";
        String cuerpo = "Hola " + paciente.getNombres() + ",\n\n"
                + "Te informamos que se solicitó cambiar el correo electrónico de tu cuenta de "
                + "EsSalud Mi Consulta.\n\n"
                + "A partir de ahora, este correo (" + correoAnterior + ") dejará de usarse y ya no "
                + "recibirás aquí las notificaciones de tus citas. Las recibirás en: "
                + ocultarCorreo(correoNuevo) + "\n\n"
                + "Si tú no realizaste este cambio, ingresa a la plataforma y actualiza tus datos "
                + "en \"Mi Perfil\".";

        enviar(correoAnterior, asunto, cuerpo);
    }

    @Override
    public void notificarDatosContactoActualizados(Paciente paciente, boolean cambioCorreo, boolean cambioTelefono) {
        String correo = paciente.getCorreo();
        if (sinCorreo(correo, "actualización de datos de contacto", paciente.getDni())) return;

        StringBuilder cambios = new StringBuilder();
        if (cambioCorreo) {
            cambios.append("  - Correo electrónico: ").append(correo).append("\n");
        }
        if (cambioTelefono) {
            cambios.append("  - Celular: ")
                    .append(paciente.getTelefono() != null ? paciente.getTelefono() : "(sin celular registrado)")
                    .append("\n");
        }

        String asunto = "EsSalud Mi Consulta: tus datos de contacto se actualizaron con éxito";
        String cuerpo = "Hola " + paciente.getNombres() + ",\n\n"
                + "La modificación de tus datos de contacto se realizó con éxito:\n\n"
                + cambios + "\n"
                + (cambioCorreo
                    ? "Desde ahora recibirás en este correo las notificaciones de tus citas.\n\n" : "")
                + "Si tú no realizaste este cambio, ingresa a EsSalud Mi Consulta y revisa tus datos "
                + "en \"Mi Perfil\".";

        enviar(correo, asunto, cuerpo);
    }

    // -----------------------------------------------------------------

    // "lindaperez@gmail.com" -> "li********@gmail.com": el correo anterior
    // no necesita ver completa la dirección nueva.
    private static String ocultarCorreo(String correo) {
        int arroba = correo.indexOf('@');
        if (arroba <= 2) return correo;
        return correo.substring(0, 2) + "*".repeat(arroba - 2) + correo.substring(arroba);
    }

    private String detalleHorario(HorarioMedico h) {
        return "Especialidad: " + h.getMedico().getEspecialidad().getNombre() + "\n"
                + "Médico: " + nombreMedico(h.getMedico()) + "\n"
                + "Fecha: " + fecha(h) + "\n"
                + "Hora de inicio: " + hora(h) + "\n"
                + "Centro: " + h.getMedico().getCentroAsistencial() + "\n";
    }

    private static String fecha(HorarioMedico h) {
        String f = h.getFecha().format(FECHA);
        return Character.toUpperCase(f.charAt(0)) + f.substring(1);
    }

    private static String hora(HorarioMedico h) {
        return h.getHoraInicio().format(HORA);
    }

    private static String nombreMedico(Medico m) {
        return m.getNombres() + " " + m.getApellidoPaterno();
    }

    private boolean sinCorreo(String correo, String motivo, String documento) {
        if (correo == null || correo.isBlank()) {
            log.warn("[CORREO] No se envió la notificación de {}: el paciente {} no tiene correo registrado.",
                    motivo, documento);
            return true;
        }
        return false;
    }

    private void enviar(String destinatario, String asunto, String cuerpo) {
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setTo(destinatario);
            mensaje.setSubject(asunto);
            mensaje.setText(cuerpo);
            mailSender.send(mensaje);
            log.info("[CORREO] Enviado a {}: {}", destinatario, asunto);
        } catch (MailException ex) {
            // No se relanza: un problema con el servidor SMTP no debe
            // afectar el resultado de la operación de negocio ya guardada.
            log.error("[CORREO] No se pudo enviar a {}: {}", destinatario, ex.getMessage(), ex);
        }
    }
}
