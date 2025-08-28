package app.restcontroller;

import app.entidades.Solicitud;
import app.repo.SolicitudRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudRestController {
    
    @Autowired
    private SolicitudRepo solicitudRepo;
    
    @GetMapping("")
    public ResponseEntity<Map<String, Object>> listarSolicitudes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "codigoSolicitud") String sort,
            @RequestParam(defaultValue = "desc") String dir,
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
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("descripcion")), "%" + term + "%"),
                    cb.like(cb.lower(root.get("codigoSolicitud").as(String.class)), "%" + term + "%"),
                    cb.like(cb.lower(root.join("cliente").join("miCentroMedico").get("nombre")), "%" + term + "%")
            ));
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
            spec = spec.and((root, q, cb) -> 
                cb.equal(root.join("cliente").join("miCentroMedico").get("codigoCentroMedico"), centroId));
        }
        
        // Filtro por rango de fechas
        if (fechaDesde != null && !fechaDesde.isEmpty()) {
            LocalDateTime fechaInicio = LocalDate.parse(fechaDesde).atStartOfDay();
            spec = spec.and((root, q, cb) -> 
                cb.greaterThanOrEqualTo(root.get("fechaCreacion"), fechaInicio));
        }
        
        if (fechaHasta != null && !fechaHasta.isEmpty()) {
            LocalDateTime fechaFin = LocalDate.parse(fechaHasta).atTime(LocalTime.MAX);
            spec = spec.and((root, q, cb) -> 
                cb.lessThanOrEqualTo(root.get("fechaCreacion"), fechaFin));
        }
        
        Page<Solicitud> pageData = solicitudRepo.findAll(spec, PageRequest.of(page, size, sortObj));
        
        Map<String, Object> body = new HashMap<>();
        body.put("content", pageData.getContent());
        
        Map<String, Object> meta = new HashMap<>();
        meta.put("page", pageData.getNumber());
        meta.put("size", pageData.getSize());
        meta.put("totalElements", pageData.getTotalElements());
        meta.put("totalPages", pageData.getTotalPages());
        meta.put("first", pageData.isFirst());
        meta.put("last", pageData.isLast());
        meta.put("sort", sort);
        meta.put("dir", dir);
        body.put("page", meta);
        
        return ResponseEntity.ok(body);
    }
    
    // Endpoint para obtener el ID del centro médico de una solicitud
    @GetMapping("/{solicitudId}/centro-medico-id")
    public ResponseEntity<Map<String, Object>> obtenerCentroMedicoId(@PathVariable Integer solicitudId) {
        try {
            Solicitud solicitud = solicitudRepo.findById(solicitudId)
                    .orElseThrow(() -> new RuntimeException("Solicitud no encontrada"));
            
            Map<String, Object> response = new HashMap<>();
            
            if (solicitud.getCliente() != null && solicitud.getCliente().getMiCentroMedico() != null) {
                response.put("centroMedicoId", solicitud.getCliente().getMiCentroMedico().getCodigoCentroMedico());
                response.put("centroMedicoNombre", solicitud.getCliente().getMiCentroMedico().getNombre());
                response.put("status", "success");
            } else {
                response.put("error", "No se pudo obtener el centro médico de la solicitud");
                response.put("centroMedicoId", 0);
                response.put("status", "error");
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Error al obtener centro médico: " + e.getMessage());
            errorResponse.put("centroMedicoId", 0);
            errorResponse.put("status", "error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
}