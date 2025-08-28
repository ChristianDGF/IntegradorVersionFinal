package app.repo;

import app.entidades.Cita;
import app.entidades.Cliente;
import app.entidades.Solicitud;
import app.entidades.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CitaRepo extends JpaRepository<Cita, Integer> {

    Cita findBySolicitud(Solicitud solicitud);

    List<Cita> findAllBySolicitud(Solicitud solicitud);
    List<Cita> findAllBySolicitudAndEstadoNot(Solicitud solicitud, String estado);

    // Método para paginación de citas por solicitud
    Page<Cita> findBySolicitudOrderByFechaAsc(Solicitud solicitud, Pageable pageable);

    // Método para obtener citas futuras de una solicitud específica
    List<Cita> findBySolicitudAndFechaAfterOrderByFechaAsc(Solicitud solicitud, LocalDateTime fecha);

    // Métodos para obtener citas de un cliente específico
    @Query("SELECT c FROM Cita c WHERE c.solicitud.cliente = :cliente")
    List<Cita> findByCliente(@Param("cliente") Cliente cliente);
    
    @Query("SELECT c FROM Cita c WHERE c.solicitud.cliente = :cliente AND c.estado = :estado")
    List<Cita> findByClienteAndEstado(@Param("cliente") Cliente cliente, @Param("estado") String estado);
    
    // Métodos para obtener citas de un técnico específico
    @Query("SELECT c FROM Cita c WHERE c.tecnico = :tecnico")
    List<Cita> findByTecnico(@Param("tecnico") Usuario tecnico);
    
    @Query("SELECT c FROM Cita c WHERE c.tecnico = :tecnico AND c.estado = :estado")
    List<Cita> findByTecnicoAndEstado(@Param("tecnico") Usuario tecnico, @Param("estado") String estado);
    
    // Métodos para el dashboard del técnico
    List<Cita> findByTecnicoAndFechaBetweenAndEstadoInOrderByFechaAsc(
        Usuario tecnico, LocalDateTime fechaInicio, LocalDateTime fechaFin, List<String> estados);

    List<Cita> findByTecnicoAndFechaBetweenAndEstadoNotInOrderByFechaAsc(
            Usuario tecnico,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            List<String> estadosExcluidos
    );
    
    List<Cita> findByTecnicoAndEstadoAndFechaBetween(
        Usuario tecnico, String estado, LocalDateTime fechaInicio, LocalDateTime fechaFin);
    
    List<Cita> findByTecnicoAndEstadoAndFechaAfter(
        Usuario tecnico, String estado, LocalDateTime fecha);

    List<Cita> findAllByTecnicoAndEstadoNotIn(Usuario tecnico, List<String> estadosExcluidos);


    boolean existsByTecnico(Usuario tecnico);

    // Método para verificar conflictos de horario
    List<Cita> findByTecnicoAndFecha(Usuario tecnico, LocalDateTime fecha);

    // Método para verificar conflictos excluyendo una cita específica (para edición)
    List<Cita> findByTecnicoAndFechaAndCodigoCitaNot(Usuario tecnico, LocalDateTime fecha, Integer codigoCita);

    Optional<Cita> findTopBySolicitudOrderByFechaDesc(Solicitud solicitud);

    List<Cita> findAllBySolicitudAndEstadoNotAndEstadoNotOrderByFechaAsc(Solicitud solicitud, String completada, String cancelada);

    Cita findTopBySolicitudAndFechaGreaterThanEqualOrderByFechaAsc(Solicitud solicitud, LocalDateTime ahora);

    // Todas las pendientes del técnico (ACEPTADA, EN_PROGRESO), ordenadas por fecha asc
    List<Cita> findByTecnicoAndEstadoInOrderByFechaAsc(Usuario tecnico, Collection<String> estados);

    // Próxima futura (>= now) entre pendientes
    Optional<Cita> findFirstByTecnicoAndEstadoInAndFechaGreaterThanEqualOrderByFechaAsc(
            Usuario tecnico, Collection<String> estados, LocalDateTime now
    );

    // Si no hay futuras, la más vieja pendiente
    Optional<Cita> findFirstByTecnicoAndEstadoInOrderByFechaAsc(
            Usuario tecnico, Collection<String> estados
    );

    List<Cita> findAllBySolicitudAndTecnico(Solicitud solicitud, Usuario tecnico);
}