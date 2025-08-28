package app.repo;

import app.entidades.Cliente;
import app.entidades.ClienteVerificacionSolicitud;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VerificacionRepo extends JpaRepository<ClienteVerificacionSolicitud, Integer>, JpaSpecificationExecutor<ClienteVerificacionSolicitud> {
    boolean existsByCliente(Cliente cliente);
}
