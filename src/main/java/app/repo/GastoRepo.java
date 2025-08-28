package app.repo;

import app.entidades.Gasto;
import app.entidades.Reporte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GastoRepo extends JpaRepository<Gasto, Long> {
    List<Gasto> findByReporte(Reporte reporte);
    
    @Modifying
    @Query("DELETE FROM Gasto g WHERE g.reporte = :reporte")
    void deleteByReporte(@Param("reporte") Reporte reporte);
}
