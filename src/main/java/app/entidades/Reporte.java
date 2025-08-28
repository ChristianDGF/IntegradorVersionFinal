package app.entidades;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reporte", 
       uniqueConstraints = {}) // Remover cualquier constraint único automático
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer codigoReporte;

    private String descripcion;

    @ManyToOne
    @JoinColumn(name = "reporte_codigoCita")
    @JsonIgnoreProperties({"solicitud", "reportes", "tecnico"})
    private Cita cita;

    @ManyToOne
    @JoinColumn(name = "solicitud_codigoSolicita")
    @JsonIgnoreProperties({"misEquipos", "cliente", "reportes", "citas"})
    private Solicitud solicitud;

    private LocalDateTime fecha;

    @OneToMany(mappedBy = "reporte", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<Gasto> misGastos = new ArrayList<>();


    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "reporte_id") // Clave foránea en Foto
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private List<Foto> imagenes;

    @Lob
    private String misNotas;

    private String encontre;
    private String deje;

    @ManyToOne
    @JoinColumn(name = "equipo_medico_id")
    @JsonIgnoreProperties({"solicitudes", "reportes", "tipo"})
    private EquipoMedico equipoMedico;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "firma_tecnico_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Foto firmaTecnico;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "firma_cliente_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Foto firmaCliente;

    public Reporte(Integer codigoReporte, String descripcion, Cita cita, List<Foto> imagenes, String misNotas, String encontre, String deje, Foto firmaTecnico, Foto firmaCliente, EquipoMedico equipoMedico) {
        this.codigoReporte = codigoReporte;
        this.descripcion = descripcion;
        this.cita = cita;
        this.imagenes = imagenes;
        this.misNotas = misNotas;
        this.encontre = encontre;
        this.deje = deje;
        this.firmaTecnico = firmaTecnico;
        this.firmaCliente = firmaCliente;
        this.equipoMedico = equipoMedico;
        this.fecha = LocalDateTime.now();
    }


    public Reporte() {
    }

    public EquipoMedico getEquipoMedico() {
        return equipoMedico;
    }

    public void setEquipoMedico(EquipoMedico equipoMedico) {
        this.equipoMedico = equipoMedico;
    }

    public Integer getCodigoReporte() {
        return codigoReporte;
    }

    public void setCodigoReporte(Integer codigoReporte) {
        this.codigoReporte = codigoReporte;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Cita getCita() {
        return cita;
    }

    public void setCita(Cita cita) {
        this.cita = cita;
    }

    public List<Gasto> getMisGastos() {
        return misGastos;
    }

    public void setMisGastos(List<Gasto> misGastos) {
        this.misGastos = misGastos;
    }
    public List<Foto> getImagenes() {
        return imagenes;
    }

    public void setImagenes(List<Foto> imagenes) {
        this.imagenes = imagenes;
    }

    public String getMisNotas() {
        return misNotas;
    }

    public void setMisNotas(String misNotas) {
        this.misNotas = misNotas;
    }

    public String getEncontre() {
        return encontre;
    }

    public void setEncontre(String encontre) {
        this.encontre = encontre;
    }

    public String getDeje() {
        return deje;
    }

    public void setDeje(String deje) {
        this.deje = deje;
    }

    public Foto getFirmaTecnico() {
        return firmaTecnico;
    }

    public void setFirmaTecnico(Foto firmaTecnico) {
        this.firmaTecnico = firmaTecnico;
    }

    public Foto getFirmaCliente() {
        return firmaCliente;
    }

    public void setFirmaCliente(Foto firmaCliente) {
        this.firmaCliente = firmaCliente;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public Solicitud getSolicitud() {
        return solicitud;
    }

    public void setSolicitud(Solicitud solicitud) {
        this.solicitud = solicitud;
    }
}
