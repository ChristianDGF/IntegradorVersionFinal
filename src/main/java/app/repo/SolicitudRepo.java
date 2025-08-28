package app.repo;

import app.entidades.CentroMedico;
import app.entidades.Cliente;
import app.entidades.EquipoMedico;
import app.entidades.Solicitud;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface SolicitudRepo extends JpaRepository<Solicitud, Integer>, JpaSpecificationExecutor<Solicitud> {
    boolean existsByMisEquiposContains(EquipoMedico equipo);

    List<Solicitud> findAllByCliente(Cliente cliente);
    
    List<Solicitud> findByMisEquiposContaining(EquipoMedico equipo);

    boolean existsByMisEquiposContaining(EquipoMedico equipo);

    Page<Solicitud> findByCliente(Cliente cliente, Pageable pageable);

}
