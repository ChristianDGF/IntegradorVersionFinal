package app.controller;

import app.entidades.*;
import app.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class CentroMedicoController {
    
    @Autowired
    private CentroMedicoRepo centroMedicoRepo;
    
    @Autowired
    private EquipoMedicoRepo equipoMedicoRepo;
    
    @Autowired
    private ClienteRepo clienteRepo;
    
    @Autowired
    private SolicitudRepo solicitudRepo;
    
    @Autowired
    private CitaRepo citaRepo;
    
    @Autowired
    private ReporteRepo reporteRepo;
    
    @Value("${google.maps.api.key}")
    private String googleMapsApiKey;

    @GetMapping("/centros-medicos")
    public String listarCentrosMedicos(Model model) {
        model.addAttribute("centrosMedicos", centroMedicoRepo.findAll());
        model.addAttribute("nuevoCentroMedico", new CentroMedico());
        model.addAttribute("googleMapsApiKey", googleMapsApiKey != null ? googleMapsApiKey : "");
        model.addAttribute("useOpenStreetMapOnly", googleMapsApiKey == null || googleMapsApiKey.trim().isEmpty());
        return "dashboard/usuario/vistaCentroMedico";
    }

    @PostMapping("/centros-medicos/crear")
    public String crearCentroMedico(@ModelAttribute CentroMedico nuevoCentroMedico) {

        if (nuevoCentroMedico.getRnc() != null && centroMedicoRepo.existsByRnc(nuevoCentroMedico.getRnc())) {
            return "redirect:/centros-medicos";
        }
        if (nuevoCentroMedico.getTelefono() != null && centroMedicoRepo.existsByTelefono(nuevoCentroMedico.getTelefono())) {
            return "redirect:/centros-medicos";
        }

        nuevoCentroMedico.setEstado(true);
        centroMedicoRepo.save(nuevoCentroMedico);
        return "redirect:/centros-medicos";
    }

    @PostMapping("/centros-medicos/editar/{id}")
    public String editarCentroMedico(@PathVariable Integer id, @ModelAttribute CentroMedico centroMedicoEditado) {
        CentroMedico centroExistente = centroMedicoRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Centro Medico no encontrado"));

        if (centroMedicoEditado.getRnc() != null && centroMedicoRepo.existsByRncIgnoreCaseAndCodigoCentroMedicoNot(centroMedicoEditado.getRnc(), id)) {
            return "redirect:/centros-medicos";
        }
        if (centroMedicoEditado.getTelefono() != null && centroMedicoRepo.existsByTelefonoAndCodigoCentroMedicoNot(centroMedicoEditado.getTelefono(), id)) {
            return "redirect:/centros-medicos";
        }

        // Actualizar los campos
        centroExistente.setNombre(centroMedicoEditado.getNombre());
        centroExistente.setRnc(centroMedicoEditado.getRnc());
        centroExistente.setTelefono(centroMedicoEditado.getTelefono());
        centroExistente.setDireccion(centroMedicoEditado.getDireccion());
        centroExistente.setCoordenadas(centroMedicoEditado.getCoordenadas());
        
        centroMedicoRepo.save(centroExistente);
        return "redirect:/centros-medicos";
    }

    @DeleteMapping("/centros-medicos/eliminar/{id}")
    @ResponseBody
    public ResponseEntity<String> eliminarCentroMedico(@PathVariable Integer id) {
        try {
            CentroMedico centroMedico = centroMedicoRepo.findById(id)
                    .orElseThrow(() -> new RuntimeException("Centro Médico no encontrado"));
            
            // Verificar si el centro médico tiene entidades relacionadas
            String validationResult = validarEliminacionCentroMedico(centroMedico);
            if (validationResult != null) {
                return ResponseEntity.badRequest().body(validationResult);
            }
            
            // Si no hay entidades relacionadas, proceder con la eliminación
            centroMedicoRepo.delete(centroMedico);
            
            return ResponseEntity.ok("Centro médico eliminado correctamente");
            
        } catch (Exception e) {
            System.err.println("Error al eliminar centro médico: " + e.getMessage());
            return ResponseEntity.status(500).body("Error interno del servidor: " + e.getMessage());
        }
    }
    
    @GetMapping("/centro-medico/visualizar/{id}")
    public String visualizarCentroMedico(@PathVariable Integer id, Model model) {
        CentroMedico centroMedico = centroMedicoRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Centro Médico no encontrado"));
        
        // Debug: Verificar las coordenadas del centro médico
        System.out.println("=== DEBUG CENTRO MÉDICO ===");
        System.out.println("Centro ID: " + centroMedico.getCodigo());
        System.out.println("Centro Nombre: " + centroMedico.getNombre());
        System.out.println("Centro Coordenadas: " + centroMedico.getCoordenadas());
        System.out.println("Centro Dirección: " + centroMedico.getDireccion());
        System.out.println("===============================");
        
        // Obtener equipos médicos del centro
        List<EquipoMedico> equipos = equipoMedicoRepo.findByCentroMedico(centroMedico);
        
        // Obtener clientes del centro médico
        List<Cliente> todosClientes = clienteRepo.findAll();
        List<Cliente> clientes = new ArrayList<>();
        for (Cliente cliente : todosClientes) {
            if (cliente.getMiCentroMedico() != null && 
                cliente.getMiCentroMedico().getCodigo() == centroMedico.getCodigo()) {
                clientes.add(cliente);
            }
        }
        
        // Obtener solicitudes de los clientes del centro
        Set<Solicitud> solicitudesSet = new HashSet<>();
        for (Cliente cliente : clientes) {
            List<Solicitud> solicitudesCliente = solicitudRepo.findAllByCliente(cliente);
            solicitudesSet.addAll(solicitudesCliente);
        }
        List<Solicitud> solicitudes = new ArrayList<>(solicitudesSet);
        
        // Obtener citas relacionadas con las solicitudes
        Set<Cita> citasSet = new HashSet<>();
        for (Solicitud solicitud : solicitudes) {
            List<Cita> citasList = citaRepo.findAllBySolicitud(solicitud);
            citasSet.addAll(citasList);
        }
        List<Cita> citas = new ArrayList<>(citasSet);
        
        // Obtener citas pendientes específicamente
        List<Cita> citasPendientes = new ArrayList<>();
        for (Cita cita : citas) {
            if ("Pendiente".equals(cita.getEstado())) {
                citasPendientes.add(cita);
            }
        }
        
        // Obtener reportes relacionados con los equipos del centro
        Set<Reporte> reportesSet = new HashSet<>();
        for (EquipoMedico equipo : equipos) {
            List<Reporte> reportesEquipo = reporteRepo.findByEquipoMedicoOrderByFechaDesc(equipo);
            reportesSet.addAll(reportesEquipo);
        }
        List<Reporte> reportes = new ArrayList<>(reportesSet);
        
        // Agregar atributos al modelo
        model.addAttribute("centroMedico", centroMedico);
        model.addAttribute("equipos", equipos);
        model.addAttribute("clientes", clientes);
        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute("citas", citas);
        model.addAttribute("citasPendientes", citasPendientes);
        model.addAttribute("reportes", reportes);
        model.addAttribute("usuario", obtenerUsuarioSeguro());
        
        // Agregar configuración de Google Maps
        model.addAttribute("googleMapsApiKey", googleMapsApiKey != null ? googleMapsApiKey : "");
        model.addAttribute("useOpenStreetMapOnly", googleMapsApiKey == null || googleMapsApiKey.trim().isEmpty());
        
        return "dashboard/usuario/vistaExtendidaCentroMedico";
    }
    
    private String validarEliminacionCentroMedico(CentroMedico centroMedico) {
        // Verificar equipos médicos
        List<EquipoMedico> equipos = equipoMedicoRepo.findByCentroMedico(centroMedico);
        if (!equipos.isEmpty()) {
            return "No se puede eliminar el centro médico porque tiene " + equipos.size() + 
                   " equipo(s) médico(s) asociado(s). Elimine primero los equipos médicos.";
        }
        
        // Verificar clientes asociados
        List<Cliente> clientes = clienteRepo.findAll().stream()
                .filter(cliente -> cliente.getMiCentroMedico() != null && 
                                 cliente.getMiCentroMedico().getCodigo() == centroMedico.getCodigo())
                .toList();
        
        if (!clientes.isEmpty()) {
            return "No se puede eliminar el centro médico porque tiene " + clientes.size() + 
                   " cliente(s) asociado(s). Reasigne los clientes a otro centro médico primero.";
        }
        
        // Verificar solicitudes relacionadas (a través de clientes)
        Set<Solicitud> solicitudesSet = new HashSet<>();
        for (Cliente cliente : clienteRepo.findAll()) {
            if (cliente.getMiCentroMedico() != null && 
                cliente.getMiCentroMedico().getCodigo() == centroMedico.getCodigo()) {
                List<Solicitud> solicitudesCliente = solicitudRepo.findAllByCliente(cliente);
                solicitudesSet.addAll(solicitudesCliente);
            }
        }
        
        if (!solicitudesSet.isEmpty()) {
            return "No se puede eliminar el centro médico porque tiene solicitudes asociadas. " +
                   "Elimine las solicitudes relacionadas primero.";
        }
        
        // Verificar citas relacionadas (a través de solicitudes)
        Set<Cita> citasSet = new HashSet<>();
        for (Solicitud solicitud : solicitudesSet) {
            List<Cita> citasList = citaRepo.findAllBySolicitud(solicitud);
            citasSet.addAll(citasList);
        }
        
        if (!citasSet.isEmpty()) {
            return "No se puede eliminar el centro médico porque tiene citas asociadas. " +
                   "Elimine las citas relacionadas primero.";
        }
        
        // Verificar reportes relacionados (a través de equipos)
        Set<Reporte> reportesSet = new HashSet<>();
        for (EquipoMedico equipo : equipos) {
            List<Reporte> reportesEquipo = reporteRepo.findByEquipoMedicoOrderByFechaDesc(equipo);
            reportesSet.addAll(reportesEquipo);
        }
        
        if (!reportesSet.isEmpty()) {
            return "No se puede eliminar el centro médico porque tiene reportes asociados. " +
                   "Elimine los reportes relacionados primero.";
        }
        
        return null; // No hay restricciones, se puede eliminar
    }
    
    private Usuario obtenerUsuarioSeguro() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                String username = auth.getName();
                return clienteRepo.findAll().stream()
                        .filter(u -> u.getUsername().equals(username))
                        .findFirst()
                        .orElse(null);
            }
            return null;
        } catch (Exception e) {
            System.out.println("Error obteniendo usuario: " + e.getMessage());
            return null;
        }
    }

} 