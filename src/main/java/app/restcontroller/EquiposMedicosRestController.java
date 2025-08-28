package app.restcontroller;

import app.entidades.*;
import app.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
public class EquiposMedicosRestController {

    @Autowired
    private EquipoMedicoRepo equipoRepo;

    @Autowired
    private CentroMedicoRepo centroRepo;

    @Autowired
    private ReporteRepo reporteRepo;

    @Autowired
    private SolicitudRepo solicitudRepo;

    @Autowired
    private TipoEquipoMedicoRepo tipoEquipoMedicoRepo;

    // --- CREAR ASÍNCRONO ---
    @PostMapping("/centros/{centroId}/equipos/crear")
    @Transactional
    public @ResponseBody ResponseEntity<?> crearEquipoAsync(
            @PathVariable int centroId,
            @ModelAttribute EquipoMedico nuevoEquipo,
            @RequestParam(required = false) Integer tipoEquipoMedicoId) {

        if (equipoRepo.existsByServiceCode(nuevoEquipo.getServiceCode())) {
            return ResponseEntity
                    .badRequest()
                    .body("Ya existe un equipo con ese Service Code.");
        }
        Optional<CentroMedico> centroOpt = centroRepo.findById(centroId);
        if (centroOpt.isEmpty()) {
            return ResponseEntity
                    .badRequest()
                    .body("Centro médico no encontrado.");
        }

        // Handle TipoEquipoMedico
        if (tipoEquipoMedicoId != null) {
            Optional<TipoEquipoMedico> tipoOpt = tipoEquipoMedicoRepo.findById(tipoEquipoMedicoId);
            if (tipoOpt.isPresent()) {
                nuevoEquipo.setTipo(tipoOpt.get());
            }
        }

        nuevoEquipo.setCentroMedico(centroOpt.get());
        EquipoMedico guardado = equipoRepo.save(nuevoEquipo);
        return ResponseEntity.ok(guardado);
    }

    // --- EDITAR ASÍNCRONO ---
    @PostMapping("/centros/{centroId}/equipos/editar/{id}")
    @Transactional
    public @ResponseBody ResponseEntity<?> editarEquipoAsync(
            @PathVariable int centroId,
            @PathVariable long id,
            @ModelAttribute EquipoMedico datos,
            @RequestParam(required = false) Integer tipoEquipoMedicoId) {

        EquipoMedico equipo = equipoRepo.findById(id);
        if (equipo == null) {
            return ResponseEntity.badRequest().body("Equipo no encontrado.");
        }

        // Update fields
        equipo.setServiceCode(datos.getServiceCode());
        equipo.setModelo(datos.getModelo());
        equipo.setNoSerie(datos.getNoSerie());
        equipo.setAnoDeFabricacion(datos.getAnoDeFabricacion());
        equipo.setContrasenaDisp(datos.getContrasenaDisp());
        equipo.setInformacionAdiciona(datos.getInformacionAdiciona());

        // Handle TipoEquipoMedico
        if (tipoEquipoMedicoId != null) {
            Optional<TipoEquipoMedico> tipoOpt = tipoEquipoMedicoRepo.findById(tipoEquipoMedicoId);
            if (tipoOpt.isPresent()) {
                equipo.setTipo(tipoOpt.get());
            }
        }

        EquipoMedico actualizado = equipoRepo.save(equipo);
        return ResponseEntity.ok(actualizado);
    }

    // --- ELIMINAR ASÍNCRONO ---
    @DeleteMapping("/centros/{centroId}/equipos/eliminar/{id}")
    @Transactional
    public @ResponseBody ResponseEntity<?> eliminarEquipoAsync(
            @PathVariable int centroId,
            @PathVariable long id) {

        EquipoMedico equipo = equipoRepo.findById(id);
        if (equipo == null) {
            return ResponseEntity.badRequest().body("Equipo no encontrado.");
        }

        // Check if equipment has related reports or requests
        if (reporteRepo.existsByEquipoMedico(equipo)) {
            return ResponseEntity.badRequest().body("No se puede eliminar el equipo porque tiene reportes asociados.");
        }

        if (solicitudRepo.existsByMisEquiposContaining(equipo)) {
            return ResponseEntity.badRequest().body("No se puede eliminar el equipo porque está incluido en solicitudes.");
        }

        equipoRepo.delete(equipo);
        return ResponseEntity.ok().body("Equipo eliminado exitosamente.");
    }


    @GetMapping("/centros/{centroId}/equipos/generar-servicecode")
    @ResponseBody
    public String generarServiceCode(
            @PathVariable int centroId,
            @RequestParam String tipo) {

        CentroMedico centro = centroRepo.findById(centroId)
                .orElseThrow(() -> new IllegalArgumentException("Centro médico no encontrado"));

        TipoEquipoMedico tipoEquipoMedico = tipoEquipoMedicoRepo.findByNombreContainingIgnoreCase(tipo);
        String prefCentro = centro.getNombre().substring(0, 3).toUpperCase();
        String prefTipo = tipo.substring(0, 3).toUpperCase();

        long count = equipoRepo.countByCentroMedicoAndTipo(centro, tipoEquipoMedico) + 1;

        String numeracion = String.format("%04d", count);

        return prefCentro + "-" + prefTipo + "-" + numeracion;
    }

    // Endpoint to get equipos by centro médico
    @GetMapping("/api/centros/{centroId}/equipos")
    @ResponseBody
    public ResponseEntity<List<EquipoMedico>> obtenerEquiposPorCentro(@PathVariable int centroId) {
        Optional<CentroMedico> centroOpt = centroRepo.findById(centroId);
        if (centroOpt.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        CentroMedico centro = centroOpt.get();
        List<EquipoMedico> equipos = equipoRepo.findByCentroMedico(centro);
        
        return ResponseEntity.ok(equipos);
    }

    // New endpoint for searching TipoEquipoMedico
    @GetMapping("/api/tipos-equipo-medico/buscar")
    @ResponseBody
    public ResponseEntity<List<TipoEquipoMedico>> buscarTiposEquipoMedico(
            @RequestParam(required = false) String query) {
        List<TipoEquipoMedico> tipos;
        if (query != null && !query.trim().isEmpty()) {
            tipos = tipoEquipoMedicoRepo.findAllByNombreContainingIgnoreCase(query);
        } else {
            tipos = tipoEquipoMedicoRepo.findAll();
        }
        return ResponseEntity.ok(tipos);
    }
    
    // New endpoint to get available types for a specific centro
    @GetMapping("/api/centros/{centroId}/tipos-equipo-disponibles")
    @ResponseBody
    public ResponseEntity<List<TipoEquipoMedico>> obtenerTiposDisponiblesEnCentro(
            @PathVariable int centroId,
            @RequestParam(required = false) String query) {
        
        Optional<CentroMedico> centroOpt = centroRepo.findById(centroId);
        if (centroOpt.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        CentroMedico centro = centroOpt.get();
        
        // Get all equipment for this centro
        List<EquipoMedico> equipos = equipoRepo.findByCentroMedico(centro);
        
        // Extract distinct types
        List<TipoEquipoMedico> tiposDisponibles = equipos.stream()
                .map(EquipoMedico::getTipo)
                .distinct()
                .filter(tipo -> query == null || query.trim().isEmpty() || 
                        tipo.getNombre().toLowerCase().contains(query.toLowerCase()))
                .sorted((t1, t2) -> t1.getNombre().compareToIgnoreCase(t2.getNombre()))
                .collect(java.util.stream.Collectors.toList());
        
        return ResponseEntity.ok(tiposDisponibles);
    }

    @PostMapping("/api/tipos-equipo-medico/crear")
    @ResponseBody
    public ResponseEntity<?> crearTipoEquipoMedico(@RequestBody TipoEquipoMedico nuevoTipo) {
        try {
            // Validate input
            if (nuevoTipo.getNombre() == null || nuevoTipo.getNombre().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El nombre del tipo es requerido");
            }

            // Check if a tipo with the same name already exists
            TipoEquipoMedico existingTipos = tipoEquipoMedicoRepo.findByNombreContainingIgnoreCase(nuevoTipo.getNombre());
            if (existingTipos != null) {
                return ResponseEntity.badRequest().body("Ya existe un tipo de equipo el nombre" + nuevoTipo.getNombre());
            }

            // Save the new tipo
            TipoEquipoMedico savedTipo = tipoEquipoMedicoRepo.save(nuevoTipo);
            return ResponseEntity.ok(savedTipo);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error al crear el tipo de equipo: " + e.getMessage());
        }
    }

    @PutMapping("/api/tipos-equipo-medico/editar/{id}")
    @ResponseBody
    public ResponseEntity<?> editarTipoEquipoMedico(@RequestBody TipoEquipoMedico tipoActualizado, @PathVariable Integer id) {
        try {
            // Validate input
            if (tipoActualizado.getNombre() == null || tipoActualizado.getNombre().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El nombre del tipo es requerido");
            }

            // Check if the tipo exists
            Optional<TipoEquipoMedico> tipoExistente = tipoEquipoMedicoRepo.findById(id);
            if (tipoExistente.isEmpty()) {
                return ResponseEntity.badRequest().body("Tipo de equipo no encontrado");
            }

            // Check if another tipo with the same name already exists (excluding current one)
            List<TipoEquipoMedico> tiposConMismoNombre = tipoEquipoMedicoRepo.findAllByNombreContainingIgnoreCase(tipoActualizado.getNombre());
            boolean nombreDuplicado = tiposConMismoNombre.stream()
                    .anyMatch(tipo -> !tipo.getId().equals(id) && tipo.getNombre().equalsIgnoreCase(tipoActualizado.getNombre()));

            if (nombreDuplicado) {
                return ResponseEntity.badRequest().body("Ya existe otro tipo de equipo con el nombre: " + tipoActualizado.getNombre());
            }

            // Update the existing tipo
            TipoEquipoMedico tipo = tipoExistente.get();
            tipo.setNombre(tipoActualizado.getNombre());

            // Save the updated tipo
            TipoEquipoMedico savedTipo = tipoEquipoMedicoRepo.save(tipo);
            return ResponseEntity.ok(savedTipo);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error al actualizar el tipo de equipo: " + e.getMessage());
        }
    }

    @DeleteMapping("/api/tipos-equipo-medico/eliminar/{id}")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> eliminarTipoEquipoMedico(@PathVariable Integer id) {
        Optional<TipoEquipoMedico> tipoOpt = tipoEquipoMedicoRepo.findById(id);
        if (tipoOpt.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("Tipo de equipo no encontrado");
        }

        TipoEquipoMedico tipo = tipoOpt.get();

        // Check if there are any equipos using this tipo
        if (equipoRepo.existsByTipo(tipo)) {
            return ResponseEntity.badRequest()
                    .body("No se puede eliminar el tipo de equipo porque existen equipos asociados");
        }

        tipoEquipoMedicoRepo.delete(tipo);
        return ResponseEntity.ok("Tipo de equipo eliminado exitosamente");
    }
}