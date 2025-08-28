package app.entidades;

import jakarta.persistence.*;


@Entity
public class ClienteVerificacionSolicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    public ClienteVerificacionSolicitud(Cliente cliente) {
        this.cliente = cliente;
    }

    public ClienteVerificacionSolicitud() {}

    public Integer getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

}
