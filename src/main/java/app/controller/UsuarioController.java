package app.controller;

import app.entidades.Cliente;
import app.entidades.Cita;
import app.entidades.EquipoMedico;
import app.entidades.Reporte;
import app.entidades.Solicitud;
import app.entidades.Usuario;
import app.repo.CentroMedicoRepo;
import app.repo.CitaRepo;
import app.repo.ClienteRepo;
import app.repo.ReporteRepo;
import app.repo.SolicitudRepo;
import app.repo.UsuarioRepo;
import app.servicios.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class UsuarioController {
    @Autowired
    private ClienteRepo misClientes;

    @Autowired
    private CentroMedicoRepo misCentros;

    @Autowired
    private UsuarioRepo misUsuarios;

    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private SolicitudRepo solicitudRepo;

    @Autowired
    private CitaRepo citaRepo;

    @Autowired
    private ReporteRepo reporteRepo;

    @Autowired
    private EmailService emailService;

    @GetMapping("/clientes")
    public String listarClientes(Model model,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "10") int size,
                                 @RequestParam(defaultValue = "codigoUsuario") String sort,
                                 @RequestParam(defaultValue = "desc") String dir,
                                 @RequestParam(value = "ajax", required = false) Boolean ajax,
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
                    cb.like(cb.lower(root.get("cedula")), "%" + term + "%"),
                    cb.like(cb.lower(root.get("email")), "%" + term + "%")
            ));
        }
        if (verificado != null) {
            // Cliente field is 'Verificado' (capitalized)
            spec = spec.and((root, q, cb) -> cb.equal(root.get("Verificado"), verificado));
        }
        if (centroId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.join("miCentroMedico").get("codigoCentroMedico"), centroId));
        }

        Page<Cliente> pageData = misClientes.findAll(spec, PageRequest.of(page, size, sortObj));
        model.addAttribute("page", pageData);
        model.addAttribute("clientes", pageData.getContent());
        model.addAttribute("nuevoCliente", new Cliente());
        model.addAttribute("centrosMedicos", misCentros.findAll());
        model.addAttribute("usuario", obtenerUsuarioSeguro());
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("size", size);
        model.addAttribute("search", search);
        model.addAttribute("verificado", verificado);
        model.addAttribute("centro", centroId);
        if (Boolean.TRUE.equals(ajax)) {
            return "dashboard/usuario/vistaCliente :: clientesTable";
        }
        return "dashboard/usuario/vistaCliente";
    }

    @PostMapping("/cliente/crear")
    @ResponseBody
    public ResponseEntity<?> crearCliente(@ModelAttribute Cliente nuevoCliente) {
        if (misUsuarios.existsByEmail(nuevoCliente.getEmail())) {
            return ResponseEntity.badRequest().body("El correo ya está en uso.");
        }
        if (misUsuarios.existsByCedula(nuevoCliente.getCedula())) {
            return ResponseEntity.badRequest().body("La cédula ya está registrada.");
        }
        if (misUsuarios.existsByTelefono(nuevoCliente.getTelefono())) {
            return ResponseEntity.badRequest().body("El teléfono ya está registrado.");
        }

        emailService.enviarUsuario(nuevoCliente.getEmail(),nuevoCliente.getNombre(),nuevoCliente.getPassword());
        nuevoCliente.setPassword(passwordEncoder.encode(nuevoCliente.getPassword()));
        nuevoCliente.setVerificado(false);
        nuevoCliente.setRol("Cliente");
        nuevoCliente.setActivo(true);

        Usuario guardado = misClientes.save(nuevoCliente);
        return ResponseEntity.ok(guardado);
    }

    @DeleteMapping("/cliente/eliminar/{id}")
    @ResponseBody
    public ResponseEntity<?> eliminar(@PathVariable int id) {
        try {
            misClientes.deleteById(id);
            return ResponseEntity.ok("Eliminado"); // ← TEXTO simple evita problemas
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error al eliminar");
        }
    }

    @PostMapping("/cliente/editar/{id}")
    @ResponseBody
    public ResponseEntity<?> editarCliente(@PathVariable int id, @ModelAttribute Cliente usuarioActualizado) {

        Cliente clienteExistente = misClientes.findById(id)
                .orElseThrow(() -> new RuntimeException("Cliente no encontrado"));

        // Validar cédula solo si la cambió
        if (!clienteExistente.getCedula().equals(usuarioActualizado.getCedula()) &&
                misUsuarios.existsByCedula(usuarioActualizado.getCedula())) {
            return ResponseEntity.badRequest().body("La cédula ya pertenece a otro usuario.");
        }

        // Validar teléfono solo si lo cambió
        if (!clienteExistente.getTelefono().equals(usuarioActualizado.getTelefono()) &&
                misUsuarios.existsByTelefono(usuarioActualizado.getTelefono())) {
            return ResponseEntity.badRequest().body("El teléfono ya pertenece a otro usuario.");
        }

        clienteExistente.setUsername(usuarioActualizado.getUsername());
        clienteExistente.setEmail(usuarioActualizado.getEmail());
        clienteExistente.setNombre(usuarioActualizado.getNombre());
        clienteExistente.setCedula(usuarioActualizado.getCedula());
        clienteExistente.setTelefono(usuarioActualizado.getTelefono());
        clienteExistente.setDireccion(usuarioActualizado.getDireccion());
        clienteExistente.setMiCentroMedico(usuarioActualizado.getMiCentroMedico());

        if(usuarioActualizado.getMiCentroMedico() != null) {
            clienteExistente.setVerificado(true);
        } else {
            clienteExistente.setVerificado(false);
        }

        if(usuarioActualizado.getPassword() != null && !usuarioActualizado.getPassword().isEmpty()) {
            clienteExistente.setPassword(passwordEncoder.encode(usuarioActualizado.getPassword()));
        }

        Usuario guardado = misClientes.save(clienteExistente);
        return ResponseEntity.ok(guardado);
    }



    @GetMapping("/empleados")
    public String listarEmpleados(@RequestParam(required = false) String success, 
                                  @RequestParam(required = false) String error,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  @RequestParam(defaultValue = "codigoUsuario") String sort,
                                  @RequestParam(defaultValue = "desc") String dir,
                                  @RequestParam(value = "ajax", required = false) Boolean ajax,
                                  @RequestParam(value = "search", required = false) String search,
                                  @RequestParam(value = "rol", required = false) String rol,
                                  @RequestParam(value = "ubicacion", required = false) String ubicacion,
                                  Model model) {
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

        Page<Usuario> pageData = misUsuarios.findAll(spec, PageRequest.of(page, size, sortObj));
        model.addAttribute("page", pageData);
        model.addAttribute("users", pageData.getContent());
        model.addAttribute("nuevoPersonal", new Usuario());
        model.addAttribute("usuario", obtenerUsuarioSeguro());
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("size", size);
        model.addAttribute("search", search);
        model.addAttribute("rol", rol);
        model.addAttribute("ubicacion", ubicacion);
        
        // Manejar mensajes de éxito
        if (success != null) {
            switch (success) {
                case "empleado-actualizado":
                    model.addAttribute("mensajeExito", "Empleado actualizado correctamente");
                    break;
                case "empleado-creado":
                    model.addAttribute("mensajeExito", "Empleado creado correctamente");
                    break;
                case "empleado-eliminado":
                    model.addAttribute("mensajeExito", "Empleado eliminado correctamente");
                    break;
            }
        }
        
        // Manejar mensajes de error
        if (error != null) {
            switch (error) {
                case "email-existe":
                    model.addAttribute("mensajeError", "El correo electrónico ya está en uso");
                    break;
                case "cedula-existe":
                    model.addAttribute("mensajeError", "La cédula ya está registrada");
                    break;
                case "telefono-existe":
                    model.addAttribute("mensajeError", "El teléfono ya está registrado");
                    break;
                case "empleado-con-citas":
                    model.addAttribute("mensajeError", "Empleado tiene citas asignadas y no puede ser eliminado");
                    break;
            }
        }
        
        if (Boolean.TRUE.equals(ajax)) {
            return "dashboard/usuario/vistaEmpleado :: empleadosTable";
        }
        return "dashboard/usuario/vistaEmpleado";
    }

    @PostMapping("/empleados/crear")
    public String crearTecnico(@ModelAttribute Usuario nuevoEmp) {
        // Validar que el email no exista
        if (misUsuarios.existsByEmail(nuevoEmp.getEmail())) {
            return "redirect:/empleados?error=email-existe";
        }
        
        // Validar que la cédula no exista
        if (misUsuarios.existsByCedula(nuevoEmp.getCedula())) {
            return "redirect:/empleados?error=cedula-existe";
        }
        
        // Validar que el teléfono no exista (si se proporcionó)
        if (nuevoEmp.getTelefono() != null && misUsuarios.existsByTelefono(nuevoEmp.getTelefono())) {
            return "redirect:/empleados?error=telefono-existe";
        }
        
        // Guardar la contraseña sin encriptar para enviar en el email
        String passwordSinEncriptar = nuevoEmp.getPassword();
        
        // Enviar email con credenciales antes de encriptar la contraseña
        emailService.enviarUsuario(nuevoEmp.getEmail(), nuevoEmp.getNombre(), passwordSinEncriptar);
        
        // Configurar propiedades importantes del empleado
        nuevoEmp.setPassword(passwordEncoder.encode(nuevoEmp.getPassword()));
        nuevoEmp.setActivo(true);  // ¡IMPORTANTE! Los empleados deben estar activos
        nuevoEmp.setTokenVerificacion(null); // Los empleados no necesitan verificación por email
        
        misUsuarios.save(nuevoEmp);
        return "redirect:/empleados?success=empleado-creado";
    }

    @PostMapping("/empleados/editar")
    public String editarEmpleado(@ModelAttribute Usuario empleadoActualizado) {
        Usuario empleadoExistente = misUsuarios.findById(empleadoActualizado.getCodigoUsuario())
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        // Validar email usando el método que excluye al usuario actual
        if (misUsuarios.existsByEmailAndCodigoUsuarioNot(empleadoActualizado.getEmail(), empleadoActualizado.getCodigoUsuario())) {
            return "redirect:/empleados?error=email-existe";
        }

        // Validar cédula usando el método que excluye al usuario actual
        if (misUsuarios.existsByCedulaAndCodigoUsuarioNot(empleadoActualizado.getCedula(), empleadoActualizado.getCodigoUsuario())) {
            return "redirect:/empleados?error=cedula-existe";
        }

        // Validar teléfono usando el método que excluye al usuario actual
        if (empleadoActualizado.getTelefono() != null && 
            misUsuarios.existsByTelefonoAndCodigoUsuarioNot(empleadoActualizado.getTelefono(), empleadoActualizado.getCodigoUsuario())) {
            return "redirect:/empleados?error=telefono-existe";
        }

        // Actualizar campos
        empleadoExistente.setUsername(empleadoActualizado.getUsername());
        empleadoExistente.setEmail(empleadoActualizado.getEmail());
        empleadoExistente.setNombre(empleadoActualizado.getNombre());
        empleadoExistente.setCedula(empleadoActualizado.getCedula());
        empleadoExistente.setTelefono(empleadoActualizado.getTelefono());
        empleadoExistente.setDireccion(empleadoActualizado.getDireccion());
        empleadoExistente.setRol(empleadoActualizado.getRol());

        // Solo actualizar contraseña si se proporcionó una nueva
        if (empleadoActualizado.getPassword() != null && !empleadoActualizado.getPassword().isEmpty()) {
            empleadoExistente.setPassword(passwordEncoder.encode(empleadoActualizado.getPassword()));
        }

        misUsuarios.save(empleadoExistente);
        return "redirect:/empleados?success=empleado-actualizado";
    }

    @GetMapping("/empleados/eliminar/{id}")
    public String eliminarEmpleado(@PathVariable Integer id) {
        Usuario empleado = misUsuarios.findById(id)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        if(citaRepo.existsByTecnico(empleado)) {
            return "redirect:/empleados?error=empleado-con-citas";
        }

        misUsuarios.delete(empleado);

        return "redirect:/empleados?success=empleado-eliminado";
    }

    @GetMapping("/cliente/visualizar/{id}")
    public String visualizarCliente(@PathVariable Integer id, Model model) {
        Cliente cliente = misClientes.findById(id)
                .orElseThrow(() -> new RuntimeException("Cliente no encontrado"));
        
        // Obtener solicitudes del cliente
        List<Solicitud> solicitudes = solicitudRepo.findAllByCliente(cliente);
        
        // Obtener citas del cliente
        List<Cita> citas = citaRepo.findByCliente(cliente);
        
        // Obtener citas pendientes específicamente
        List<Cita> citasPendientes = citaRepo.findByClienteAndEstado(cliente, "Pendiente");
        
        // Obtener equipos únicos relacionados con las solicitudes del cliente
        Set<EquipoMedico> equiposSet = new HashSet<>();
        for (Solicitud solicitud : solicitudes) {
            if (solicitud.getMisEquipos() != null) {
                equiposSet.addAll(solicitud.getMisEquipos());
            }
        }
        List<EquipoMedico> equipos = new ArrayList<>(equiposSet);
        
        // Agregar atributos al modelo
        model.addAttribute("cliente", cliente);
        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute("citas", citas);
        model.addAttribute("citasPendientes", citasPendientes);
        model.addAttribute("equipos", equipos);
        model.addAttribute("usuario", obtenerUsuarioSeguro());
        
        return "dashboard/usuario/vistaExtendidaCliente";
    }

    @GetMapping("/empleado/visualizar/{id}")
    public String visualizarEmpleado(@PathVariable Integer id, Model model) {
        Usuario empleado = misUsuarios.findById(id)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));
        List<Cita> citas = citaRepo.findByTecnico(empleado);

        // Obtener citas pendientes específicamente
        List<Cita> citasPendientes = citaRepo.findByTecnicoAndEstado(empleado, "Pendiente");

        // Obtener reportes del técnico a través de sus citas
        List<Reporte> reportes = new ArrayList<>();
        for (Cita cita : citas) {
            List<Reporte> reportesCita = reporteRepo.findAllByCita(cita);
            reportes.addAll(reportesCita);
        }

        // Obtener solicitudes relacionadas a través de las citas
        Set<Solicitud> solicitudesSet = new HashSet<>();
        for (Cita cita : citas) {
            if (cita.getSolicitud() != null) {
                solicitudesSet.add(cita.getSolicitud());
            }
        }
        List<Solicitud> solicitudes = new ArrayList<>(solicitudesSet);

        // Agregar atributos al modelo
        model.addAttribute("empleado", empleado);
        model.addAttribute("citas", citas);
        model.addAttribute("citasPendientes", citasPendientes);
        model.addAttribute("reportes", reportes);
        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute("usuario", obtenerUsuarioSeguro());
        
        return "dashboard/usuario/vistaExtendidaEmpleado";
    }

    @GetMapping("/perfil")
    public String mostrarPerfil(Model model) {
        try {
            Usuario usuarioActual = obtenerUsuarioActual();
            model.addAttribute("usuario", usuarioActual);
            return "dashboard/usuario/perfil";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/auth/login";
        }
    }

    @PostMapping("/perfil/actualizar")
    public String actualizarPerfil(@ModelAttribute Usuario usuarioForm, Model model) {
        Usuario usuarioActual = obtenerUsuarioActual();
        
        // Actualizar solo los campos permitidos (no password, username, rol)
        usuarioActual.setNombre(usuarioForm.getNombre());
        usuarioActual.setEmail(usuarioForm.getEmail());

        if(misUsuarios.existsByCedulaAndCodigoUsuarioNot(usuarioForm.getCedula(), usuarioActual.getCodigoUsuario())) {
            model.addAttribute("error", "La cédula ya está en uso por otro usuario");
            model.addAttribute("usuario", usuarioActual);
            if(usuarioActual.getRol().equalsIgnoreCase("Cliente")) { return "cliente/perfil" ;}
            return "dashboard/usuario/perfil";
        }

        if(misUsuarios.existsByTelefonoAndCodigoUsuarioNot(usuarioForm.getTelefono(), usuarioActual.getCodigoUsuario())) {
                model.addAttribute("error", "El teléfono ya está en uso por otro usuario");
                model.addAttribute("usuario", usuarioActual);
                if(usuarioActual.getRol().equalsIgnoreCase("Cliente")) { return "cliente/perfil" ;}
                return "dashboard/usuario/perfil";
        }

        usuarioActual.setCedula(usuarioForm.getCedula());
        usuarioActual.setTelefono(usuarioForm.getTelefono());
        usuarioActual.setDireccion(usuarioForm.getDireccion());
        usuarioActual.setUsername(usuarioForm.getUsername());
        
        misUsuarios.save(usuarioActual);
        
        model.addAttribute("mensaje", "Perfil actualizado correctamente");
        model.addAttribute("usuario", usuarioActual);

        if(usuarioActual.getRol().equalsIgnoreCase("Cliente")) { return "cliente/perfil" ;}

        return "dashboard/usuario/perfil";
    }

    @PostMapping("/perfil/cambiar-password")
    public String cambiarPassword(@RequestParam String currentPassword, 
                                  @RequestParam String newPassword,
                                  @RequestParam String confirmPassword,
                                  Model model) {
        Usuario usuarioActual = obtenerUsuarioActual();
        
        // Verificar que las contraseñas coincidan
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("errorPassword", "Las contraseñas no coinciden");
            model.addAttribute("usuario", usuarioActual);
            return "dashboard/usuario/perfil";
        }
        
        // Verificar la contraseña actual
        if (!passwordEncoder.matches(currentPassword, usuarioActual.getPassword())) {
            model.addAttribute("errorPassword", "La contraseña actual es incorrecta");
            model.addAttribute("usuario", usuarioActual);
            return "dashboard/usuario/perfil";
        }
        
        // Actualizar la contraseña
        usuarioActual.setPassword(passwordEncoder.encode(newPassword));
        misUsuarios.save(usuarioActual);
        
        model.addAttribute("mensajePassword", "Contraseña actualizada correctamente");
        model.addAttribute("usuario", usuarioActual);
        return "dashboard/usuario/perfil";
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
            return misUsuarios.findByUsername(username)
                    .orElseGet(() -> misUsuarios.findByEmail(username)
                            .orElseThrow(() -> new RuntimeException("Usuario no encontrado: " + username)));
        }
    }

    private Usuario obtenerUsuarioSeguro() {
        try {
            return obtenerUsuarioActual();
        } catch (Exception e) {
            // Si no se puede obtener el usuario, devolver un usuario por defecto
            Usuario usuarioInvitado = new Usuario();
            usuarioInvitado.setNombre("Invitado");
            usuarioInvitado.setRol("Invitado");
            usuarioInvitado.setEmail("invitado@xelectmedical.com");
            return usuarioInvitado;
        }
    }

}
