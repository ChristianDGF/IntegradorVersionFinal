package app.servicios;

import app.entidades.Cita;
import app.entidades.Cliente;
import app.entidades.Solicitud;
import app.entidades.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class EmailService {

    @Value("${app.admin.email}")
    private String adminEmail;

    @Autowired
    private JavaMailSender mailSender;

    @Async("emailExecutor")
    public void enviarVerificacion(String destino, String token, String baseUrl) {

        String url = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .path("/auth/verificar")
                .queryParam("token", token)
                .toUriString();

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(destino);
        mensaje.setSubject("Verifica tu cuenta");
        mensaje.setText("Haz clic en el siguiente enlace para verificar tu cuenta:\n" + url);

        try {
            mailSender.send(mensaje);
        } catch (Exception e) {
        }
    }

    @Async("emailExecutor")
    public void enviarSolicitud(Solicitud solicitud) {

        // Armar el correo
        SimpleMailMessage mensaje = new SimpleMailMessage();

        mensaje.setTo(adminEmail);
        mensaje.setSubject("Nueva Solicitud Creada");
        mensaje.setText(
                "Se ha creado una nueva solicitud.\n\n" +
                        "Código: " + solicitud.getCodigoSolicitud() + "\n" +
                        "Descripción: " + solicitud.getDescripcion() + "\n" +
                        "Cliente: " + solicitud.getCliente().getMiCentroMedico().getNombre() + " (" + solicitud.getCliente().getEmail() + ")\n" +
                        "Estado: " + solicitud.getEstado() + "\n\n"
        );

        try {
            mailSender.send(mensaje);
        } catch (Exception e) {
            // loguea el error si quieres, así no se cae la app
            System.err.println("Error enviando notificación de solicitud: " + e.getMessage());
        }
    }

    @Async("emailExecutor")
    public void notificarAdminSolicitudVerificacion(Usuario usuario, String baseUrl) {

        String perfilUrl = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .path("/cliente/visualizar/")
                .path(String.valueOf(usuario.getCodigoUsuario()))
                .toUriString();

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(adminEmail);
        mensaje.setSubject("Solicitud de verificación de cliente");
        mensaje.setText(
                "Un cliente ha solicitado verificación.\n\n" +
                        "Nombre: " + usuario.getNombre() + "\n" +
                        "Email: " + usuario.getEmail() + "\n" +
                        "ID Usuario: " + usuario.getCodigoUsuario() + "\n\n" +
                        "Revísalo aquí: " + perfilUrl + "\n"
        );

        mailSender.send(mensaje);
    }

    @Async("emailExecutor")
    public void enviarUsuario(String destino, String nombre, String password) {

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(destino);
        mensaje.setSubject("Nuevo usuario");
        mensaje.setText("Se a generado un nuevo usuario para la plataforma con las siguientes credenciales \n" +
                "Username: " + nombre + " Password: " + password);

        mailSender.send(mensaje);
    }

    @Async("emailExecutor")
    public void enviarConfirmacion(Cliente cliente, Cita cita) {

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(adminEmail);
        mensaje.setSubject("Cita aceptada");
        mensaje.setText("El cliente " + cliente.getNombre() + " ha aceptado la cita programada para el día " +
                cita.getFecha().toLocalDate() + " a las " + cita.getFecha().toLocalTime() + ".\n" +
                "Por favor, revisa la plataforma para más detalles.");

        mailSender.send(mensaje);
    }

}
