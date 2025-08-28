package app.servicios;

import app.entidades.Cliente;
import app.entidades.Usuario;
import app.repo.ClienteRepo;
import app.repo.UsuarioRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepo usuarioRepository;

    @Autowired
    private ClienteRepo clienteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public Usuario registrarUsuario(Usuario usuario) {
        usuario.setActivo(false);
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        return usuarioRepository.save(usuario);
    }

    public Usuario registrarCliente(Cliente cliente) {
        cliente.setActivo(false);
        cliente.setPassword(passwordEncoder.encode(cliente.getPassword()));
        return clienteRepository.save(cliente);
    }

    public Optional<Usuario> obtenerPorEmail(String email) {
        return usuarioRepository.findByEmail(email);
    }

    public boolean verificarCodigo(String codigo) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findByTokenVerificacion(codigo);
        if (usuarioOpt.isPresent()) {
            Usuario u = usuarioOpt.get();
            u.setActivo(true);
            u.setTokenVerificacion(null);
            u.setRol("Cliente");
            usuarioRepository.save(u);
            return true;
        }
        return false;
    }

}
