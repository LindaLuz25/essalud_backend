package pe.edu.idat.essaludmiconsulta.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import pe.edu.idat.essaludmiconsulta.model.enums.TipoDocumento;

import java.time.LocalDate;

// Registro del asegurado: tipo de documento (DNI o C.E.) + número de
// documento (que también es su usuario de login). El tipo de seguro ya no
// se solicita.
public record RegistroPacienteRequest(
        @NotNull(message = "El tipo de documento es obligatorio")
        TipoDocumento tipoDocumento,

        @NotBlank(message = "El número de documento es obligatorio")
        String numeroDocumento,

        // Solo aplica a DNI (el carácter que va después de los 8 dígitos).
        @Pattern(regexp = "^[0-9A-Za-z]?$", message = "El carácter verificador debe ser un solo dígito o letra")
        String digitoVerificador,

        @NotBlank
        String nombres,

        @NotBlank
        String apellidoPaterno,

        @NotBlank
        String apellidoMaterno,

        @NotNull
        LocalDate fechaNacimiento,

        // Obligatorio: a este correo llegan las notificaciones de las citas.
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Ingresa un correo válido")
        String correo,

        String telefono,

        @NotBlank
        @Pattern(regexp = "^.{6,}$", message = "La contraseña debe tener al menos 6 caracteres")
        String password
) {

    @AssertTrue(message = "El DNI debe tener 8 dígitos y su carácter verificador")
    public boolean isDniValido() {
        if (tipoDocumento != TipoDocumento.DNI) return true;
        return numeroDocumento != null && numeroDocumento.matches("^[0-9]{8}$")
                && digitoVerificador != null && !digitoVerificador.isBlank();
    }

    @AssertTrue(message = "El Carné de Extranjería debe tener entre 9 y 12 dígitos")
    public boolean isCarneExtranjeriaValido() {
        if (tipoDocumento != TipoDocumento.CE) return true;
        return numeroDocumento != null && numeroDocumento.matches("^[0-9]{9,12}$");
    }
}
