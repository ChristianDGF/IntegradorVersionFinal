package app.repo;

import app.entidades.CentroMedico;
import app.entidades.EquipoMedico;
import app.entidades.TipoEquipoMedico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface EquipoMedicoRepo extends JpaRepository<EquipoMedico, Long> , JpaSpecificationExecutor<EquipoMedico> {
    boolean existsByServiceCode(String ServiceCode);
    EquipoMedico findById(long id);
    List<EquipoMedico> findAllByCentroMedico(CentroMedico id);
    List<EquipoMedico> findByCentroMedico(CentroMedico centro);
    long countByCentroMedicoAndTipo(CentroMedico centroMedico, TipoEquipoMedico tipo);
    EquipoMedico findByServiceCode(String serviceCode);

    List<EquipoMedico> findALLByCentroMedico(CentroMedico centro);

    boolean existsByTipo(TipoEquipoMedico tipo);
}
