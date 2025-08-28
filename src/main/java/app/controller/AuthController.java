package app.controller;

import app.entidades.Cliente;
import app.entidades.Usuario;
import app.servicios.EmailService;
import app.servicios.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EmailService emailService;

    @GetMapping("/login")
    public String login() {
        return "Auth/login";
    }

    @GetMapping("/registro")
    public String registroForm(Model model) {
        model.addAttribute("usuario", new Usuario());
        return "Auth/registro";
    }


    @PostMapping("/registro")
    public String registrar(@ModelAttribute Cliente cliente, Model model) {

        if (usuarioService.obtenerPorEmail(cliente.getEmail()).isPresent()) {
            model.addAttribute("mensaje", "Ya existe un usuario con ese correo.");
            return "Auth/registro";
        }

        String baseUrl = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .build()
                .toUriString();

        cliente.setVerificado(false);
        cliente.setTokenVerificacion(UUID.randomUUID().toString());
        usuarioService.registrarCliente(cliente);
        emailService.enviarVerificacion(cliente.getEmail(), cliente.getTokenVerificacion(),baseUrl);

        model.addAttribute("mensaje", "Revisa tu correo para verificar la cuenta.");
        return "/Auth/login";
    }


    @GetMapping("/verificar")
    public String verificarCuenta(@RequestParam("token") String token, Model model) {
        boolean verificado = usuarioService.verificarCodigo(token);
        model.addAttribute("mensaje", verificado ? "Cuenta verificada correctamente" : "Código inválido o expirado");
        return "Auth/login";
    }
}
