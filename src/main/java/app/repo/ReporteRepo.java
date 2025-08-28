package app.repo;

import app.entidades.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReporteRepo extends JpaRepository<Reporte, Integer> {
    List<Reporte> findAllBySolicitud(Solicitud solicitud);

    // @Deprecated - Usar findAllByCita() o findByCitaOrderByFechaDesc() en su lugar
    // Reporte findByCita(Cita cita); // ELIMINADO: Ahora puede haber múltiples reportes por cita
    
    List<Reporte> findAllByCita(Cita cita);
    
    List<Reporte> findByCitaOrderByFechaDesc(Cita cita);

    List<Reporte> findByEquipoMedicoOrderByFechaDesc(EquipoMedico equipoMedico);

    boolean existsByEquipoMedico(EquipoMedico equipo);
    
    boolean existsByCitaAndEquipoMedico(Cita cita, EquipoMedico equipoMedico);
    
    Reporte findByCitaAndEquipoMedico(Cita cita, EquipoMedico equipoMedico);

    List<Reporte> findAllBySolicitudAndCita_Tecnico(Solicitud solicitud, Usuario tecnico);
}
