package app.repo;

import app.entidades.CentroMedico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CentroMedicoRepo extends JpaRepository<CentroMedico, Integer>, JpaSpecificationExecutor<CentroMedico> {

    boolean existsByRnc(String rnc);
    boolean existsByTelefono(String telefono);
    boolean existsByRncIgnoreCaseAndCodigoCentroMedicoNot(String rnc, Integer codigoCentroMedico);
    boolean existsByTelefonoAndCodigoCentroMedicoNot(String telefono, Integer codigoCentroMedico);
}

