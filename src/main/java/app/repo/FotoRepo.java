package app.repo;

import app.entidades.Foto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoRepo extends JpaRepository<Foto, Long> {
    // Puedes agregar métodos personalizados aquí
}

