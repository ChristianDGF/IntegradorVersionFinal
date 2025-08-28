package app.servicios;

import app.entidades.Cita;
import app.entidades.Solicitud;
import app.repo.CitaRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CitaServices {
    @Autowired
    CitaRepo citaRepo;

    public Cita getCurrentCita(Solicitud solicitud) {
        System.out.println("=== DEBUG: CitaServices.getCurrentCita - solicitudId: " + solicitud.getCodigoSolicitud() + " ===");
        try {
            List<Cita> citas = citaRepo.findAllBySolicitudAndEstadoNotAndEstadoNotOrderByFechaAsc(solicitud, "Completada", "Cancelada");
            System.out.println("✓ Citas encontradas (excluidas Completada/Cancelada): " + citas.size());
            
            if (citas.isEmpty()) {
                System.out.println("INFO: No hay citas activas para la solicitud " + solicitud.getCodigoSolicitud());
                return null;
            }
            
            Cita citaActual = citas.getFirst(); // Retorna la primera cita que no esté completada
            System.out.println("✓ SUCCESS: Cita actual encontrada: " + citaActual.getCodigoCita() + " - Estado: " + citaActual.getEstado());
            return citaActual;
        } catch (Exception e) {
            System.out.println("❌ EXCEPTION en getCurrentCita: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
