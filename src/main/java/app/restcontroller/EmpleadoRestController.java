package app.restcontroller;

import app.entidades.Usuario;
import app.repo.UsuarioRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/empleados")
public class EmpleadoRestController {
    
    @Autowired
    private UsuarioRepo usuarioRepo;
    
    @GetMapping("")
    public ResponseEntity<Map<String, Object>> listarEmpleados(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "codigoUsuario") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "rol", required = false) String rol,
            @RequestParam(value = "ubicacion", required = false) String ubicacion) {
        
        Sort sortObj = Sort.by(sort);
        sortObj = "desc".equalsIgnoreCase(dir) ? sortObj.descending() : sortObj.ascending();
        
        Specification<Usuario> spec = Specification.where(null);
        
        // Excluir clientes
        spec = spec.and((root, q, cb) -> cb.notEqual(root.get("rol"), "Cliente"));
        
        // Búsqueda por texto
        if (search != null && !search.trim().isEmpty()) {
            String term = search.trim().toLowerCase();
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nombre")), "%" + term + "%"),
                    cb.like(cb.lower(root.get("cedula")), "%" + term + "%"),
                    cb.like(cb.lower(root.get("email")), "%" + term + "%"),
                    cb.like(cb.lower(root.get("rol")), "%" + term + "%")
            ));
        }
        
        // Filtro por rol
        if (rol != null && !rol.isEmpty()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("rol"), rol));
        }
        
        // Filtro por ubicación (dirección)
        if (ubicacion != null && !ubicacion.isEmpty()) {
            spec = spec.and((root, q, cb) -> 
                cb.like(cb.lower(root.get("direccion")), "%" + ubicacion.toLowerCase() + "%"));
        }
        
        Page<Usuario> pageData = usuarioRepo.findAll(spec, PageRequest.of(page, size, sortObj));
        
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
}