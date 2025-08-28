package app.entidades;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Cliente extends Usuario {
    @ManyToOne
    @JoinColumn(name = "cliente_codigocentromedico")
    private CentroMedico miCentroMedico;

    @Column(nullable = false)
    private boolean verificado = false;

    public Cliente(String username, String correo, String password, String nombre, String cedula, String telefono, String direccion, CentroMedico miCentroMedico, String rol) {
        super(username, correo, password, nombre, cedula, telefono, direccion, rol);
        this.miCentroMedico = miCentroMedico;
        this.verificado = false;
    }

    public Cliente(){}

    public boolean isVerificado() {
        return verificado;
    }

    public void setVerificado(boolean verificado) {
        this.verificado = verificado;
    }

    public CentroMedico getMiCentroMedico() {
        return miCentroMedico;
    }

    public void setMiCentroMedico(CentroMedico miCentroMedico) {
        this.miCentroMedico = miCentroMedico;
    }

}
