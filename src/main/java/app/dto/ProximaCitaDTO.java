package app.dto;

public class ProximaCitaDTO {
    private Integer id;
    private String idSolicitud;
    private String nombreCliente;
    private String direccion;
    private String coordenadas;
    private String motivoSolicitud;
    private String hora;
    private String NombreCentroMedico;

    private boolean esAhora;

    // Getters y setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getIdSolicitud() { return idSolicitud; }
    public void setIdSolicitud(String idSolicitud) { this.idSolicitud = idSolicitud; }

    public String getNombreCliente() { return nombreCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getCoordenadas() { return coordenadas; }
    public void setCoordenadas(String latitud) { this.coordenadas = latitud; }

    public String getMotivoSolicitud() { return motivoSolicitud; }
    public void setMotivoSolicitud(String motivoSolicitud) { this.motivoSolicitud = motivoSolicitud; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }

    public boolean isEsAhora() { return esAhora; }
    public void setEsAhora(boolean esAhora) { this.esAhora = esAhora; }

    public String getNombreCentroMedico() {
        return NombreCentroMedico;
    }
    public void setNombreCentroMedico(String nombreCentroMedico) {
        NombreCentroMedico = nombreCentroMedico;
    }
}
