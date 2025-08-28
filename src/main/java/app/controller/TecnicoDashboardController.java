package app.controller;

import app.dto.CitaHoyDTO;
import app.dto.ProximaCitaDTO;
import app.entidades.*;
import app.repo.*;
import app.servicios.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/tecnico")
public class TecnicoDashboardController {

    @Autowired
    private UsuarioRepo usuarioRepo;
    
    @Autowired
    private CitaRepo citaRepo;
    
    @Autowired
    private SolicitudRepo solicitudRepo;
    

    @GetMapping
    public String mostrarDashboard(Model model) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Usuario usuario = (Usuario) auth.getPrincipal();
        Integer codigo = usuario.getCodigoUsuario();
        Usuario tecnico = usuarioRepo.findById(codigo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (tecnico == null || !tecnico.getRol().equalsIgnoreCase("Tecnico")) {
            return "redirect:/login";
        }
        
        model.addAttribute("usuario", tecnico);
        
        // Obtener la próxima cita
        ProximaCitaDTO proximaCita = obtenerProximaCita(tecnico);
        model.addAttribute("proximaCita", proximaCita);
        
        // Obtener todas las citas de hoy
        List<CitaHoyDTO> citasHoy = obtenerCitasDeHoy(tecnico);
        model.addAttribute("citasHoy", citasHoy);

        return "tecnico/Tdashboard";
    }

    @GetMapping("/agenda")
    public String mostrarAgenda(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Usuario usuario = (Usuario) auth.getPrincipal();

        // Obtener el usuario técnico actual
        List<String> estadosExcluidos = Arrays.asList("Pendiente", "Completada");
        model.addAttribute("citas", citaRepo.findAllByTecnicoAndEstadoNotIn(usuario,estadosExcluidos));
        model.addAttribute("newCita", new Cita());
        model.addAttribute("tecnicos", usuarioRepo.findByRol("Tecnico"));
        model.addAttribute("fechaHoy", new Date());
        model.addAttribute("solicitudes", solicitudRepo.findAll());
        return "dashboard/cita/calendario";
    }
    
    private ProximaCitaDTO obtenerProximaCita(Usuario tecnico) {

        List<String> estadosPendientes = java.util.Arrays.asList("ACEPTADA", "EN_PROGRESO");

        List<Cita> pendientes = citaRepo.findByTecnicoAndEstadoInOrderByFechaAsc(tecnico, estadosPendientes);

        if (pendientes == null || pendientes.isEmpty()) {
            return null; // o devuelve un DTO vacío según tu implementación
        }

        LocalDateTime ahora = LocalDateTime.now();

        Cita proximaCita = null;
        for (Cita c : pendientes) {
            if (c.getFecha() == null) continue;
            if (!c.getFecha().isAfter(ahora)) { // c.fecha <= ahora
                proximaCita = c; // nos quedamos con la última que cumple
            } else {
                break; // como están ordenadas asc, lo que sigue ya es > ahora
            }
        }

        if (proximaCita == null) {
            // No hay ninguna que ya haya iniciado; mostramos la primera futura
            proximaCita = pendientes.get(0);
        }


        ProximaCitaDTO dto = new ProximaCitaDTO();
        
        // Determinar si la cita es "ahora" (dentro de los próximos 30 minutos)
        boolean esAhora = proximaCita.getFecha().isBefore(ahora.plusMinutes(30));
        dto.setEsAhora(esAhora);
        
        // Formatear la hora
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("h:mm a");
        dto.setHora(proximaCita.getFecha().format(formatter));
        
        // Datos de la cita
        dto.setId(proximaCita.getCodigoCita());
        dto.setIdSolicitud(String.valueOf(proximaCita.getSolicitud().getCodigoSolicitud()));

        dto.setNombreCentroMedico(proximaCita.getSolicitud().getCliente().getMiCentroMedico().getNombre());

        // Datos del cliente
        Cliente cliente = proximaCita.getSolicitud().getCliente();
        dto.setNombreCliente(cliente.getNombre());
        
        // Dirección
        CentroMedico centro = cliente.getMiCentroMedico();
        if (centro != null) {
            dto.setDireccion(centro.getDireccion());
            dto.setCoordenadas(centro.getCoordenadas());
        }
        
        // Motivo de la solicitud
        dto.setMotivoSolicitud(proximaCita.getSolicitud().getDescripcion());
        
        return dto;
    }
    
    private List<CitaHoyDTO> obtenerCitasDeHoy(Usuario tecnico) {
        LocalDate hoy = LocalDate.now();
        LocalDateTime inicioDelDia = hoy.atStartOfDay();
        LocalDateTime finDelDia = hoy.atTime(23, 59, 59);

        List<String> estadosExcluidos = Arrays.asList("Completada", "Pendiente");
        List<Cita> citasDelDia = citaRepo.findByTecnicoAndFechaBetweenAndEstadoNotInOrderByFechaAsc(
            tecnico, inicioDelDia, finDelDia, estadosExcluidos
        );
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("h:mm a");

        return citasDelDia.stream().map(cita -> {
            CitaHoyDTO dto = new CitaHoyDTO();
            dto.setId(cita.getCodigoCita());
            dto.setHora(cita.getFecha().format(formatter));
            dto.setNombreCliente(cita.getSolicitud().getCliente().getNombre());
            dto.setMotivoBreve(truncarTexto(cita.getSolicitud().getDescripcion(), 50));
            dto.setEstado(cita.getEstado());
            dto.setId(cita.getCodigoCita());
            dto.setIdSolicitud(String.valueOf(cita.getSolicitud().getCodigoSolicitud()));
            dto.setCoordenadas(cita.getSolicitud().getCliente().getMiCentroMedico().getCoordenadas());

            return dto;
        }).collect(Collectors.toList());
    }

    private String truncarTexto(String texto, int longitud) {
        if (texto == null || texto.length() <= longitud) {
            return texto;
        }
        return texto.substring(0, longitud) + "...";
    }
    
    private String calcularTiempoRelativo(LocalDateTime fecha) {
        LocalDateTime ahora = LocalDateTime.now();
        long minutos = java.time.Duration.between(fecha, ahora).toMinutes();
        
        if (minutos < 60) {
            return "Hace " + minutos + " minutos";
        } else if (minutos < 1440) {
            long horas = minutos / 60;
            return "Hace " + horas + " hora" + (horas > 1 ? "s" : "");
        } else {
            long dias = minutos / 1440;
            return "Hace " + dias + " día" + (dias > 1 ? "s" : "");
        }
    }

}