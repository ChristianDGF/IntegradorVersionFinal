package app.controller;

import app.entidades.*;
import app.repo.CitaRepo;
import app.repo.SolicitudRepo;
import app.repo.UsuarioRepo;
import app.repo.VerificacionRepo;
import app.servicios.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Controller
@RequestMapping("/clt")
public class ClienteController {


    @Autowired
    private EmailService emailService;

    @Autowired
    private CitaRepo citaRepo;

    @Autowired
    private SolicitudRepo solicitudRepo;

    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private VerificacionRepo verificacionRepo;

    @GetMapping
    public String listarSolicitudesCliente(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            Model model
    ) {

        Cliente cliente = (Cliente) obtenerUsuarioActual();

        if(!cliente.isVerificado())
        {
            return "redirect:/clt/verificacion";
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "fechaCreacion"));
        Page<Solicitud> solicitudesPage = solicitudRepo.findByCliente(cliente, pageable);

        // Mapear: codigoSolicitud -> próxima cita (>= ahora, la más cercana)
        Map<Integer, Cita> proximasCitas = new HashMap<>();
        LocalDateTime ahora = LocalDateTime.now();

        for (Solicitud s : solicitudesPage.getContent()) {
            Cita proxima = citaRepo.findTopBySolicitudAndFechaGreaterThanEqualOrderByFechaAsc(s, ahora);
            if (proxima != null) {
                proximasCitas.put(s.getCodigoSolicitud(), proxima);
            }
        }

        model.addAttribute("solicitudesPage", solicitudesPage);
        model.addAttribute("proximasCitas", proximasCitas);
        model.addAttribute("cliente", cliente);
        return "cliente/Cdashboard"; // ajusta si tu plantilla tiene otro nombre
    }


    // 2) Crear nueva solicitud (desde el modal)
    @PostMapping("/solicitudes")
    public String crearSolicitud(@ModelAttribute Solicitud nueva, RedirectAttributes ra) {

        Cliente cliente = (Cliente) obtenerUsuarioActual();

        nueva.setCliente(cliente);
        if (nueva.getFechaCreacion() == null) {
            nueva.setFechaCreacion(LocalDateTime.now());
        }
        if (nueva.getEstado() == null || nueva.getEstado().isBlank()) {
            nueva.setEstado("Pendiente");
        }

        solicitudRepo.save(nueva);
        emailService.enviarSolicitud(nueva);
        ra.addFlashAttribute("ok", "Solicitud creada con éxito.");
        return "redirect:/clt";
    }

    @PostMapping("/citas/{codigoCita}/aceptar")
    public String aceptarCita(@PathVariable Integer codigoCita, RedirectAttributes ra) {

        Cliente cliente = (Cliente) obtenerUsuarioActual();

        Cita cita = citaRepo.findById(codigoCita)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));

        // Validar pertenencia de la cita al cliente autenticado
        if (cita.getSolicitud() == null || cita.getSolicitud().getCliente() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cita sin solicitud o cliente asociado");
        }

        var owner = cita.getSolicitud().getCliente();

        // Compara por código de usuario si existe; si no, compara por instancia
        boolean mismoCliente = false;

        try {
            // Si ambas entidades tienen codigoUsuario, compara por ese campo
            var codOwner = owner.getCodigoUsuario();
            var codCliente = cliente.getCodigoUsuario();
            if (codOwner != null && codCliente != null) {
                mismoCliente = Objects.equals(codOwner, codCliente);
            }
        } catch (Exception ignored) { /* continúa con equals */ }

        if (!mismoCliente) {
            // fallback: comparar por equals (por si está sobrescrito) o referencia
            mismoCliente = owner.equals(cliente) || owner == cliente;
        }

        if (!mismoCliente) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No autorizado para aceptar esta cita");
        }

        emailService.enviarConfirmacion(cliente,cita);
        // Marca como aceptada (ajusta según tu modelo: estado / flag booleano)
        cita.setEstado("Aceptada");
        citaRepo.save(cita);

        ra.addFlashAttribute("ok", "Cita aceptada correctamente.");
        return "redirect:/clt";
    }

    @GetMapping("/perfil")
    public String mostrarPerfil(Model model) {
        try {
            Usuario usuarioActual = obtenerUsuarioActual();
            model.addAttribute("usuario", usuarioActual);
            return "cliente/perfil";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/auth/login";
        }
    }

    @GetMapping("/verificacion")
    public String verificacionPendiente() {
        return "cliente/verificacion";
    }

    @PostMapping("/verificacion/solicitar")
    public String solicitarVerificacion(RedirectAttributes ra) {

        Cliente cliente = (Cliente) obtenerUsuarioActual();

        if(!camposCompletos(cliente)) {
            ra.addFlashAttribute("info", "Debe llenar todos los campos del perfil antes de solicitar verificación.");
            return "redirect:/clt/verificacion";
        }

        if(verificacionRepo.existsByCliente(cliente)) {
            ra.addFlashAttribute("info", "Ya has enviado una solicitud de verificación. Por favor, espera a que un administrador la revise.");
            return "redirect:/clt/verificacion";
        }

        ClienteVerificacionSolicitud registro = new ClienteVerificacionSolicitud(cliente);

        String baseUrl = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .build()
                .toUriString();

        try {
            emailService.notificarAdminSolicitudVerificacion(cliente, baseUrl);
            ra.addFlashAttribute("ok", "Solicitud enviada. Un administrador validará tu cuenta pronto.");
            verificacionRepo.save(registro);

        } catch (Exception e) {
            ra.addFlashAttribute("error", "No pudimos enviar la solicitud. Intenta más tarde.");
        }
        
        return "redirect:/clt/verificacion";
    }


    private Usuario obtenerUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null) {
            throw new RuntimeException("No hay autenticación activa");
        }

        // Verificar si el principal es un Usuario o un String
        if (auth.getPrincipal() instanceof Usuario) {
            return (Usuario) auth.getPrincipal();
        } else {
            // Si es un String (username), buscar el usuario en la base de datos
            String username = auth.getName();
            return usuarioRepo.findByUsername(username)
                    .orElseGet(() -> usuarioRepo.findByEmail(username)
                            .orElseThrow(() -> new RuntimeException("Usuario no encontrado: " + username)));
        }
    }
    
    private boolean camposCompletos(Cliente cliente) {
        return cliente.getNombre() != null && !cliente.getNombre().isBlank()
                && cliente.getEmail() != null && !cliente.getEmail().isBlank()
                && cliente.getTelefono() != null && !cliente.getTelefono().isBlank()
                && cliente.getDireccion() != null && !cliente.getDireccion().isBlank()
                && cliente.getCedula() != null && !cliente.getCedula().isBlank()
                && cliente.getUsername() != null && !cliente.getUsername().isBlank();
    }


}
