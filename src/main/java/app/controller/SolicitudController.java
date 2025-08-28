package app.controller;

import app.entidades.*;
import app.repo.*;
import app.servicios.CitaServices;
import app.servicios.CitaEstadoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Base64;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Controller
@RequestMapping("/solicitud")
public class SolicitudController {
    @Autowired
    private SolicitudRepo solicitudRepo;
    @Autowired
    private ClienteRepo clienteRepo;
    @Autowired
    private EquipoMedicoRepo equipoMedicoRepo;
    @Autowired
    private CentroMedicoRepo centroMedicoRepo;


    @Autowired
    private ReporteRepo misReportes;
    @Autowired
    private CitaRepo citaRepo;

    @Autowired
    UsuarioRepo misUsuarios;

    @Autowired
    FotoRepo fotoRepo;

    @Autowired
    GastoRepo gastoRepo;

    @Autowired
    CitaServices misCitasServices;

    @Autowired
    CitaEstadoService citaEstadoService;

    @Autowired
    TipoEquipoMedicoRepo tipoEquipoMedicoRepo;


    @GetMapping
    public String dashboard(Model model,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(defaultValue = "codigoSolicitud") String sort,
                            @RequestParam(defaultValue = "desc") String dir,
                            @RequestParam(value = "ajax", required = false) Boolean ajax,
                            @RequestParam(value = "search", required = false) String search,
                            @RequestParam(value = "estado", required = false) String estado,
                            @RequestParam(value = "prioridad", required = false) String prioridad,
                            @RequestParam(value = "centro", required = false) Integer centroId,
                            @RequestParam(value = "fechaDesde", required = false) String fechaDesde,
                            @RequestParam(value = "fechaHasta", required = false) String fechaHasta) {
        Sort sortObj = Sort.by(sort);
        sortObj = "desc".equalsIgnoreCase(dir) ? sortObj.descending() : sortObj.ascending();

        Specification<Solicitud> spec = Specification.where(null);
        
        // Búsqueda por texto
        if (search != null && !search.trim().isEmpty()) {
            String term = search.trim().toLowerCase();
            spec = spec.and((root, q, cb) -> {
                var descPredicate = cb.like(cb.lower(root.get("descripcion")), "%" + term + "%");
                var codPredicate = cb.like(cb.lower(root.get("codigoSolicitud").as(String.class)), "%" + term + "%");
                
                // Handle optional centro medico join
                var clienteJoin = root.join("cliente");
                var centroJoin = clienteJoin.join("miCentroMedico");
                var centroPredicate = cb.like(cb.lower(centroJoin.get("nombre")), "%" + term + "%");
                
                return cb.or(descPredicate, codPredicate, centroPredicate);
            });
        }
        
        // Filtro por estado
        if (estado != null && !estado.isEmpty()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("estado"), estado));
        }
        
        // Filtro por prioridad
        if (prioridad != null && !prioridad.isEmpty()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("prioridad"), prioridad));
        }
        
        // Filtro por centro médico
        if (centroId != null) {
            spec = spec.and((root, q, cb) -> {
                var clienteJoin = root.join("cliente");
                var centroJoin = clienteJoin.join("miCentroMedico");
                return cb.equal(centroJoin.get("codigoCentroMedico"), centroId);
            });
        }
        
        // Filtro por rango de fechas
        if (fechaDesde != null && !fechaDesde.isEmpty()) {
            java.time.LocalDateTime fechaInicio = java.time.LocalDate.parse(fechaDesde).atStartOfDay();
            spec = spec.and((root, q, cb) -> 
                cb.greaterThanOrEqualTo(root.get("fechaCreacion"), fechaInicio));
        }
        
        if (fechaHasta != null && !fechaHasta.isEmpty()) {
            java.time.LocalDateTime fechaFin = java.time.LocalDate.parse(fechaHasta).atTime(java.time.LocalTime.MAX);
            spec = spec.and((root, q, cb) -> 
                cb.lessThanOrEqualTo(root.get("fechaCreacion"), fechaFin));
        }

        Page<Solicitud> pageData = solicitudRepo.findAll(spec, PageRequest.of(page, size, sortObj));
        model.addAttribute("page", pageData);
        model.addAttribute("lista", pageData.getContent());
        // Agregar datos para el modal de creación
        model.addAttribute("clientes", clienteRepo.findAll());
        model.addAttribute("equipos", equipoMedicoRepo.findAll());
        model.addAttribute("centrosMedicos", centroMedicoRepo.findAll());
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("size", size);
        model.addAttribute("search", search);
        model.addAttribute("estado", estado);
        model.addAttribute("prioridad", prioridad);
        model.addAttribute("centro", centroId);
        model.addAttribute("fechaDesde", fechaDesde);
        model.addAttribute("fechaHasta", fechaHasta);
        
        if (Boolean.TRUE.equals(ajax)) {
            return "dashboard/solicitud/sListar :: solicitudesTable";
        }
        return "dashboard/solicitud/sListar";
    }

    public void cambiarEstados(List<Cita> citas, Solicitud solicitud) {
        for (Cita cita : citas) {
            if(citaEstadoService.calcularEstadoReporte(cita,solicitud) == CitaEstadoService.EstadoReporte.REPORTES_COMPLETOS){
                cita.setEstado("Completada");
                citaRepo.save(cita);
            }
        }
    }

    @GetMapping("/visualizar/{id}")
    public String visualizar(Model model, @PathVariable int id) {
        Solicitud solicitud = solicitudRepo.findById(id).orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
        Cita cita = misCitasServices.getCurrentCita(solicitud);

        Usuario usuario = obtenerUsuarioActual();

        List<Reporte> reportes;
        List<Cita> todasLasCitas;

        if(usuario.getRol().equalsIgnoreCase("Tecnico"))
        {
            reportes = misReportes.findAllBySolicitudAndCita_Tecnico(solicitud,usuario);
            todasLasCitas = citaRepo.findAllBySolicitudAndTecnico(solicitud,usuario);
        }else{
            reportes = misReportes.findAllBySolicitud(solicitud);
            todasLasCitas = citaRepo.findAllBySolicitud(solicitud);
        }

        cambiarEstados(todasLasCitas, solicitud);

        // Crear un mapa completo con información de reportes por cita usando el nuevo servicio
        Map<Integer, Map<String, Object>> reportesPorCita = citaEstadoService.crearMapaReportesPorCita(todasLasCitas, solicitud);
        
        System.out.println("=== DEBUG: MAPA REPORTES POR CITA ===");
        for (Map.Entry<Integer, Map<String, Object>> entry : reportesPorCita.entrySet()) {
            Integer citaId = entry.getKey();
            Map<String, Object> info = entry.getValue();
            System.out.println("Cita " + citaId + ":");
            System.out.println("  - Estado reporte: " + info.get("estadoReporte"));
            System.out.println("  - Total reportes: " + info.get("totalReportes"));
            System.out.println("  - Total equipos: " + info.get("totalEquipos"));
            System.out.println("  - Es completa: " + info.get("esCompleta"));
            System.out.println("  - Es parcial: " + info.get("esParcial"));
        }
        
        model.addAttribute("reportes", reportes);
        model.addAttribute("todasLasCitas", todasLasCitas);
        model.addAttribute("reportesPorCita", reportesPorCita);
        model.addAttribute("citaEstadoService", citaEstadoService); // Para usar en Thymeleaf
        model.addAttribute("CurrentCita", cita);
        model.addAttribute("solicitud", solicitud);
        model.addAttribute("nuevoEquipoMedico", new EquipoMedico());
        model.addAttribute("accionCita", "/solicitud/visualizar/" + id + "/crear-cita");
        model.addAttribute("accionEquipo", "/solicitud/visualizar/" + id + "/crear-equipo");
        
        // Agregar lista de técnicos para el modal de crear cita
        model.addAttribute("tecnicos", misUsuarios.findByRol("Tecnico"));
        
        return "dashboard/solicitud/sVisualizar";
    }

    @PostMapping("/visualizar/{id}/crear-cita")
    public String citaCreate(@ModelAttribute Cita cita, @PathVariable int id, RedirectAttributes redirectAttributes) {
        try {
            Solicitud solicitud = solicitudRepo.findById(id).orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            // Verificar conflicto de horarios con el técnico
            if (cita.getTecnico() != null && cita.getFecha() != null) {
                List<Cita> citasConflicto = citaRepo.findByTecnicoAndFecha(cita.getTecnico(), cita.getFecha());
                if (!citasConflicto.isEmpty()) {
                    String nombreTecnico = cita.getTecnico().getNombre();
                    String fechaFormateada = cita.getFecha().toLocalDate().toString() + " a las " + 
                                           cita.getFecha().toLocalTime().toString();
                    redirectAttributes.addFlashAttribute("errorMessage", 
                        "El técnico " + nombreTecnico + " ya tiene una cita programada para el " + fechaFormateada);
                    return "redirect:/solicitud/visualizar/" + id;
                }
            }
            
            // Establecer la relación entre la cita y la solicitud
            cita.setSolicitud(solicitud);
            cita.setEstado("Pendiente");
            
            // Actualizar el estado de la solicitud
            solicitud.setEstado("En Proceso");
            
            // Guardar la cita y la solicitud
            citaRepo.save(cita);
            solicitudRepo.save(solicitud);
            
            redirectAttributes.addFlashAttribute("successMessage", "Cita creada exitosamente");
            
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error al crear la cita: " + e.getMessage());
        }
        
        return "redirect:/solicitud/visualizar/" + id;
    }

    @PostMapping("/visualizar/{id}/crear-equipo")
    public String equipoCreate(@ModelAttribute EquipoMedico equipo, 
                              @PathVariable int id, 
                              @RequestParam(required = false) Integer tipoEquipoMedicoId) {
        try {
            Solicitud solicitud = solicitudRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            // Manejar el tipo de equipo médico
            if (tipoEquipoMedicoId != null) {
                TipoEquipoMedico tipo = tipoEquipoMedicoRepo.findById(tipoEquipoMedicoId)
                    .orElseThrow(() -> new RuntimeException("Tipo de equipo médico no encontrado"));
                equipo.setTipo(tipo);
            } else {
                return "redirect:/solicitud/visualizar/" + id + "?error=Debe seleccionar un tipo de equipo";
            }
            
            // Verificar que el service code no esté duplicado
            if (equipoMedicoRepo.existsByServiceCode(equipo.getServiceCode())) {
                return "redirect:/solicitud/visualizar/" + id + "?error=Ya existe un equipo con ese Service Code";
            }
            
            equipo.setCentroMedico(solicitud.getCliente().getMiCentroMedico());
            equipo.setId(null);
            EquipoMedico equipoGuardado = equipoMedicoRepo.save(equipo);
            solicitud.addEquipo(equipoGuardado);
            solicitudRepo.save(solicitud);
            
            return "redirect:/solicitud/visualizar/" + id + "?success=Equipo médico creado exitosamente";
        } catch (Exception e) {
            System.err.println("Error al crear equipo médico: " + e.getMessage());
            return "redirect:/solicitud/visualizar/" + id + "?error=Error al crear el equipo médico: " + e.getMessage();
        }
    }

    @GetMapping("/visualizar/{id}/eliminar-equipo/{equipoId}")
    @Transactional
    public String eliminar(@PathVariable int id, @PathVariable long equipoId) {
        try {
            // Buscar la solicitud
            Solicitud solicitud = solicitudRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            // Buscar el equipo
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoId);
            if (equipo == null) {
                return "redirect:/solicitud/visualizar/" + id + "?error=Equipo no encontrado";
            }
            
            // Verificar que el equipo está asociado a esta solicitud
            if (!solicitud.getMisEquipos().contains(equipo)) {
                return "redirect:/solicitud/visualizar/" + id + "?error=El equipo no está asociado a esta solicitud";
            }
            
            // Remover el equipo usando el método específico
            boolean removed = solicitud.removeEquipoById(equipoId);
            
            if (removed) {
                // Guardar la solicitud actualizada
                solicitudRepo.save(solicitud);
                return "redirect:/solicitud/visualizar/" + id + "?success=Equipo eliminado correctamente";
            } else {
                return "redirect:/solicitud/visualizar/" + id + "?error=No se pudo eliminar el equipo";
            }
            
        } catch (Exception e) {
            // Log the error
            System.err.println("Error eliminando equipo " + equipoId + " de solicitud " + id + ": " + e.getMessage());
            return "redirect:/solicitud/visualizar/" + id + "?error=Error interno al eliminar el equipo";
        }
    }

    @PostMapping("/visualizar/{id}/agregar-equipos")
    @ResponseBody
    public String agregarEquiposExistentes(@PathVariable int id, @RequestParam("equiposIds") List<Integer> equiposIds) {
        try {
            Solicitud solicitud = solicitudRepo.findById(id).orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            // Obtener los equipos por sus IDs
            List<EquipoMedico> equiposAAgregar = new ArrayList<>();
            for (Integer equipoId : equiposIds) {
        EquipoMedico equipo = equipoMedicoRepo.findById(equipoId);
                if (equipo != null) {
                    equiposAAgregar.add(equipo);
                }
            }
            
            // Agregar los equipos a la solicitud (evitando duplicados)
            for (EquipoMedico equipo : equiposAAgregar) {
                if (!solicitud.getMisEquipos().contains(equipo)) {
                    solicitud.addEquipo(equipo);
                }
            }
            
            // Guardar la solicitud actualizada
        solicitudRepo.save(solicitud);
            
            return "success";
        } catch (Exception e) {
            throw new RuntimeException("Error al agregar equipos: " + e.getMessage());
        }
    }

    @GetMapping("/visualizar/{id}/citas")
    @ResponseBody
    public ResponseEntity<?> obtenerCitasPaginadas(
            @PathVariable int id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "3") int size) {
        try {
            System.out.println("=== INICIO ENDPOINT CITAS ===");
            System.out.println("Solicitud ID: " + id);
            System.out.println("Página: " + page + ", Tamaño: " + size);
            
            Solicitud solicitud = solicitudRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            System.out.println("Solicitud encontrada: " + solicitud.getCodigoSolicitud());
            System.out.println("Descripción solicitud: " + solicitud.getDescripcion());
            
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "fecha"));
            System.out.println("Pageable creado: " + pageable);
            
            Page<Cita> citas = citaRepo.findBySolicitudOrderByFechaAsc(solicitud, pageable);
            
            System.out.println("=== RESULTADOS QUERY ===");
            System.out.println("Total elementos: " + citas.getTotalElements());
            System.out.println("Total páginas: " + citas.getTotalPages());
            System.out.println("Página actual: " + citas.getNumber());
            System.out.println("Elementos en página: " + citas.getContent().size());
            System.out.println("Es primera página: " + citas.isFirst());
            System.out.println("Es última página: " + citas.isLast());
            System.out.println("Está vacía: " + citas.isEmpty());
            
            if (citas.getContent().size() > 0) {
                System.out.println("=== DETALLES DE CADA CITA ===");
                for (int i = 0; i < citas.getContent().size(); i++) {
                    Cita cita = citas.getContent().get(i);
                    System.out.println("Cita [" + i + "]:");
                    System.out.println("  - ID: " + cita.getCodigoCita());
                    System.out.println("  - Fecha: " + cita.getFecha());
                    System.out.println("  - Estado: " + cita.getEstado());
                    System.out.println("  - Técnico: " + (cita.getTecnico() != null ? cita.getTecnico().getNombre() : "null"));
                    System.out.println("  - Solicitud: " + (cita.getSolicitud() != null ? cita.getSolicitud().getCodigoSolicitud() : "null"));
                    System.out.println("  - Objeto completo: " + cita.toString());
                }
            } else {
                System.out.println("❌ NO HAY CITAS EN LA PÁGINA");
                
                // Verificar si hay citas en total para esta solicitud
                System.out.println("=== VERIFICACIÓN ALTERNATIVA ===");
                List<Cita> todasLasCitas = citaRepo.findAllBySolicitud(solicitud);
                System.out.println("Citas totales en BD para esta solicitud: " + todasLasCitas.size());
                
                if (todasLasCitas.size() > 0) {
                    System.out.println("Detalles de todas las citas encontradas:");
                    for (Cita c : todasLasCitas) {
                        System.out.println("  - Cita " + c.getCodigoCita() + ": " + c.getFecha() + " (" + c.getEstado() + ")");
                    }
                }
            }
            
            System.out.println("=== FIN ENDPOINT CITAS ===");
            return ResponseEntity.ok(citas);
        } catch (Exception e) {
            System.err.println("=== ERROR al obtener citas: " + e.getMessage());
            e.printStackTrace();
            
            // Retornar un error JSON más informativo
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", true);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("solicitudId", id);
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
    
    // Endpoint de prueba simple
    @GetMapping("/visualizar/{id}/test")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> testEndpoint(@PathVariable int id) {
        System.out.println("=== ENDPOINT TEST ===");
        System.out.println("ID recibido: " + id);
        
        Map<String, Object> response = new HashMap<>();
        response.put("solicitudId", id);
        response.put("timestamp", LocalDateTime.now().toString());
        response.put("status", "OK");
        
        // Verificar si existe la solicitud
        try {
            Solicitud solicitud = solicitudRepo.findById(id).orElse(null);
            if (solicitud != null) {
                response.put("solicitudExists", true);
                response.put("solicitudDescripcion", solicitud.getDescripcion());
                
                // Contar citas directamente
                List<Cita> allCitas = citaRepo.findAllBySolicitud(solicitud);
                response.put("totalCitasInDB", allCitas.size());
                
                System.out.println("Solicitud encontrada: " + solicitud.getCodigoSolicitud());
                System.out.println("Total citas en BD: " + allCitas.size());
            } else {
                response.put("solicitudExists", false);
                System.out.println("❌ Solicitud NO encontrada");
            }
        } catch (Exception e) {
            response.put("error", e.getMessage());
            System.err.println("Error en test: " + e.getMessage());
        }
        
        System.out.println("Response test: " + response);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/visualizar/{id}/debug-citas")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> debugCitas(@PathVariable int id) {
        System.out.println("=== DEBUG CITAS ENDPOINT ===");
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            Solicitud solicitud = solicitudRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            System.out.println("Solicitud: " + solicitud.getCodigoSolicitud());
            
            // Obtener todas las citas sin paginación
            List<Cita> todasLasCitas = citaRepo.findAllBySolicitud(solicitud);
            System.out.println("Citas encontradas: " + todasLasCitas.size());
            
            response.put("solicitudId", id);
            response.put("totalCitas", todasLasCitas.size());
            response.put("citas", todasLasCitas);
            
            // Logging detallado de cada cita
            for (int i = 0; i < todasLasCitas.size(); i++) {
                Cita cita = todasLasCitas.get(i);
                System.out.println("Cita " + i + ":");
                System.out.println("  ID: " + cita.getCodigoCita());
                System.out.println("  Fecha: " + cita.getFecha());
                System.out.println("  Estado: " + cita.getEstado());
                System.out.println("  Técnico: " + (cita.getTecnico() != null ? cita.getTecnico().getNombre() : "null"));
            }
            
        } catch (Exception e) {
            System.err.println("Error en debug-citas: " + e.getMessage());
            e.printStackTrace();
            response.put("error", e.getMessage());
        }
        
        return ResponseEntity.ok(response);
    }
    
    // Endpoint alternativo para probar sin paginación
    @GetMapping("/visualizar/{id}/citas-simple")
    @ResponseBody
    public ResponseEntity<?> obtenerCitasSimple(@PathVariable int id) {
        try {
            System.out.println("=== ENDPOINT SIMPLE - Solicitud: " + id);
            
            Solicitud solicitud = solicitudRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            List<Cita> citas = citaRepo.findAllBySolicitud(solicitud);
            System.out.println("Citas encontradas (simple): " + citas.size());
            
            // Crear respuesta que simule Page para compatibilidad
            Map<String, Object> response = new HashMap<>();
            response.put("content", citas);
            response.put("totalElements", citas.size());
            response.put("totalPages", 1);
            response.put("number", 0);
            response.put("size", citas.size());
            response.put("first", true);
            response.put("last", true);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error en endpoint simple: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Endpoint para obtener la próxima cita de una solicitud
    @GetMapping("/visualizar/{id}/proxima-cita")
    @ResponseBody
    public ResponseEntity<?> obtenerProximaCita(@PathVariable int id) {

        Usuario usuario = obtenerUsuarioActual();

        try {

            Cita proximaCita = null;

            if(usuario.getRol().equalsIgnoreCase("Tecnico"))
            {
                List<String> estadosPendientes = java.util.Arrays.asList("ACEPTADA", "EN_PROGRESO");

                List<Cita> pendientes = citaRepo.findByTecnicoAndEstadoInOrderByFechaAsc(usuario, estadosPendientes);

                if (pendientes == null || pendientes.isEmpty()) {
                    return null; // o devuelve un DTO vacío según tu implementación
                }

                LocalDateTime ahora = LocalDateTime.now();

                proximaCita = null;
                for (Cita c : pendientes) {
                    if (c.getFecha() == null) continue;
                    if (!c.getFecha().isAfter(ahora)) { // c.fecha <= ahora
                        proximaCita = c; // nos quedamos con la última que cumple
                    } else {
                        break; // como están ordenadas asc, lo que sigue ya es > ahora
                    }
                }

                if (proximaCita == null) {
                    // No hay ninguna que ya haya iniciado; mostramos la primera futura
                    proximaCita = pendientes.get(0);
                }
            }else {
                Solicitud solicitud = solicitudRepo.findById(id)
                        .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));

                List<Cita> citasFuturas = citaRepo.findBySolicitudAndFechaAfterOrderByFechaAsc(
                        solicitud, LocalDateTime.now());

                List<Cita> citasNoCompletadas = citasFuturas.stream()
                        .filter(cita -> !"Completada".equalsIgnoreCase(cita.getEstado()))
                        .collect(Collectors.toList());

                if (citasNoCompletadas.isEmpty()) {
                    return ResponseEntity.ok().body(null);
                }

                proximaCita = citasNoCompletadas.get(0);
            }

            return ResponseEntity.ok(proximaCita);
            
        } catch (Exception e) {

            e.printStackTrace();
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", true);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("solicitudId", id);
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @GetMapping("/current-cita-manager/{id}")
    public String CitaManager(Model model, @PathVariable int id, 
                              @RequestParam(value = "reporteCreado", required = false) String reporteCreado) {

        Solicitud solicitud = solicitudRepo.findById(id).orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
        Cita cita = misCitasServices.getCurrentCita(solicitud);

        // Obtener SOLO los reportes de la cita ACTUAL
        List<Reporte> reportes = new ArrayList<>();
        if (cita != null) {
            reportes = misReportes.findAllByCita(cita);
            for (Reporte r : reportes) {
            }
        } else {
            System.out.println("No hay cita actual, no se cargan reportes");
        }
        
        model.addAttribute("cita", cita);
        model.addAttribute("solicitud", solicitud);
        model.addAttribute("NewReporte", new Reporte()); // Siempre un reporte nuevo
        model.addAttribute("reportesCita", reportes); // Lista de reportes SOLO de esta cita
        model.addAttribute("NewCita", new Cita());
        model.addAttribute("crearReporte", "/solicitud/current-cita-manager/" + id + "/crear-reporte");

        // Agregar atributos para el modal de gastos
        model.addAttribute("tiposGasto", Gasto.TipoGasto.values());
        model.addAttribute("nuevoGasto", new Gasto());
        
        // Agregar mensaje de éxito si se creó un reporte
        if ("true".equals(reporteCreado)) {
            model.addAttribute("successMessage", "Reporte creado exitosamente");
        }

        return "dashboard/cita/manageCita";
    }

    // NUEVO MÉTODO: Gestionar cita específica por ID
    @GetMapping("/current-cita-manager/{solicitudId}/{citaId}")
    public String CitaManagerSpecific(Model model, @PathVariable int solicitudId, @PathVariable int citaId,
                                      @RequestParam(value = "reporteCreado", required = false) String reporteCreado) {
        System.out.println("=== INICIANDO CITA MANAGER ESPECÍFICA ===");
        System.out.println("Solicitud ID: " + solicitudId);
        System.out.println("Cita ID: " + citaId);
        System.out.println("Reporte creado: " + reporteCreado);
        
        Solicitud solicitud = solicitudRepo.findById(solicitudId).orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
        Cita cita = citaRepo.findById(citaId).orElseThrow(() -> new RuntimeException("Cita no encontrada"));
        
        // Verificar que la cita pertenece a la solicitud  
        if (!Objects.equals(cita.getSolicitud().getCodigoSolicitud(), solicitud.getCodigoSolicitud())) {
            throw new RuntimeException("La cita no pertenece a esta solicitud");
        }

        System.out.println("✅ Cita específica: " + cita.getCodigoCita() + " - Estado: " + cita.getEstado());
        System.out.println("✅ Solicitud: " + solicitud.getCodigoSolicitud());
        System.out.println("✅ Total equipos en solicitud: " + solicitud.getMisEquipos().size());

        // Obtener SOLO los reportes de esta cita específica
        List<Reporte> reportes = misReportes.findAllByCita(cita);
        System.out.println("✅ Reportes encontrados para cita " + cita.getCodigoCita() + ": " + reportes.size());
        for (Reporte r : reportes) {
            System.out.println("  - Reporte ID: " + r.getCodigoReporte() + 
                             ", Equipo: " + (r.getEquipoMedico() != null ? r.getEquipoMedico().getServiceCode() : "NULL"));
        }
        
        model.addAttribute("cita", cita);
        model.addAttribute("solicitud", solicitud);
        model.addAttribute("NewReporte", new Reporte()); 
        model.addAttribute("reportesCita", reportes); 
        model.addAttribute("NewCita", new Cita());
        model.addAttribute("crearReporte", "/solicitud/current-cita-manager/" + solicitudId + "/" + citaId + "/crear-reporte");

        // Agregar atributos para el modal de gastos
        model.addAttribute("tiposGasto", Gasto.TipoGasto.values());
        model.addAttribute("nuevoGasto", new Gasto());
        
        // Agregar mensaje de éxito si se creó un reporte
        if ("true".equals(reporteCreado)) {
            model.addAttribute("successMessage", "Reporte creado exitosamente");
        }

        System.out.println("=== FIN CITA MANAGER ESPECÍFICA ===");
        return "dashboard/cita/manageCita";
    }

    // Crear reporte en cita específica (NUEVO MÉTODO)
    @PostMapping("/current-cita-manager/{solicitudId}/{citaId}/crear-reporte")
    public String crearReporteSpecific(@ModelAttribute Reporte reporte,
                                       @PathVariable int solicitudId,
                                       @PathVariable int citaId,
                                       @RequestParam(value = "equipoMedicoId", required = false) Long equipoMedicoId,
                                       @RequestParam("Photos") MultipartFile[] imagenes,
                                       @RequestParam("FirTec") MultipartFile firmaTecnico,
                                       @RequestParam("FirCli") MultipartFile firmaCliente,
                                       @RequestParam(value = "gastosData", required = false) String gastosDataJson,
                                       RedirectAttributes redirectAttributes) throws IOException {
        try {
            System.out.println("=== CREANDO REPORTE EN CITA ESPECÍFICA ===");
            System.out.println("Solicitud ID: " + solicitudId + ", Cita ID: " + citaId + ", Equipo ID: " + equipoMedicoId);
            
            Solicitud solicitud = solicitudRepo.findById(solicitudId).orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            Cita cita = citaRepo.findById(citaId).orElseThrow(() -> new RuntimeException("Cita no encontrada"));
            
            // Verificar que la cita pertenece a la solicitud
            if (!Objects.equals(cita.getSolicitud().getCodigoSolicitud(), solicitud.getCodigoSolicitud())) {
                throw new RuntimeException("La cita no pertenece a esta solicitud");
            }
            
            if (equipoMedicoId == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Debe seleccionar un equipo médico");
                return "redirect:/solicitud/current-cita-manager/" + solicitudId + "/" + citaId;
            }

            EquipoMedico equipoMedico = equipoMedicoRepo.findById(equipoMedicoId).orElse(null);
            if (equipoMedico == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Equipo médico no encontrado");
                return "redirect:/solicitud/current-cita-manager/" + solicitudId + "/" + citaId;
            }

            // Verificar que el equipo pertenece a la solicitud
            boolean equipoPertenece = solicitud.getMisEquipos().stream()
                    .anyMatch(equipo -> equipo.getId().equals(equipoMedicoId));
            
            if (!equipoPertenece) {
                redirectAttributes.addFlashAttribute("errorMessage", "El equipo médico no pertenece a esta solicitud");
                return "redirect:/solicitud/current-cita-manager/" + solicitudId + "/" + citaId;
            }

            // Verificar que no existe ya un reporte para este equipo en esta cita
            boolean reporteExiste = misReportes.existsByCitaAndEquipoMedico(cita, equipoMedico);
            if (reporteExiste) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ya existe un reporte para este equipo en esta cita");
                return "redirect:/solicitud/current-cita-manager/" + solicitudId + "/" + citaId;
            }

            // Resto de la lógica igual que el método original...
            reporte.setSolicitud(solicitud);
            reporte.setCita(cita);
            reporte.setEquipoMedico(equipoMedico);
            reporte.setFecha(LocalDateTime.now());

            // Procesar imágenes...
            if (imagenes != null && imagenes.length > 0) {
                List<Foto> fotos = new ArrayList<>();
                for (MultipartFile imagen : imagenes) {
                    if (!imagen.isEmpty()) {
                        Foto foto = new Foto();
                        foto.setFotoBase64(Base64.getEncoder().encodeToString(imagen.getBytes()));
                        fotoRepo.save(foto);
                        fotos.add(foto);
                    }
                }
                reporte.setImagenes(fotos);
            }

            // Procesar firma técnico...
            if (firmaTecnico != null && !firmaTecnico.isEmpty()) {
                Foto fotoFirmaTecnico = new Foto();
                fotoFirmaTecnico.setFotoBase64(Base64.getEncoder().encodeToString(firmaTecnico.getBytes()));
                fotoRepo.save(fotoFirmaTecnico);
                reporte.setFirmaTecnico(fotoFirmaTecnico);
            }

            // Procesar firma cliente...
            if (firmaCliente != null && !firmaCliente.isEmpty()) {
                Foto fotoFirmaCliente = new Foto();
                fotoFirmaCliente.setFotoBase64(Base64.getEncoder().encodeToString(firmaCliente.getBytes()));
                fotoRepo.save(fotoFirmaCliente);
                reporte.setFirmaCliente(fotoFirmaCliente);
            }

            // Guardar el reporte primero
            Reporte reporteGuardado = misReportes.save(reporte);

            // Procesar gastos...
            if (gastosDataJson != null && !gastosDataJson.trim().isEmpty()) {
                try {
                    ObjectMapper objectMapper = new ObjectMapper();
                    List<Map<String, Object>> gastosData = objectMapper.readValue(gastosDataJson, List.class);
                    
                    for (Map<String, Object> gastoData : gastosData) {
                        Gasto gasto = new Gasto();
                        gasto.setReporte(reporteGuardado);
                        gasto.setTipoGasto(Gasto.TipoGasto.valueOf((String) gastoData.get("tipo")));
                        gasto.setDescripcion((String) gastoData.get("descripcion"));
                        gasto.setCosto(Double.parseDouble(gastoData.get("monto").toString()));
                        gastoRepo.save(gasto);
                    }
                } catch (Exception e) {
                    System.out.println("Error procesando gastos: " + e.getMessage());
                }
            }

            System.out.println("✅ Reporte creado exitosamente: ID=" + reporteGuardado.getCodigoReporte());
            redirectAttributes.addFlashAttribute("successMessage", "Reporte creado exitosamente");
            return "redirect:/solicitud/current-cita-manager/" + solicitudId + "/" + citaId + "?reporteCreado=true";

        } catch (Exception e) {
            System.out.println("❌ Error al crear reporte: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error al crear el reporte: " + e.getMessage());
            return "redirect:/solicitud/current-cita-manager/" + solicitudId + "/" + citaId;
        }
    }

    // Crear reporte (MÉTODO LEGACY)
    @PostMapping("/current-cita-manager/{id}/crear-reporte")
    public String crearReporte(@ModelAttribute Reporte reporte,
                               @PathVariable int id,
                               @RequestParam(value = "equipoMedicoId", required = false) Long equipoMedicoId,
                               @RequestParam("Photos") MultipartFile[] imagenes,
                               @RequestParam("FirTec") MultipartFile firmaTecnico,
                               @RequestParam("FirCli") MultipartFile firmaCliente,
                               // 1. Recibe 'gastosData' como una cadena String
                               @RequestParam(value = "gastosData", required = false) String gastosDataJson,
                               RedirectAttributes redirectAttributes) throws IOException {

        try {
            Solicitud solicitud = solicitudRepo.findById(id).orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            Cita cita = misCitasServices.getCurrentCita(solicitud);
            
            // Validar que se especificó un equipo médico
            if (equipoMedicoId == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Debe especificar un equipo médico para el reporte");
                return "redirect:/solicitud/current-cita-manager/" + id;
            }
            
            // Buscar el equipo médico
            EquipoMedico equipoMedico = equipoMedicoRepo.findById(equipoMedicoId).orElse(null);
            if (equipoMedico == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Equipo médico no encontrado");
                return "redirect:/solicitud/current-cita-manager/" + id;
            }
            
            // Verificar que el equipo pertenece a la solicitud
            System.out.println("DEBUG: Validando equipo ID: " + equipoMedicoId + " para solicitud ID: " + id);
            System.out.println("DEBUG: Equipos en la solicitud: " + solicitud.getMisEquipos().size());
            for (EquipoMedico eq : solicitud.getMisEquipos()) {
                System.out.println("DEBUG: - Equipo ID: " + eq.getId() + ", Código: " + eq.getServiceCode());
            }
            
            boolean equipoPertenece = solicitud.getMisEquipos().stream()
                    .anyMatch(equipo -> equipo.getId().equals(equipoMedicoId));
            if (!equipoPertenece) {
                System.out.println("DEBUG: El equipo " + equipoMedicoId + " NO pertenece a la solicitud " + id);
                redirectAttributes.addFlashAttribute("errorMessage", "El equipo médico seleccionado no pertenece a esta solicitud");
                return "redirect:/solicitud/current-cita-manager/" + id;
            }
            System.out.println("DEBUG: Validación exitosa - El equipo pertenece a la solicitud");
            
            // Verificar si ya existe un reporte para este equipo en esta cita
            if (misReportes.existsByCitaAndEquipoMedico(cita, equipoMedico)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Ya existe un reporte para este equipo en esta cita");
                return "redirect:/solicitud/current-cita-manager/" + id;
            }
            
            Foto fotoFirmaTecnico = new Foto(firmaTecnico);
            Foto fotoFirmaCliente = new Foto(firmaCliente);
            List<Foto> fotos = new ArrayList<>();
            for (MultipartFile imagen : imagenes) {
                if (!imagen.isEmpty()) {
                    Foto foto = new Foto(imagen);
                    fotos.add(foto);
                }
            }
            fotoRepo.saveAll(fotos);
            fotoRepo.save(fotoFirmaTecnico);
            fotoRepo.save(fotoFirmaCliente);
            reporte.setCita(cita);
            reporte.setFecha(LocalDateTime.now());
            reporte.setFirmaTecnico(fotoFirmaTecnico);
            reporte.setFirmaCliente(fotoFirmaCliente);
            reporte.setImagenes(fotos);
            reporte.setSolicitud(solicitud);
            reporte.setEquipoMedico(equipoMedico); // Asociar el equipo médico al reporte
            
            // No cambiar el estado de la cita automáticamente
            // La cita se completará cuando todos los equipos tengan reportes
            // cita.setEstado("Completada");
            // citaRepo.save(cita);
            
            misReportes.save(reporte);

            // 2. Deserializa la cadena JSON a una lista de objetos Gasto
            if (gastosDataJson != null && !gastosDataJson.isEmpty()) {
                ObjectMapper objectMapper = new ObjectMapper();
                List<Gasto> gastos = objectMapper.readValue(gastosDataJson, new TypeReference<List<Gasto>>(){});

                if (!gastos.isEmpty()) {
                    for (Gasto gasto : gastos) {
                        gasto.setReporte(reporte);
                        gasto.setFechaRegistro(LocalDateTime.now());
                        gastoRepo.save(gasto);
                    }
                }
            }

            return "redirect:/solicitud/current-cita-manager/" + id + "?reporteCreado=true";
            
        } catch (Exception e) {
            e.printStackTrace(); // Para debugging
            redirectAttributes.addFlashAttribute("errorMessage", "Error al crear el reporte: " + e.getMessage());
            return "redirect:/solicitud/current-cita-manager/" + id;
        }
    }

    // Nuevo endpoint para agregar gastos via AJAX
    @PostMapping("/reporte/{reporteId}/agregar-gasto")
    @ResponseBody
    public String agregarGasto(@PathVariable Integer reporteId,
                               @RequestParam("tipoGasto") Gasto.TipoGasto tipoGasto,
                               @RequestParam("costo") Double costo,
                               @RequestParam(value = "nombrePieza", required = false) String nombrePieza,
                               @RequestParam(value = "descripcion", required = false) String descripcion) {

        Reporte reporte = misReportes.findById(reporteId)
                .orElseThrow(() -> new RuntimeException("Reporte no encontrado"));

        Gasto gasto = new Gasto();
        gasto.setTipoGasto(tipoGasto);
        gasto.setCosto(costo);
        gasto.setReporte(reporte);
        gasto.setFechaRegistro(LocalDateTime.now());

        // Si es tipo PIEZA, establecer el nombre de la pieza
        if (tipoGasto == Gasto.TipoGasto.PIEZA && nombrePieza != null && !nombrePieza.isEmpty()) {
            gasto.setNombrePieza(nombrePieza);
        }

        if (descripcion != null && !descripcion.isEmpty()) {
            gasto.setDescripcion(descripcion);
        }

        gastoRepo.save(gasto);

        return "success";
    }

    // Endpoint para obtener gastos de un reporte
    @GetMapping("/reporte/{reporteId}/gastos")
    @ResponseBody
    public List<Gasto> obtenerGastos(@PathVariable Integer reporteId) {
        Reporte reporte = misReportes.findById(reporteId)
                .orElseThrow(() -> new RuntimeException("Reporte no encontrado"));
        return reporte.getMisGastos();
    }

    // Endpoint para eliminar un gasto
    @DeleteMapping("/gasto/{gastoId}")
    @ResponseBody
    public String eliminarGasto(@PathVariable Long gastoId) {
        gastoRepo.deleteById(gastoId);
        return "success";
    }




    @GetMapping("/crear")
    public String mostrarFormulario(Model model) {
        Solicitud solicitud = new Solicitud();
        solicitud.setMisEquipos(new ArrayList<>());
        model.addAttribute("solicitud", solicitud);
        model.addAttribute("clientes", clienteRepo.findAll());
        model.addAttribute("equipos", equipoMedicoRepo.findAll());
        model.addAttribute("accion", "solicitud/crear");
        return "dashboard/solicitud/sCreacion"; // Este debe ser el nombre del HTML
    }

    // Guardar solicitud (POST)
    @PostMapping("/crear")
    public String guardarSolicitud(@ModelAttribute Solicitud solicitud) {
        try {
            // Asignar fecha actual (ya que no se envía desde el form)
            solicitud.setFechaCreacion(LocalDateTime.now());
            solicitud.setEstado("Pendiente");

            // Guardar la solicitud
            solicitudRepo.save(solicitud);

            return "redirect:/solicitud"; // Redirigir luego de guardar
        } catch (Exception e) {
            // En caso de error, redirigir con mensaje de error
            return "redirect:/solicitud?error=true";
        }
    }

    @GetMapping("/editar/{id}")
    public String mostrarFormularioEdicion(@PathVariable("id") int id, Model model) {
        // Buscar la solicitud en el repositorio
        Solicitud Solicitud = solicitudRepo.findById(id).get();
        // Agregar al modelo la solicitud a editar
        model.addAttribute("solicitud", Solicitud);
        model.addAttribute("clientes", clienteRepo.findAll());
        model.addAttribute("equipos", equipoMedicoRepo.findAll());
        model.addAttribute("accion", "solicitud/editar");
        return "dashboard/solicitud/sCreacion"; // Reutilizas el mismo HTML
    }

    @PostMapping("/editar")
    public String actualizarSolicitud(@ModelAttribute Solicitud solicitud) {
        // Buscar la solicitud existente (asegúrate de que el objeto solicitud incluya el ID)
        Solicitud solicitudExistente = solicitudRepo.findById(solicitud.getCodigoSolicitud())
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
        
        // Actualiza solo los campos que se pueden editar desde el modal
        solicitudExistente.setDescripcion(solicitud.getDescripcion());
        solicitudExistente.setPrioridad(solicitud.getPrioridad());
        solicitudExistente.setEstado(solicitud.getEstado());

        // Guarda la solicitud actualizada
        solicitudRepo.save(solicitudExistente);

        // Redirige de vuelta a la vista de la solicitud específica
        return "redirect:/solicitud/visualizar/" + solicitud.getCodigoSolicitud();
    }


    @GetMapping("/eliminar/{id}")
    public String eliminar(@PathVariable int id, RedirectAttributes ra) {
        Solicitud solicitud = solicitudRepo.findById(id).orElseThrow(() -> new RuntimeException("Solicitud no encontrado"));

        boolean tieneCitas = !citaRepo.findAllBySolicitud(solicitud).isEmpty();

        if (tieneCitas) {
            ra.addFlashAttribute("error", "No se puede eliminar la solicitud porque tiene citas asociadas.");
            return "redirect:/solicitud"; // regresas al listado
        }

        solicitudRepo.delete(solicitud);
        return "redirect:/solicitud"; // nombre del HTML sin extensión
    }

    private Usuario obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null) {
            throw new RuntimeException("No hay autenticación activa");
        }

        if (auth.getPrincipal() instanceof Usuario) {
            return (Usuario) auth.getPrincipal();
        } else {
            String username = auth.getName();
            return misUsuarios.findByUsername(username)
                    .orElseGet(() -> misUsuarios.findByEmail(username)
                            .orElseThrow(() -> new RuntimeException("Usuario no encontrado: " + username)));
        }
    }


}