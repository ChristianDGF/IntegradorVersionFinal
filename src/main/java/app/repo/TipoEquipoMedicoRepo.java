package app.repo;

import app.entidades.TipoEquipoMedico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface TipoEquipoMedicoRepo extends JpaRepository<TipoEquipoMedico, Integer> {
    List<TipoEquipoMedico> findAllByNombreContainingIgnoreCase(String query);
    boolean existsByNombreIgnoreCase(String nombre);

    TipoEquipoMedico findByNombreContainingIgnoreCase(String tipo);
}
