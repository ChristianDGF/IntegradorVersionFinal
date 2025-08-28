package app.servicios;

import app.entidades.Usuario;
import app.repo.UsuarioRepo;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UsuarioDetailsService  implements UserDetailsService {

    private final UsuarioRepo usuarioRepo;

    public UsuarioDetailsService(UsuarioRepo usuarioRepo) {
        this.usuarioRepo = usuarioRepo;
    }

    @Override
    public UserDetails loadUserByUsername(String input) throws UsernameNotFoundException {
        Optional<Usuario> usuarioOptional;
        if (input.contains("@")) {
            usuarioOptional = usuarioRepo.findByEmail(input);
        } else {
            usuarioOptional = usuarioRepo.findByUsername(input);
        }
        return usuarioOptional.orElseThrow(() ->
                new UsernameNotFoundException("Usuario no encontrado: " + input)
        );

    }
}
