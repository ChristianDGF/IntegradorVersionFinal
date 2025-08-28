package app.entidades;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Date;


@Entity
@Table
public class Cita {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer codigoCita;
    private LocalDateTime fecha;
    private String estado;
    @ManyToOne
    @JoinColumn(name = "cita_codigotecnico")
    private Usuario tecnico;
    @ManyToOne
    @JoinColumn(name = "cita_codigoSolicitud")
    private Solicitud solicitud;

    public Cita(int codigoCita, LocalDateTime fecha, String estado, Usuario tecnico, Solicitud solicitud) {
        this.codigoCita = codigoCita;
        this.fecha = fecha;
        this.estado = estado;
        this.tecnico = tecnico;
        this.solicitud = solicitud;
    }

    public Cita() {}


    public Integer getCodigoCita() {
        return codigoCita;
    }

    public void setCodigoCita(Integer codigoCita) {
        this.codigoCita = codigoCita;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Usuario getTecnico() {
        return tecnico;
    }

    public void setTecnico(Usuario tecnico) {
        this.tecnico = tecnico;
    }

    public Solicitud getSolicitud() {
        return solicitud;
    }

    public void setSolicitud(Solicitud solicitud) {
        this.solicitud = solicitud;
    }
}
