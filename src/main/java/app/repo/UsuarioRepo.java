package app.repo;

import app.entidades.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepo extends JpaRepository<Usuario, Integer>, JpaSpecificationExecutor<Usuario> {
    List<Usuario> findByRol(String rol);
    List<Usuario> findByRolNot(String rol);
    Page<Usuario> findByRolNot(String rol, Pageable pageable);
    Optional<Usuario> findByEmail(String email);
    Optional<Usuario> findByTokenVerificacion(String tokenVerificacion);
    Optional<Usuario> findByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByTelefono(String telefono);
    boolean existsByCedula(String cedula);
    boolean existsByEmailAndCodigoUsuarioNot(String email, int id);
    boolean existsByCedulaAndCodigoUsuarioNot(String cedula, int id);
    boolean existsByTelefonoAndCodigoUsuarioNot(String telefono, int id);
}
