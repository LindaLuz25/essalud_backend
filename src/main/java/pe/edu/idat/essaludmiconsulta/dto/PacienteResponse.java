package pe.edu.idat.essaludmiconsulta.dto;

import pe.edu.idat.essaludmiconsulta.model.enums.TipoDocumento;

import java.time.LocalDate;

// Extensión "Mi Perfil": datos del asegurado autenticado. Los datos de
// identidad (documento, nombres, apellidos, fechaNacimiento) se muestran
// de solo lectura; únicamente correo y telefono son editables
// (ver ActualizarContactoRequest).
public record PacienteResponse(
        TipoDocumento tipoDocumento,
        String numeroDocumento,
        String nombres,
        String apellidoPaterno,
        String apellidoMaterno,
        LocalDate fechaNacimiento,
        String correo,
        String telefono
) {
}
