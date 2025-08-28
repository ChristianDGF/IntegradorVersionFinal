package app.restcontroller;

import app.repo.UsuarioRepo;
import app.servicios.UsuarioService;
import app.repo.ClienteRepo;
import app.entidades.Cliente;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/clientes")
public class UsuarioRestController {
    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ClienteRepo clienteRepo;

    @GetMapping("")
    public ResponseEntity<Map<String, Object>> listarClientes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "codigoUsuario") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "verificado", required = false) Boolean verificado,
            @RequestParam(value = "centro", required = false) Integer centroId) {

        Sort sortObj = Sort.by(sort);
        sortObj = "desc".equalsIgnoreCase(dir) ? sortObj.descending() : sortObj.ascending();

        Specification<Cliente> spec = Specification.where(null);
        if (search != null && !search.trim().isEmpty()) {
            String term = search.trim().toLowerCase();
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("nombre")), "%" + term + "%"),
                    cb.like(cb.lower(root.get("cedula")), "%" + term + "%")
            ));
        }
        if (verificado != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("Verificado"), verificado));
        }
        if (centroId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.join("miCentroMedico").get("codigoCentroMedico"), centroId));
        }

        Page<Cliente> pageData = clienteRepo.findAll(spec, PageRequest.of(page, size, sortObj));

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

    @GetMapping("/buscar")
    public ResponseEntity<Map<String, Object>> buscarClientes(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        // Limitar el tamaño máximo a 10 como se solicita
        size = Math.min(size, 10);

        Sort sortObj = Sort.by("nombre").ascending();
        Specification<Cliente> spec = Specification.where(null);
        
        // Búsqueda por texto en nombre, cédula y nombre del centro médico
        if (query != null && !query.trim().isEmpty()) {
            String term = query.trim().toLowerCase();
            spec = spec.and((root, q, cb) -> {
                var nombrePredicate = cb.like(cb.lower(root.get("nombre")), "%" + term + "%");
                var cedulaPredicate = cb.like(cb.lower(root.get("cedula")), "%" + term + "%");
                
                // Búsqueda por nombre del centro médico (usando LEFT JOIN para incluir clientes sin centro)
                var centroJoin = root.join("miCentroMedico", jakarta.persistence.criteria.JoinType.LEFT);
                var centroPredicate = cb.and(
                    cb.isNotNull(centroJoin.get("nombre")),
                    cb.like(cb.lower(centroJoin.get("nombre")), "%" + term + "%")
                );
                
                return cb.or(nombrePredicate, cedulaPredicate, centroPredicate);
            });
        }

        Page<Cliente> pageData = clienteRepo.findAll(spec, PageRequest.of(page, size, sortObj));

        Map<String, Object> response = new HashMap<>();
        response.put("content", pageData.getContent());
        response.put("number", pageData.getNumber());
        response.put("size", pageData.getSize());
        response.put("totalElements", pageData.getTotalElements());
        response.put("totalPages", pageData.getTotalPages());
        response.put("first", pageData.isFirst());
        response.put("last", pageData.isLast());

        return ResponseEntity.ok(response);
    }
}
