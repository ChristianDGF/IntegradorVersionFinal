package app.dto;

public class CitaHoyDTO {
    private Integer id;
    private String hora;
    private String nombreCliente;
    private String motivoBreve;
    private String estado;
    private String coordenadas;
    private String idSolicitud;

    public String getIdSolicitud() {
        return idSolicitud;
    }

    public void setIdSolicitud(String idSolicitud) {
        this.idSolicitud = idSolicitud;
    }

    public String getCoordenadas() {
        return coordenadas;
    }
    public void setCoordenadas(String coordenadas) {
        this.coordenadas = coordenadas;
    }
    // Getters y setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }

    public String getNombreCliente() { return nombreCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }

    public String getMotivoBreve() { return motivoBreve; }
    public void setMotivoBreve(String motivoBreve) { this.motivoBreve = motivoBreve; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
