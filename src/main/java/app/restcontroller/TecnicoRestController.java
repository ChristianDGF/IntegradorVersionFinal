package app.restcontroller;

import app.entidades.Cita;
import app.entidades.Usuario;
import app.repo.CitaRepo;
import app.repo.UsuarioRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/tecnico")
public class TecnicoRestController {

    @Autowired
    private CitaRepo citaRepo;
    
    @Autowired
    private UsuarioRepo usuarioRepo;

    @PostMapping("/cita/{id}/iniciar")
    public ResponseEntity<Map<String, Object>> iniciarCita(@PathVariable Integer id, Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Verificar que el usuario es un técnico
            Usuario user = (Usuario) authentication.getPrincipal();
            Usuario tecnico = usuarioRepo.findByUsername(user.getUsername())
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
            
            if (tecnico == null || !tecnico.getRol().equals("TECNICO")) {
                response.put("success", false);
                response.put("message", "Usuario no autorizado");
                return ResponseEntity.status(403).body(response);
            }
            
            // Buscar la cita
            Optional<Cita> citaOpt = citaRepo.findById(id);
            if (!citaOpt.isPresent()) {
                response.put("success", false);
                response.put("message", "Cita no encontrada");
                return ResponseEntity.status(404).body(response);
            }
            
            Cita cita = citaOpt.get();
            
            // Verificar que la cita pertenece al técnico
            if (!cita.getTecnico().getCodigoUsuario().equals(tecnico.getCodigoUsuario())) {
                response.put("success", false);
                response.put("message", "Esta cita no te está asignada");
                return ResponseEntity.status(403).body(response);
            }
            
            // Verificar que la cita está en estado PENDIENTE
            if (!cita.getEstado().equals("PENDIENTE")) {
                response.put("success", false);
                response.put("message", "La cita no está en estado pendiente");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Actualizar el estado de la cita
            cita.setEstado("En Progreso");
            citaRepo.save(cita);
            
            response.put("success", true);
            response.put("message", "Cita iniciada correctamente");
            response.put("citaId", cita.getCodigoCita());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error al iniciar la cita: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @GetMapping("/buscar")
    public ResponseEntity<Map<String, Object>> buscarEnSistema(
            @RequestParam("q") String termino, 
            Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Verificar que el usuario es un técnico
            String username = authentication.getName();
            Usuario tecnico = usuarioRepo.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
            
            if (tecnico == null || !tecnico.getRol().equals("TECNICO")) {
                response.put("success", false);
                response.put("message", "Usuario no autorizado");
                return ResponseEntity.status(403).body(response);
            }
            
            // Aquí implementarías la lógica de búsqueda
            // Por ahora, retornamos un placeholder
            response.put("success", true);
            response.put("termino", termino);
            response.put("resultados", new Object[]{});
            response.put("message", "Funcionalidad de búsqueda en desarrollo");
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error en la búsqueda: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}