package app.entidades;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "solicitud")
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer codigoSolicitud;

    private String descripcion;
    private String estado;
    private String prioridad;
    private LocalDateTime fechaCreacion;

    @ManyToMany(fetch = FetchType.EAGER) // Add fetch = FetchType.EAGER
    @JoinTable(
            name = "solicitud_equipo",
            joinColumns = @JoinColumn(name = "solicitud_id"),
            inverseJoinColumns = @JoinColumn(name = "equipo_id")
    )
    private List<EquipoMedico> misEquipos;

    @ManyToOne
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    public Solicitud(int codigoSolicitud, String descripcion, String estado, String prioridad, List<EquipoMedico> misEquipos, Cliente cliente) {
        this.codigoSolicitud = codigoSolicitud;
        this.descripcion = descripcion;
        this.estado = estado;
        this.prioridad = prioridad;
        this.fechaCreacion = LocalDateTime.now();
        this.misEquipos = misEquipos;
        this.cliente = cliente;
    }

    public Solicitud() {}

    public List<EquipoMedico> getMisEquipos() {
        return misEquipos;
    }

    public void setMisEquipos(List<EquipoMedico> misEquipos) {
        this.misEquipos = misEquipos;
    }

    public int getCodigoSolicitud() {
        return codigoSolicitud;
    }

    public void setCodigoSolicitud(int codigoSolicitud) {
        this.codigoSolicitud = codigoSolicitud;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public void addEquipo(EquipoMedico equipo) {
        if (misEquipos == null) {
            this.misEquipos = new java.util.ArrayList<>();
        }
        this.misEquipos.add(equipo);
    }

    public boolean removeEquipo(EquipoMedico equipo) {
        if (misEquipos != null) {
            return misEquipos.remove(equipo);
        }
        return false;
    }

    public boolean removeEquipoById(Long equipoId) {
        if (misEquipos != null) {
            return misEquipos.removeIf(equipo -> equipo.getId().equals(equipoId));
        }
        return false;
    }
}
