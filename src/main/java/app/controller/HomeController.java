package app.controller;

import app.entidades.Usuario;
import app.repo.UsuarioRepo;
import app.repo.SolicitudRepo;
import app.repo.CitaRepo;
import app.repo.ReporteRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;


@Controller
public class HomeController {

    @Autowired
    private SolicitudRepo solicitudRepo;

    @Autowired
    private CitaRepo citaRepo;

    @Autowired
    private ReporteRepo reporteRepo;

    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;


    @GetMapping("/")
    public String home() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Usuario usuario = (Usuario) auth.getPrincipal(); // porque Usuario implementa UserDetails

        if(usuario.getRol().equalsIgnoreCase("admin") || usuario.getRol().equalsIgnoreCase("Personal Administrativo")) {
            return "redirect:/dashboard";
        } else if (usuario.getRol().equalsIgnoreCase("Tecnico")) {
            return "redirect:/tecnico";
        } else {
            return "redirect:/clt";
        }
    }

    @GetMapping("/home")
    public String homeAlias() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // Obtener estadísticas básicas
        long totalSolicitudes = solicitudRepo.count();
        long totalCitas = citaRepo.count();
        long totalReportes = reporteRepo.count();

        // Agregar estadísticas básicas al modelo
        model.addAttribute("totalSolicitudes", totalSolicitudes);
        model.addAttribute("totalCitas", totalCitas);
        model.addAttribute("totalReportes", totalReportes);

        // Obtener listas básicas para mostrar
        model.addAttribute("todasSolicitudes", solicitudRepo.findAll());
        model.addAttribute("todasCitas", citaRepo.findAll());

        return "dashboard/dashboard";
    }



} 