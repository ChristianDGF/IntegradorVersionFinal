package app.controller;

import app.entidades.Reporte;
import app.entidades.Cita;
import app.entidades.Solicitud;
import app.entidades.EquipoMedico;
import app.repo.ReporteRepo;

import app.repo.CitaRepo;
import app.repo.SolicitudRepo;
import app.repo.EquipoMedicoRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
@RequestMapping("/reportes")
public class ReporteController {

    @Autowired
    private ReporteRepo reporteRepo;



    @Autowired
    private CitaRepo citaRepo;

    @Autowired
    private SolicitudRepo solicitudRepo;

    @Autowired
    private EquipoMedicoRepo equipoMedicoRepo;

    @GetMapping
    public String reportes(Model model) {
        model.addAttribute("reportes", reporteRepo.findAll());
        model.addAttribute("citas", citaRepo.findAll());
        model.addAttribute("solicitudes", solicitudRepo.findAll());
        model.addAttribute("equiposMedicos", equipoMedicoRepo.findAll());
        return "dashboard/reportes/listar";
    }

    @PostMapping("/crear")
    public String crearReporte(
            @RequestParam("descripcion") String descripcion,
            @RequestParam(value = "cita.codigoCita", required = false) Integer citaId,
            @RequestParam(value = "solicitud.codigoSolicitud", required = false) Integer solicitudId,
            @RequestParam(value = "equipoMedico.id", required = false) Long equipoMedicoId,
            @RequestParam(value = "encontre", required = false) String encontre,
            @RequestParam(value = "deje", required = false) String deje,
            @RequestParam(value = "misNotas", required = false) String misNotas,
            RedirectAttributes redirectAttributes) {
        
        try {
            Reporte reporte = new Reporte();
            reporte.setDescripcion(descripcion);
            reporte.setFecha(LocalDateTime.now());
            reporte.setEncontre(encontre);
            reporte.setDeje(deje);
            reporte.setMisNotas(misNotas);

            // Asignar cita si se seleccionó
            if (citaId != null) {
                Cita cita = citaRepo.findById(citaId).orElse(null);
                cita.setEstado("Completada");
                reporte.setCita(cita);
            }

            // Asignar solicitud si se seleccionó
            if (solicitudId != null) {
                Solicitud solicitud = solicitudRepo.findById(solicitudId).orElse(null);
                reporte.setSolicitud(solicitud);
            }

            // Asignar equipo médico si se seleccionó
            if (equipoMedicoId != null) {
                EquipoMedico equipoMedico = equipoMedicoRepo.findById(equipoMedicoId).orElse(null);
                reporte.setEquipoMedico(equipoMedico);
            }

            reporteRepo.save(reporte);
            redirectAttributes.addFlashAttribute("mensaje", "Reporte creado exitosamente");
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al crear el reporte: " + e.getMessage());
        }

        return "redirect:/reportes";
    }

    @GetMapping("/{id}")
    @ResponseBody
    public ResponseEntity<Reporte> obtenerReporte(@PathVariable Integer id) {
        try {
            Reporte reporte = reporteRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Reporte no encontrado"));
            return ResponseEntity.ok(reporte);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{id}/detalle")
    public String verDetalleReporte(@PathVariable Integer id, Model model) {
        try {
            Reporte reporte = reporteRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Reporte no encontrado"));
            
            model.addAttribute("reporte", reporte);
            return "dashboard/reportes/detalle";
        } catch (Exception e) {
            model.addAttribute("error", "Reporte no encontrado");
            return "redirect:/reportes";
        }
    }

    @PostMapping("/actualizar")
    public String actualizarReporte(@RequestParam("codigoReporte") Integer codigoReporte,
                                   @RequestParam("descripcion") String descripcion,
                                   @RequestParam("encontre") String encontre,
                                   @RequestParam("deje") String deje,
                                   @RequestParam("misNotas") String misNotas,
                                   @RequestParam(value = "redirectTo", required = false) String redirectTo,
                                   RedirectAttributes redirectAttributes) {
        try {
            // Verificar que el reporte existe
            Reporte reporteExistente = reporteRepo.findById(codigoReporte)
                    .orElseThrow(() -> new RuntimeException("Reporte no encontrado"));
            
            // Actualizar los campos editables
            reporteExistente.setDescripcion(descripcion);
            reporteExistente.setEncontre(encontre);
            reporteExistente.setDeje(deje);
            reporteExistente.setMisNotas(misNotas);
            // Mantener la fecha original, no la actualizamos
            
            // Guardar el reporte actualizado
            reporteRepo.save(reporteExistente);
            
            redirectAttributes.addFlashAttribute("successMessage", "Reporte actualizado exitosamente");
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error al actualizar el reporte: " + e.getMessage());
        }
        
        // Redirigir de vuelta a donde se originó la llamada
        if (redirectTo != null && !redirectTo.isEmpty()) {
            return "redirect:" + redirectTo;
        }
        
        return "redirect:/reportes";
    }
} 