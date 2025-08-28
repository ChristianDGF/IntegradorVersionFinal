package app.servicios;

import app.entidades.Cita;
import app.entidades.Reporte;
import app.entidades.Solicitud;
import app.repo.ReporteRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CitaEstadoService {

    @Autowired
    private ReporteRepo reporteRepo;

    @Autowired
    private ReporteRepo citaRepo;

    /**
     * Estados posibles de una cita en relación a los reportes
     */
    public enum EstadoReporte {
        SIN_REPORTES,           // No tiene ningún reporte
        REPORTES_PARCIALES,     // Tiene algunos reportes pero no todos
        REPORTES_COMPLETOS      // Tiene reportes para todos los equipos
    }

    /**
     * Calcula el estado de una cita basado en sus reportes vs equipos de la solicitud
     */
    public EstadoReporte calcularEstadoReporte(Cita cita, Solicitud solicitud) {
        if (cita == null || solicitud == null || solicitud.getMisEquipos() == null) {
            return EstadoReporte.SIN_REPORTES;
        }

        List<Reporte> reportesCita = reporteRepo.findAllByCita(cita);
        int totalEquipos = solicitud.getMisEquipos().size();
        int reportesCreados = reportesCita.size();

        System.out.println("=== CALCULANDO ESTADO CITA " + cita.getCodigoCita() + " ===");
        System.out.println("Total equipos en solicitud: " + totalEquipos);
        System.out.println("Reportes creados para esta cita: " + reportesCreados);

        if (reportesCreados == 0) {
            System.out.println("RESULTADO: SIN_REPORTES");
            return EstadoReporte.SIN_REPORTES;
        } else if (reportesCreados < totalEquipos) {
            System.out.println("RESULTADO: REPORTES_PARCIALES");
            return EstadoReporte.REPORTES_PARCIALES;
        } else {
            System.out.println("RESULTADO: REPORTES_COMPLETOS");
            return EstadoReporte.REPORTES_COMPLETOS;
        }
    }

    /**
     * Crear un mapa con información completa de reportes por cita
     */
    public Map<Integer, Map<String, Object>> crearMapaReportesPorCita(List<Cita> citas, Solicitud solicitud) {
        Map<Integer, Map<String, Object>> mapaCompleto = new HashMap<>();

        for (Cita cita : citas) {
            Map<String, Object> infoCita = new HashMap<>();

            List<Reporte> reportes = reporteRepo.findAllByCita(cita);
            EstadoReporte estadoReporte = calcularEstadoReporte(cita, solicitud);

            infoCita.put("reportes", reportes);
            infoCita.put("estadoReporte", estadoReporte);
            infoCita.put("totalReportes", reportes.size());
            infoCita.put("totalEquipos", solicitud.getMisEquipos() != null ? solicitud.getMisEquipos().size() : 0);
            infoCita.put("tieneReportes", !reportes.isEmpty());
            infoCita.put("esCompleta", estadoReporte == EstadoReporte.REPORTES_COMPLETOS);
            infoCita.put("esParcial", estadoReporte == EstadoReporte.REPORTES_PARCIALES);

            mapaCompleto.put(cita.getCodigoCita(), infoCita);
        }


        return mapaCompleto;
    }

    /**
     * Determina si una cita puede ser editada (no está completamente terminada)
     */
    public boolean puedeEditarse(Cita cita, Solicitud solicitud) {
        EstadoReporte estado = calcularEstadoReporte(cita, solicitud);
        return estado != EstadoReporte.REPORTES_COMPLETOS;
    }

    /**
     * Obtiene el texto del estado para mostrar en la UI
     */
    public String getTextoEstado(EstadoReporte estado) {
        switch (estado) {
            case SIN_REPORTES:
                return "Sin reportes";
            case REPORTES_PARCIALES:
                return "En progreso";
            case REPORTES_COMPLETOS:
                return "Completada";
            default:
                return "Desconocido";
        }
    }

    /**
     * Obtiene las clases CSS para el estado
     */
    public String getClasesEstado(EstadoReporte estado) {
        switch (estado) {
            case SIN_REPORTES:
                return "bg-red-100 text-red-800";
            case REPORTES_PARCIALES:
                return "bg-yellow-100 text-yellow-800";
            case REPORTES_COMPLETOS:
                return "bg-green-100 text-green-800";
            default:
                return "bg-gray-100 text-gray-800";
        }
    }
}
