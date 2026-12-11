package pe.edu.idat.essaludmiconsulta.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.edu.idat.essaludmiconsulta.model.Paciente;

@Repository
public interface PacienteRepository extends JpaRepository<Paciente, String> {
    // El ID es el número de documento (DNI o C.E.)

    // El correo es único: no puede repetirse entre cuentas.
    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndDniNot(String correo, String dni);
}

