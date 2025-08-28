package app.controller;

import app.entidades.Cita;
import app.entidades.Reporte;
import app.entidades.Solicitud;
import app.entidades.Usuario;
import app.repo.CitaRepo;
import app.repo.ReporteRepo;
import app.repo.SolicitudRepo;
import app.repo.UsuarioRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Date;
import java.util.List;
 
@Controller
@RequestMapping("/citas")
public class CitaController {

    @Autowired
    private CitaRepo citaRepo;

    @Autowired
    private SolicitudRepo solicitudRepo;

    @Autowired
    private UsuarioRepo usuarioRepo;
    
    @Autowired
    private ReporteRepo reporteRepo;



    @GetMapping
    public String ViewCalendario(Model model) {
        model.addAttribute("citas", citaRepo.findAll());
        model.addAttribute("newCita", new Cita());
        model.addAttribute("tecnicos", usuarioRepo.findByRol("Tecnico"));
        model.addAttribute("fechaHoy", new Date());
        model.addAttribute("solicitudes", solicitudRepo.findAll());
        return "dashboard/cita/calendario";
    }

    @PostMapping("/guardar")
    public String guardarCita(@ModelAttribute Cita cita) {
        // Aquí debes implementar la lógica para guardar la cita en tu base de datos
        // Por ejemplo: citaRepo.save(cita);
        // También necesitarás buscar y establecer los objetos Usuario y Solicitud completos
        // basados en los IDs que se pasen desde el formulario, si usas inputs de texto.
        // Si usas <select> con opciones dinámicas, esto podría ser más sencillo.
        Solicitud sol = solicitudRepo.findById(cita.getSolicitud().getCodigoSolicitud())
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
        sol.setEstado("En Proceso");
        if (cita.getEstado() == null || cita.getEstado().isEmpty()) {
            cita.setEstado("Pendiente");
        }
        citaRepo.save(cita);
        solicitudRepo.save(sol);
        return "redirect:/citas";
    }

    @PostMapping("/actualizar")
    public String actualizarCita(@ModelAttribute Cita cita, RedirectAttributes redirectAttributes) {
        try {
            Cita citaExistente = citaRepo.findById(cita.getCodigoCita())
                    .orElseThrow(() -> new RuntimeException("Cita no encontrada"));
            
            // Verificar conflicto de horarios con el técnico (excluyendo la cita actual)
            if (cita.getTecnico() != null && cita.getFecha() != null) {
                List<Cita> citasConflicto = citaRepo.findByTecnicoAndFechaAndCodigoCitaNot(
                    cita.getTecnico(), cita.getFecha(), cita.getCodigoCita());
                
                if (!citasConflicto.isEmpty()) {
                    String nombreTecnico = cita.getTecnico().getNombre();
                    String fechaFormateada = cita.getFecha().toLocalDate().toString() + " a las " + 
                                           cita.getFecha().toLocalTime().toString();
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "El técnico " + nombreTecnico + " ya tiene una cita programada para el " + fechaFormateada);
                    
                    // Redirigir de vuelta a la solicitud si viene de sVisualizar
                    if (citaExistente.getSolicitud() != null) {
                        return "redirect:/solicitud/visualizar/" + citaExistente.getSolicitud().getCodigoSolicitud();
                    }
                    return "redirect:/citas";
                }
            }
            
            // Actualizar campos
            citaExistente.setFecha(cita.getFecha());
            citaExistente.setTecnico(cita.getTecnico());
            citaExistente.setEstado(cita.getEstado());
            
            citaRepo.save(citaExistente);
            
            redirectAttributes.addFlashAttribute("successMessage", "Cita actualizada exitosamente");
            
            // Redirigir de vuelta a la solicitud si viene de sVisualizar
            if (citaExistente.getSolicitud() != null) {
                return "redirect:/solicitud/visualizar/" + citaExistente.getSolicitud().getCodigoSolicitud();
            }
            
        } catch (Exception e) {
            // Manejar error con mensaje flash en lugar de query parameter
            redirectAttributes.addFlashAttribute("errorMessage", "Error al actualizar la cita: " + e.getMessage());
            
            // Intentar redirigir a la solicitud si es posible
            try {
                Cita citaExistente = citaRepo.findById(cita.getCodigoCita()).orElse(null);
                if (citaExistente != null && citaExistente.getSolicitud() != null) {
                    return "redirect:/solicitud/visualizar/" + citaExistente.getSolicitud().getCodigoSolicitud();
                }
            } catch (Exception ex) {
                // Si falla, ir al calendario
            }
        }
        
        return "redirect:/citas";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminarCita(@PathVariable Integer id, 
                               @RequestParam(value = "redirectTo", required = false) String redirectTo,
                               RedirectAttributes redirectAttributes) {
        try {

            Cita cita = citaRepo.findById(id)
                    .orElseThrow(() -> new RuntimeException("Cita no encontrada"));
            
            if(cita.getEstado().equalsIgnoreCase("Completada")) {
                redirectAttributes.addFlashAttribute("errorMessage",
                    "No se puede eliminar una cita que ya ha sido completada.");
            }else{
                List<Reporte> reportesAsociados = reporteRepo.findAllByCita(cita);

                if (!reportesAsociados.isEmpty()) {
                    // Si hay reportes asociados, eliminarlos todos primero
                    System.out.println("Eliminando " + reportesAsociados.size() + " reportes asociados a la cita");
                    for (Reporte reporte : reportesAsociados) {
                        System.out.println("Eliminando reporte ID: " + reporte.getCodigoReporte());
                    }
                    reporteRepo.deleteAll(reportesAsociados);
                }

                citaRepo.delete(cita);

                redirectAttributes.addFlashAttribute("successMessage",
                        "Cita eliminada correctamente" + (!reportesAsociados.isEmpty() ? " (incluyendo " + reportesAsociados.size() + " reporte(s) asociado(s))" : ""));

            }

            
        } catch (Exception e) {
            System.err.println("Error al eliminar cita: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Error al eliminar la cita: " + e.getMessage());
        }
        
        // Redirigir de vuelta a donde se originó la llamada
        if (redirectTo != null && !redirectTo.isEmpty()) {
            return "redirect:" + redirectTo;
        }
        
        return "redirect:/citas";
    }



    @GetMapping("/{id}")
    @ResponseBody
    public ResponseEntity<Cita> obtenerCita(@PathVariable Integer id) {
        try {
            Cita cita = citaRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada"));
            return ResponseEntity.ok(cita);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

}