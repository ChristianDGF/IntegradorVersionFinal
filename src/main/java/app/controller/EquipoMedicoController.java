package app.controller;

import app.entidades.CentroMedico;
import app.entidades.EquipoMedico;
import app.entidades.TipoEquipoMedico;
import app.entidades.Usuario;
import app.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.Year;
import java.util.List;
import java.util.Optional;

@Controller
public class EquipoMedicoController {

    @Autowired
    private EquipoMedicoRepo equipoRepo;

    @Autowired
    private CentroMedicoRepo centroRepo;

    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private ReporteRepo reporteRepo;

    @Autowired
    private SolicitudRepo solicitudRepo;
    
    @Autowired
    private TipoEquipoMedicoRepo tipoEquipoMedicoRepo;

    @GetMapping("/centros/{centroId}/equipos")
    public String listarEquiposDeCentro(@PathVariable int centroId, 
                                       Model model,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "10") int size,
                                       @RequestParam(defaultValue = "id") String sort,
                                       @RequestParam(defaultValue = "desc") String dir,
                                       @RequestParam(value = "ajax", required = false) Boolean ajax,
                                       @RequestParam(value = "search", required = false) String search,
                                       @RequestParam(value = "tipo", required = false) String tipo) {
        Optional<CentroMedico> centroOpt = centroRepo.findById(centroId);
        if (centroOpt.isEmpty()) {
            return "redirect:/centros?error=CentroNoEncontrado";
        }
        CentroMedico centro = centroOpt.get();
        
        // Create sort object
        Sort sortObj = Sort.by(sort);
        sortObj = "desc".equalsIgnoreCase(dir) ? sortObj.descending() : sortObj.ascending();
        
        // Create specification for filtering
        Specification<EquipoMedico> spec = Specification.where(
            (root, query, cb) -> cb.equal(root.get("centroMedico"), centro)
        );
        
        // Add search filter if provided
        if (search != null && !search.trim().isEmpty()) {
            String searchTerm = search.trim().toLowerCase();
            spec = spec.and((root, q, cb) -> cb.or(
                cb.like(cb.lower(root.get("serviceCode")), "%" + searchTerm + "%"),
                cb.like(cb.lower(root.get("modelo")), "%" + searchTerm + "%"),
                cb.like(cb.lower(root.get("noSerie")), "%" + searchTerm + "%")
            ));
        }
        
        // Add tipo filter if provided
        if (tipo != null && !tipo.isEmpty()) {
            spec = spec.and((root, q, cb) -> 
                cb.like(cb.lower(root.join("tipo").get("nombre")), "%" + tipo.toLowerCase() + "%")
            );
        }
        
        // Get paginated results
        Page<EquipoMedico> pageData = equipoRepo.findAll(spec, PageRequest.of(page, size, sortObj));
        
        model.addAttribute("centro", centro);
        model.addAttribute("equiposMedicos", pageData.getContent());
        model.addAttribute("page", pageData);
        model.addAttribute("size", size);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("search", search);
        model.addAttribute("tipo", tipo);
        model.addAttribute("nuevoEquipoMedico", new EquipoMedico());
        model.addAttribute("crearUrl", "/centros/" + centro.getCodigo() + "/equipos/crear");
        model.addAttribute("currentYear", Year.now().getValue());
        
        // Get all distinct types that exist in this centro's equipment (not just current page)
        // This way the filter shows all available types in the centro
        Specification<EquipoMedico> centroSpec = Specification.where(
            (root, query, cb) -> cb.equal(root.get("centroMedico"), centro)
        );
        List<EquipoMedico> allCentroEquipment = equipoRepo.findAll(centroSpec);
        List<TipoEquipoMedico> tiposEquipoMedico = allCentroEquipment.stream()
                .map(EquipoMedico::getTipo)
                .distinct()
                .sorted((t1, t2) -> t1.getNombre().compareToIgnoreCase(t2.getNombre()))
                .collect(java.util.stream.Collectors.toList());
        model.addAttribute("tiposEquipoMedico", tiposEquipoMedico);
        
        // Return fragment for AJAX requests
        if (Boolean.TRUE.equals(ajax)) {
            return "dashboard/equipo/vistaEquipoMedico :: equiposTable";
        }
        
        return "dashboard/equipo/vistaEquipoMedico";
    }

    @GetMapping("/centros/{centroId}/equipos/{equipoId}/historial")
    public String verHistorialEquipo(@PathVariable int centroId, @PathVariable long equipoId, Model model) {
        // Verificar que el centro médico existe
        Optional<CentroMedico> centroOpt = centroRepo.findById(centroId);
        if (centroOpt.isEmpty()) {
            return "redirect:/centros?error=CentroNoEncontrado";
        }

        // Buscar el equipo específico
        EquipoMedico equipo = equipoRepo.findById(equipoId);
        if (equipo == null) {
            return "redirect:/centros/" + centroId + "/equipos?error=EquipoNoEncontrado";
        }

        // Verificar que el equipo pertenece al centro médico
        if (equipo.getCentroMedico().getCodigo() != centroOpt.get().getCodigo()) {
            return "redirect:/centros/" + centroId + "/equipos?error=EquipoNoPertenece";
        }

        // Obtener reportes relacionados con este equipo
        List<app.entidades.Reporte> reportes = reporteRepo.findByEquipoMedicoOrderByFechaDesc(equipo);

        // Obtener solicitudes que incluyen este equipo
        List<app.entidades.Solicitud> solicitudes = solicitudRepo.findByMisEquiposContaining(equipo);
        // Ordenar por fecha de creación descendente
        solicitudes.sort((s1, s2) -> s2.getFechaCreacion().compareTo(s1.getFechaCreacion()));

        // Buscar el último reporte para mostrar en estadísticas
        app.entidades.Reporte ultimoReporte = null;
        if (!reportes.isEmpty()) {
            ultimoReporte = reportes.get(0); // Ya ordenados por fecha descendente
        }

        // Agregar datos al modelo
        model.addAttribute("centro", centroOpt.get());
        model.addAttribute("equipo", equipo);
        model.addAttribute("reportes", reportes);
        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute("ultimoReporte", ultimoReporte);
        model.addAttribute("currentYear", Year.now().getValue());

        return "dashboard/equipo/historialEquipo";
    }




}