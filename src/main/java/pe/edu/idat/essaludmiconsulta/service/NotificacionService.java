package pe.edu.idat.essaludmiconsulta.service;

import pe.edu.idat.essaludmiconsulta.model.Cita;
import pe.edu.idat.essaludmiconsulta.model.HorarioMedico;
import pe.edu.idat.essaludmiconsulta.model.ListaEspera;
import pe.edu.idat.essaludmiconsulta.model.Paciente;

public interface NotificacionService {

    /**
     * RN-08: avisa a un asegurado en lista de espera que se liberó un cupo
     * para su especialidad. NO le reserva nada automáticamente: el
     * asegurado debe entrar a la plataforma y agendarlo él mismo.
     */
    void notificarCupoLiberado(ListaEspera registroEnEspera, HorarioMedico horarioLiberado);

    /**
     * RF-05 / HU-05: confirma por correo el registro de la cita recién
     * agendada (detalle del agendamiento).
     */
    void notificarCitaRegistrada(Cita cita);

    /**
     * Avisa un cambio posterior en la cita: cancelación, reprogramación
     * aceptada o propuesta rechazada.
     */
    void notificarCambioDeCita(Cita cita);

    /**
     * HU-11: avisa al paciente que el área administrativa (EFI) propuso
     * reprogramar su cita, con el motivo y las opciones de horario. No se
     * le reprograma nada automáticamente.
     */
    void notificarPropuestaReprogramacion(Cita cita);

    /**
     * Mi Perfil: avisa al correo ANTERIOR que será reemplazado y que ya no
     * recibirá notificaciones. Se envía antes de guardar el cambio.
     */
    void notificarCorreoReemplazado(Paciente paciente, String correoAnterior, String correoNuevo);

    /**
     * Mi Perfil: confirma al correo vigente que la actualización de sus
     * datos de contacto (correo y/o celular) se realizó con éxito.
     */
    void notificarDatosContactoActualizados(Paciente paciente, boolean cambioCorreo, boolean cambioTelefono);
}
