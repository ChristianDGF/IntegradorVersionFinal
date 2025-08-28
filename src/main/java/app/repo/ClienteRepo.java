package app.repo;

import app.entidades.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ClienteRepo extends JpaRepository<Cliente, Integer>, JpaSpecificationExecutor<Cliente> {

}