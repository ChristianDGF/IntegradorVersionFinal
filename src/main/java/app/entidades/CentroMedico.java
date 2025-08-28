package app.entidades;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table
public class CentroMedico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer codigoCentroMedico;
    private String rnc;
    private String nombre;
    private String direccion;
    private String telefono;
    private boolean estado;
    private String coordenadas;

    public CentroMedico(String rnc, String nombre, String direccion, String telefono, boolean estado) {
        this.rnc = rnc;
        this.nombre = nombre;
        this.direccion = direccion;
        this.telefono = telefono;
        this.estado = estado;
    }

    public CentroMedico(String rnc, String nombre, String direccion, String telefono, boolean estado, String coordenadas) {
        this.rnc = rnc;
        this.nombre = nombre;
        this.direccion = direccion;
        this.telefono = telefono;
        this.estado = estado;
        this.coordenadas = coordenadas;
    }

    public CentroMedico() {}

    public int getCodigo() {
        return codigoCentroMedico;
    }

    public void setCodigo(int codigo) {
        this.codigoCentroMedico = codigo;
    }

    public String getRnc() {
        return rnc;
    }

    public void setRnc(String rnc) {
        this.rnc = rnc;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public int getCodigoCentroMedico() {
        return codigoCentroMedico;
    }

    public void setCodigoCentroMedico(int codigoCentroMedico) {
        this.codigoCentroMedico = codigoCentroMedico;
    }

    public boolean isEstado() {
        return estado;
    }

    public void setEstado(boolean estado) {
        this.estado = estado;
    }

    public String getCoordenadas() {
        return coordenadas;
    }

    public void setCoordenadas(String coordenadas) {
        this.coordenadas = coordenadas;
    }
}
