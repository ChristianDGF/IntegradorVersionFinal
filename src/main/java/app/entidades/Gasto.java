package app.entidades;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class Gasto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo_gasto", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private TipoGasto tipoGasto;
    private String nombrePieza; // Only used when tipoGasto is PIEZA

    private Double costo;

    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporte_id", nullable = false)
    @JsonBackReference
    private Reporte reporte;

    @Column(name = "descripcion")
    private String descripcion;

    // Enum for expense types
    public enum TipoGasto {
        TRANSPORTE("Gasolina"),
        DIETA("Dieta"),
        PIEZA("Pieza"),
        HERRAMIENTA("Herramienta"),
        CABLE("Cable/Conector"),
        FUSIBLE("Componente Eléctrico"),
        FILTRO("Filtro"),
        SENSOR("Sensor"),
        BATERIA("Batería"),
        LUBRICANTE("Lubricante"),
        MATERIAL_LIMPIEZA("Material de Limpieza"),
        CALIBRACION("Calibración"),
        SOFTWARE("Software"),
        HOSPEDAJE("Hospedaje"),
        OTROS("Otros");

        private final String displayName;

        TipoGasto(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public Gasto() {}

    public Gasto(TipoGasto tipoGasto, Double costo, Reporte reporte) {
        this.tipoGasto = tipoGasto;
        this.costo = costo;
        this.reporte = reporte;
    }

    // Helper method to get display name
    public String getNombreGasto() {
        // Tipos que pueden tener nombre específico
        if ((tipoGasto == TipoGasto.PIEZA || tipoGasto == TipoGasto.HERRAMIENTA || 
             tipoGasto == TipoGasto.CABLE || tipoGasto == TipoGasto.FUSIBLE ||
             tipoGasto == TipoGasto.FILTRO || tipoGasto == TipoGasto.SENSOR ||
             tipoGasto == TipoGasto.BATERIA || tipoGasto == TipoGasto.LUBRICANTE ||
             tipoGasto == TipoGasto.MATERIAL_LIMPIEZA || tipoGasto == TipoGasto.SOFTWARE ||
             tipoGasto == TipoGasto.OTROS) && 
            nombrePieza != null && !nombrePieza.isEmpty()) {
            return tipoGasto.getDisplayName() + ": " + nombrePieza;
        }
        return tipoGasto.getDisplayName();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TipoGasto getTipoGasto() {
        return tipoGasto;
    }

    public void setTipoGasto(TipoGasto tipoGasto) {
        this.tipoGasto = tipoGasto;
    }
    
    public void setTipoGasto(String tipoGastoString) {
        try {
            this.tipoGasto = TipoGasto.valueOf(tipoGastoString);
        } catch (IllegalArgumentException e) {
            this.tipoGasto = TipoGasto.OTROS; // Default fallback
        }
    }

    public String getNombrePieza() {
        return nombrePieza;
    }

    public void setNombrePieza(String nombrePieza) {
        this.nombrePieza = nombrePieza;
    }

    public Double getCosto() {
        return costo;
    }

    public void setCosto(Double costo) {
        this.costo = costo;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public Reporte getReporte() {
        return reporte;
    }

    public void setReporte(Reporte reporte) {
        this.reporte = reporte;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}