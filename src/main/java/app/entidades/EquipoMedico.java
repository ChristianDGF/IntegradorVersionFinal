package app.entidades;

import jakarta.persistence.*;
import jakarta.persistence.Entity;

import java.time.Year;
import java.util.List;

@Entity
@Table
public class EquipoMedico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Or AUTO, SEQUENCE, TABLE
    private Long id;
    private String serviceCode;
    private String modelo;
    @ManyToOne(cascade = {CascadeType.MERGE})
    private TipoEquipoMedico tipo;
    private String noSerie;
    private Year anoDeFabricacion;
    private String contrasenaDisp;
    private String informacionAdiciona;
    @OneToMany(fetch = FetchType.EAGER)
    private List<Foto> foto;
    @ManyToOne
    private CentroMedico centroMedico;

    public EquipoMedico(String serviceCode, String modelo, TipoEquipoMedico tipoEquipoMedico, String noSerie, Year anoDeFabricacion, String contrasenaDisp, String informacionAdiciona, List<Foto> foto , CentroMedico centroMedico) {
        this.serviceCode = serviceCode;
        this.modelo = modelo;
        this.tipo = tipoEquipoMedico;
        this.noSerie = noSerie;
        this.anoDeFabricacion = anoDeFabricacion;
        this.contrasenaDisp = contrasenaDisp;
        this.informacionAdiciona = informacionAdiciona;
        this.foto = foto;
        this.centroMedico = centroMedico;
    }

    public EquipoMedico() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public TipoEquipoMedico getTipo() {
        return tipo;
    }

    public void setTipo(TipoEquipoMedico tipo) {
        this.tipo = tipo;
    }

    public String getNoSerie() {
        return noSerie;
    }

    public void setNoSerie(String noSerie) {
        this.noSerie = noSerie;
    }

    public Year getAnoDeFabricacion() {
        return anoDeFabricacion;
    }

    public void setAnoDeFabricacion(Year anoDeFabricacion) {
        this.anoDeFabricacion = anoDeFabricacion;
    }

    public String getContrasenaDisp() {
        return contrasenaDisp;
    }

    public void setContrasenaDisp(String contrasenaDisp) {
        this.contrasenaDisp = contrasenaDisp;
    }

    public String getInformacionAdiciona() {
        return informacionAdiciona;
    }

    public void setInformacionAdiciona(String informacionAdiciona) {
        this.informacionAdiciona = informacionAdiciona;
    }

    public List<Foto> getFoto() {
        return foto;
    }

    public void setFoto(List<Foto> foto) {
        this.foto = foto;
    }

    public CentroMedico getCentroMedico() {
        return centroMedico;
    }

    public void setCentroMedico(CentroMedico centroMedico) {
        this.centroMedico = centroMedico;
    }

}