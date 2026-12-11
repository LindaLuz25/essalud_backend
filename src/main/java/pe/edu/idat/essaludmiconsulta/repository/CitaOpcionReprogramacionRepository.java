package pe.edu.idat.essaludmiconsulta.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.edu.idat.essaludmiconsulta.model.CitaOpcionReprogramacion;

@Repository
public interface CitaOpcionReprogramacionRepository extends JpaRepository<CitaOpcionReprogramacion, Long> {

    // true si el cupo está (o estuvo) ofrecido como opción de reprogramación
    boolean existsByHorario_IdHorario(Long idHorario);
}
