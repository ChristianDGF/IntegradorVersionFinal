package app.restcontroller;

import app.entidades.*;
import app.repo.*;
import app.servicios.CitaServices;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
public class ReportesRestController {

    @Autowired
    private ReporteRepo reporteRepo;

    @Autowired
    private EquipoMedicoRepo equipoMedicoRepo;

    @Autowired
    private CitaRepo citaRepo;

    @Autowired
    private SolicitudRepo solicitudRepo;

    @Autowired
    private FotoRepo fotoRepo;

    @Autowired
    private GastoRepo gastoRepo;
    
    // Método auxiliar para obtener gastos de un reporte
    private List<Gasto> obtenerGastosReporte(Reporte reporte) {
        System.out.println("DEBUG GASTOS: Obteniendo gastos para reporte " + reporte.getCodigoReporte());
        
        // Intentar primero con la relación
        List<Gasto> gastosRelacion = reporte.getMisGastos();
        System.out.println("DEBUG GASTOS: Gastos desde relación: " + (gastosRelacion != null ? gastosRelacion.size() : "null"));
        
        if (gastosRelacion != null && !gastosRelacion.isEmpty()) {
            System.out.println("DEBUG GASTOS: Usando gastos de la relación");
            return gastosRelacion;
        }
        
        // Si la relación no funciona, usar consulta directa
        List<Gasto> gastosDirectos = gastoRepo.findByReporte(reporte);
        System.out.println("DEBUG GASTOS: Gastos desde consulta directa: " + (gastosDirectos != null ? gastosDirectos.size() : "null"));
        
        if (gastosDirectos != null && !gastosDirectos.isEmpty()) {
            System.out.println("DEBUG GASTOS: Usando gastos de consulta directa");
            return gastosDirectos;
        }
        
        System.out.println("DEBUG GASTOS: No se encontraron gastos");
        return new ArrayList<>();
    }
    
    @Autowired
    private CitaServices citaServices;

    // Verificar si un equipo tiene reporte en una cita específica
    @GetMapping("/api/reportes/cita/{citaId}/equipo/{equipoId}/status")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getEquipoReportStatusByCita(@PathVariable Integer citaId, @PathVariable Long equipoId) {
        try {
            System.out.println("======= NUEVO ENDPOINT ESPECÍFICO POR CITA =======");
            System.out.println("getEquipoReportStatusByCita - citaId: " + citaId + ", equipoId: " + equipoId);
            
            // Buscar la cita específica
            Cita cita = citaRepo.findById(citaId).orElse(null);
            if (cita == null) {
                System.out.println("❌ ERROR: Cita no encontrada con ID: " + citaId);
                return ResponseEntity.notFound().build();
            }
            System.out.println("✓ Cita encontrada: ID=" + cita.getCodigoCita() + ", Fecha=" + cita.getFecha() + ", Estado=" + cita.getEstado());
            
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoId).orElse(null);
            if (equipo == null) {
                System.out.println("❌ ERROR: Equipo no encontrado con ID: " + equipoId);
                return ResponseEntity.notFound().build();
            }
            System.out.println("✓ Equipo encontrado: ID=" + equipo.getId() + ", Código=" + equipo.getServiceCode());

            // Verificar si existe reporte para este equipo en esta cita específica
            boolean hasReport = reporteRepo.existsByCitaAndEquipoMedico(cita, equipo);
            System.out.println("🔍 Verificando existencia de reporte:");
            System.out.println("   - Cita ID: " + cita.getCodigoCita());
            System.out.println("   - Equipo ID: " + equipo.getId());
            System.out.println("   - ¿Existe reporte?: " + hasReport);

            Map<String, Object> response = new HashMap<>();
            response.put("hasReport", hasReport);

            if (hasReport) {
                Reporte reporte = reporteRepo.findByCitaAndEquipoMedico(cita, equipo);
                if (reporte != null) {
                    System.out.println("✅ Reporte encontrado: ID=" + reporte.getCodigoReporte());
                    System.out.println("   - Descripción: " + (reporte.getDescripcion() != null ? reporte.getDescripcion().substring(0, Math.min(50, reporte.getDescripcion().length())) + "..." : "NULL"));
                    System.out.println("   - Fecha: " + reporte.getFecha());
                    
                    Map<String, Object> reportPreview = new HashMap<>();
                    reportPreview.put("descripcion", reporte.getDescripcion());
                    reportPreview.put("fecha", reporte.getFecha());
                    reportPreview.put("gastos", reporte.getMisGastos());
                    response.put("reportPreview", reportPreview);
                } else {
                    System.out.println("⚠️ WARNING: existsByCitaAndEquipoMedico devolvió true pero findByCitaAndEquipoMedico devolvió null");
                }
            } else {
                System.out.println("✅ Sin reporte para esta combinación cita-equipo");
            }

            System.out.println("📤 RESPONSE FINAL: " + response);
            System.out.println("===============================================");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ EXCEPTION en getEquipoReportStatusByCita: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Verificar si un equipo tiene reporte en la cita actual (método original para compatibilidad)
    @GetMapping("/api/reportes/equipo/{equipoId}/status")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getEquipoReportStatus(@PathVariable Long equipoId) {
        try {
            System.out.println("=== DEBUG: getEquipoReportStatus - equipoId: " + equipoId + " ===");
            
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoId).orElse(null);
            if (equipo == null) {
                System.out.println("ERROR: Equipo no encontrado con ID: " + equipoId);
                return ResponseEntity.notFound().build();
            }
            System.out.println("✓ Equipo encontrado: " + equipo.getServiceCode());

            // Encontrar la solicitud que contiene este equipo
            List<Solicitud> solicitudes = solicitudRepo.findByMisEquiposContaining(equipo);
            System.out.println("✓ Solicitudes encontradas: " + solicitudes.size());
            if (solicitudes.isEmpty()) {
                System.out.println("INFO: No hay solicitudes para el equipo, devolviendo hasReport=false");
                return ResponseEntity.ok(Map.of("hasReport", false));
            }
            
            Solicitud solicitud = solicitudes.get(0);
            System.out.println("✓ Solicitud seleccionada: " + solicitud.getCodigoSolicitud());
            
            Cita cita = citaServices.getCurrentCita(solicitud);
            System.out.println("✓ Cita obtenida: " + (cita != null ? cita.getCodigoCita() : "NULL"));
            
            Map<String, Object> response = new HashMap<>();
            
            if (cita == null) {
                System.out.println("INFO: No hay cita actual, devolviendo hasReport=false");
                response.put("hasReport", false);
                return ResponseEntity.ok(response);
            }

            // Verificar si existe reporte para este equipo en esta cita específica
            boolean hasReport = reporteRepo.existsByCitaAndEquipoMedico(cita, equipo);
            System.out.println("✓ HasReport: " + hasReport);
            response.put("hasReport", hasReport);

            if (hasReport) {
                Reporte reporte = reporteRepo.findByCitaAndEquipoMedico(cita, equipo);
                if (reporte != null) {
                    System.out.println("✓ Creando preview para reporte: " + reporte.getCodigoReporte());
                    Map<String, Object> reportPreview = new HashMap<>();
                    reportPreview.put("descripcion", reporte.getDescripcion());
                    reportPreview.put("fecha", reporte.getFecha());
                    reportPreview.put("gastos", reporte.getMisGastos());
                    response.put("reportPreview", reportPreview);
                }
            }

            System.out.println("✓ SUCCESS: Devolviendo response con hasReport=" + hasReport);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ EXCEPTION en getEquipoReportStatus: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // NUEVO ENDPOINT DE PRUEBA para gastos
    @GetMapping("/api/reportes/cita/{citaId}/equipo/{equipoId}/test")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getReporteByEquipoAndCitaTest(@PathVariable Integer citaId, @PathVariable Long equipoId) {
        try {
            System.out.println("=== TEST ENDPOINT: citaId: " + citaId + ", equipoId: " + equipoId + " ===");
            
            Cita cita = citaRepo.findById(citaId).orElse(null);
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoId).orElse(null);
            
            if (cita == null || equipo == null) {
                return ResponseEntity.notFound().build();
            }
            
            Reporte reporte = reporteRepo.findByCitaAndEquipoMedico(cita, equipo);
            if (reporte == null) {
                return ResponseEntity.notFound().build();
            }
            
            System.out.println("TEST: Reporte encontrado: " + reporte.getCodigoReporte());
            
            // Usar método auxiliar
            List<Gasto> gastos = obtenerGastosReporte(reporte);
            
            Map<String, Object> response = new HashMap<>();
            response.put("codigoReporte", reporte.getCodigoReporte());
            response.put("descripcion", reporte.getDescripcion());
            response.put("encontre", reporte.getEncontre());
            response.put("deje", reporte.getDeje());
            response.put("misNotas", reporte.getMisNotas());
            response.put("fecha", reporte.getFecha());
            response.put("equipoMedico", reporte.getEquipoMedico());
            response.put("cita", reporte.getCita());
            response.put("misGastos", gastos);
            
            System.out.println("TEST: Respuesta con " + gastos.size() + " gastos");
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Obtener reporte de un equipo específico en una cita específica
    @GetMapping("/api/reportes/cita/{citaId}/equipo/{equipoId}")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getReporteByEquipoAndCita(@PathVariable Integer citaId, @PathVariable Long equipoId) {
        try {
            System.out.println("=== DEBUG: getReporteByEquipoAndCita - citaId: " + citaId + ", equipoId: " + equipoId + " ===");
            
            // Buscar la cita específica
            Cita cita = citaRepo.findById(citaId).orElse(null);
            if (cita == null) {
                System.out.println("ERROR: Cita no encontrada con ID: " + citaId);
                return ResponseEntity.notFound().build();
            }
            System.out.println("✓ Cita encontrada: " + cita.getCodigoCita());
            
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoId).orElse(null);
            if (equipo == null) {
                System.out.println("ERROR: Equipo no encontrado con ID: " + equipoId);
                return ResponseEntity.notFound().build();
            }
            System.out.println("✓ Equipo encontrado: " + equipo.getServiceCode());

            // Buscar el reporte específico para este equipo en esta cita
            Reporte reporte = reporteRepo.findByCitaAndEquipoMedico(cita, equipo);
            System.out.println("✓ Reporte encontrado: " + (reporte != null ? reporte.getCodigoReporte() : "NULL"));
            
            if (reporte == null) {
                System.out.println("INFO: No se encontró reporte para equipo " + equipoId + " en cita " + citaId);
                return ResponseEntity.notFound().build();
            }

            System.out.println("✓ SUCCESS: Devolviendo reporte " + reporte.getCodigoReporte() + " para cita " + citaId);
            
            // DEBUG ADICIONAL: Verificar gastos directamente
            System.out.println("DEBUG EXTRA: Verificando gastos para reporte " + reporte.getCodigoReporte());
            List<Gasto> gastosDirectos = gastoRepo.findByReporte(reporte);
            System.out.println("DEBUG EXTRA: Consulta directa gastoRepo.findByReporte() encontró: " + (gastosDirectos != null ? gastosDirectos.size() : "null") + " gastos");
            
            // Usar método auxiliar para obtener gastos
            List<Gasto> gastosFinales = obtenerGastosReporte(reporte);
            System.out.println("DEBUG: Reporte.descripcion = " + reporte.getDescripcion());
            System.out.println("DEBUG: Reporte.equipoMedico = " + (reporte.getEquipoMedico() != null ? reporte.getEquipoMedico().getServiceCode() : "NULL"));
            System.out.println("DEBUG: Reporte.cita = " + (reporte.getCita() != null ? reporte.getCita().getCodigoCita() : "NULL"));
            
            // Crear respuesta con gastos incluidos explícitamente
            Map<String, Object> response = new HashMap<>();
            response.put("codigoReporte", reporte.getCodigoReporte());
            response.put("descripcion", reporte.getDescripcion());
            response.put("encontre", reporte.getEncontre());
            response.put("deje", reporte.getDeje());
            response.put("misNotas", reporte.getMisNotas());
            response.put("fecha", reporte.getFecha());
            response.put("equipoMedico", reporte.getEquipoMedico());
            response.put("cita", reporte.getCita());
            
            // Incluir gastos explícitamente
            if (reporte.getMisGastos() != null) {
                response.put("misGastos", reporte.getMisGastos());
                System.out.println("DEBUG: Gastos incluidos: " + reporte.getMisGastos().size());
            } else {
                response.put("misGastos", new ArrayList<>());
                System.out.println("DEBUG: Sin gastos para este reporte");
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ EXCEPTION en getReporteByEquipoAndCita: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Obtener reporte de un equipo específico para la cita actual (método original para compatibilidad)
    @GetMapping("/api/reportes/equipo/{equipoId}")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getReporteByEquipo(@PathVariable Long equipoId) {
        try {
            System.out.println("=== DEBUG: getReporteByEquipo - equipoId: " + equipoId + " ===");
            
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoId).orElse(null);
            if (equipo == null) {
                System.out.println("ERROR: Equipo no encontrado con ID: " + equipoId);
                return ResponseEntity.notFound().build();
            }
            System.out.println("✓ Equipo encontrado: " + equipo.getServiceCode());

            // Encontrar la solicitud que contiene este equipo
            List<Solicitud> solicitudes = solicitudRepo.findByMisEquiposContaining(equipo);
            System.out.println("✓ Solicitudes encontradas: " + solicitudes.size());
            if (solicitudes.isEmpty()) {
                System.out.println("ERROR: No se encontró solicitud para el equipo: " + equipoId);
                return ResponseEntity.notFound().build();
            }
            
            Solicitud solicitud = solicitudes.get(0);
            System.out.println("✓ Solicitud seleccionada: " + solicitud.getCodigoSolicitud());
            
            Cita cita = citaServices.getCurrentCita(solicitud);
            System.out.println("✓ Cita obtenida: " + (cita != null ? cita.getCodigoCita() : "NULL"));
            
            if (cita == null) {
                System.out.println("ERROR: No se encontró cita actual para la solicitud: " + solicitud.getCodigoSolicitud());
                return ResponseEntity.notFound().build();
            }

            // Buscar el reporte específico para este equipo en esta cita
            Reporte reporte = reporteRepo.findByCitaAndEquipoMedico(cita, equipo);
            System.out.println("✓ Reporte encontrado: " + (reporte != null ? reporte.getCodigoReporte() : "NULL"));
            
            if (reporte == null) {
                System.out.println("INFO: No se encontró reporte para equipo " + equipoId + " en cita " + cita.getCodigoCita());
                return ResponseEntity.notFound().build();
            }

            System.out.println("✓ SUCCESS: Devolviendo reporte " + reporte.getCodigoReporte());
            
            // Verificar que el reporte tenga datos básicos antes de serializar
            System.out.println("DEBUG: Reporte.descripcion = " + reporte.getDescripcion());
            System.out.println("DEBUG: Reporte.equipoMedico = " + (reporte.getEquipoMedico() != null ? reporte.getEquipoMedico().getServiceCode() : "NULL"));
            System.out.println("DEBUG: Reporte.cita = " + (reporte.getCita() != null ? reporte.getCita().getCodigoCita() : "NULL"));
            
            // Crear respuesta con gastos incluidos explícitamente
            Map<String, Object> response = new HashMap<>();
            response.put("codigoReporte", reporte.getCodigoReporte());
            response.put("descripcion", reporte.getDescripcion());
            response.put("encontre", reporte.getEncontre());
            response.put("deje", reporte.getDeje());
            response.put("misNotas", reporte.getMisNotas());
            response.put("fecha", reporte.getFecha());
            response.put("equipoMedico", reporte.getEquipoMedico());
            response.put("cita", reporte.getCita());
            
            // Incluir gastos explícitamente
            if (reporte.getMisGastos() != null) {
                response.put("misGastos", reporte.getMisGastos());
                System.out.println("DEBUG: Gastos incluidos: " + reporte.getMisGastos().size());
            } else {
                response.put("misGastos", new ArrayList<>());
                System.out.println("DEBUG: Sin gastos para este reporte");
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ EXCEPTION en getReporteByEquipo: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    // Obtener reportes agrupados por equipo para una cita
    @GetMapping("/api/citas/{citaId}/reportes-por-equipo")
    public ResponseEntity<List<Map<String, Object>>> getReportesPorEquipoDeCita(@PathVariable Integer citaId) {
        try {
            Cita cita = citaRepo.findById(citaId).orElse(null);
            if (cita == null) {
                return ResponseEntity.notFound().build();
            }

            Solicitud solicitud = cita.getSolicitud();
            if (solicitud == null || solicitud.getMisEquipos() == null) {
                return ResponseEntity.ok(new ArrayList<>());
            }

            List<Map<String, Object>> result = new ArrayList<>();

            for (EquipoMedico equipo : solicitud.getMisEquipos()) {
                Map<String, Object> equipoData = new HashMap<>();
                equipoData.put("equipo", equipo);

                // Buscar reportes de este equipo relacionados con esta cita
                List<Reporte> reportesEquipo = reporteRepo.findByEquipoMedicoOrderByFechaDesc(equipo)
                    .stream()
                    .filter(reporte -> reporte.getCita() != null && reporte.getCita().getCodigoCita().equals(citaId))
                    .collect(Collectors.toList());

                // Convertir reportes a Map para incluir gastos explícitamente
                List<Map<String, Object>> reportesConGastos = reportesEquipo.stream()
                    .map(reporte -> {
                        Map<String, Object> reporteMap = new HashMap<>();
                        reporteMap.put("codigoReporte", reporte.getCodigoReporte());
                        reporteMap.put("descripcion", reporte.getDescripcion());
                        reporteMap.put("encontre", reporte.getEncontre());
                        reporteMap.put("deje", reporte.getDeje());
                        reporteMap.put("misNotas", reporte.getMisNotas());
                        reporteMap.put("fecha", reporte.getFecha());
                        reporteMap.put("equipoMedico", reporte.getEquipoMedico());
                        reporteMap.put("cita", reporte.getCita());
                        
                        // Incluir gastos explícitamente
                        if (reporte.getMisGastos() != null) {
                            reporteMap.put("misGastos", reporte.getMisGastos());
                        } else {
                            reporteMap.put("misGastos", new ArrayList<>());
                        }
                        
                        return reporteMap;
                    })
                    .collect(Collectors.toList());

                equipoData.put("reportes", reportesConGastos);
                result.add(equipoData);
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // Crear reporte para un equipo específico
    @PostMapping("/api/reportes/crear")
    public ResponseEntity<Map<String, Object>> crearReporteEquipo(
            @RequestParam("equipoMedicoId") Long equipoMedicoId,
            @RequestParam(value = "citaId", required = false) Integer citaId,
            @RequestParam("descripcion") String descripcion,
            @RequestParam(value = "encontre", required = false) String encontre,
            @RequestParam(value = "deje", required = false) String deje,
            @RequestParam(value = "misNotas", required = false) String misNotas,
            @RequestParam(value = "gastosData", required = false) String gastosData,
            @RequestParam(value = "Photos", required = false) MultipartFile[] photos,
            @RequestParam(value = "FirTec", required = false) MultipartFile firmaTecnico,
            @RequestParam(value = "FirCli", required = false) MultipartFile firmaCliente) {
        
        try {
            // Validar que el equipo existe
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoMedicoId).orElse(null);
            if (equipo == null) {
                return ResponseEntity.badRequest().body(
                    Map.of("success", false, "error", "Equipo médico no encontrado"));
            }
            
            // Buscar la solicitud que contiene este equipo para obtener la cita
            List<Solicitud> solicitudes = solicitudRepo.findByMisEquiposContaining(equipo);
            if (solicitudes.isEmpty()) {
                return ResponseEntity.badRequest().body(
                    Map.of("success", false, "error", "No se encontró solicitud para este equipo"));
            }
            
            Solicitud solicitud = solicitudes.get(0);
            // Buscar la cita actual para esta solicitud usando el servicio
            Cita cita = null;
            if (citaId != null) {
                cita = citaRepo.findById(citaId).orElse(null);
                if (cita == null) {
                    return ResponseEntity.badRequest().body(Map.of("success", false, "error", "Cita no encontrada"));
                }
            } else {
                cita = citaServices.getCurrentCita(solicitud); // fallback
                if (cita == null) {
                    return ResponseEntity.badRequest().body(Map.of("success", false, "error", "No hay cita actual para esta solicitud"));
                }
            }
            
            // Verificar si ya existe un reporte para este equipo en esta cita
            if (cita != null && reporteRepo.existsByCitaAndEquipoMedico(cita, equipo)) {
                return ResponseEntity.badRequest().body(
                    Map.of("success", false, "error", "Ya existe un reporte para este equipo en esta cita"));
            }

            // Crear el reporte
            Reporte reporte = new Reporte();
            reporte.setDescripcion(descripcion);
            reporte.setEncontre(encontre);
            reporte.setDeje(deje);
            reporte.setMisNotas(misNotas);
            reporte.setFecha(LocalDateTime.now());
            reporte.setEquipoMedico(equipo);
            reporte.setCita(cita); // Asignar la cita encontrada
            reporte.setSolicitud(solicitud); // Asignar la solicitud encontrada

            // Guardar el reporte primero para obtener el ID
            reporte = reporteRepo.save(reporte);

            // Procesar gastos si existen
            if (gastosData != null && !gastosData.isEmpty() && !gastosData.equals("[]")) {
                try {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    List<Map<String, Object>> gastos = mapper.readValue(gastosData, 
                        new com.fasterxml.jackson.core.type.TypeReference<List<Map<String, Object>>>() {});
                    
                    for (Map<String, Object> gastoData : gastos) {
                        Gasto gasto = new Gasto();
                        gasto.setTipoGasto((String) gastoData.get("tipoGasto"));
                        gasto.setCosto(((Number) gastoData.get("costo")).doubleValue());
                        gasto.setNombrePieza((String) gastoData.get("nombrePieza"));
                        gasto.setDescripcion((String) gastoData.get("descripcion"));
                        gasto.setReporte(reporte);
                        
                        gastoRepo.save(gasto);
                    }
                } catch (Exception e) {
                    System.err.println("Error procesando gastos: " + e.getMessage());
                }
            }

            // Procesar fotos si existen
            if (photos != null) {
                for (MultipartFile photo : photos) {
                    if (!photo.isEmpty()) {
                        Foto foto = new Foto();
                        foto.setFotoBase64(Base64.getEncoder().encodeToString(photo.getBytes()));
                        foto.setMimeType(photo.getContentType());
                        foto.setNombre(photo.getOriginalFilename());
                        foto = fotoRepo.save(foto);
                        // Asociar la foto al reporte
                        if (reporte.getImagenes() == null) {
                            reporte.setImagenes(new ArrayList<>());
                        }
                        reporte.getImagenes().add(foto);
                    }
                }
            }

            // Procesar firma del técnico
            if (firmaTecnico != null && !firmaTecnico.isEmpty()) {
                Foto firmaT = new Foto();
                firmaT.setFotoBase64(Base64.getEncoder().encodeToString(firmaTecnico.getBytes()));
                firmaT.setMimeType(firmaTecnico.getContentType());
                firmaT.setNombre("firma_tecnico_" + reporte.getCodigoReporte());
                firmaT = fotoRepo.save(firmaT);
                reporte.setFirmaTecnico(firmaT);
            }

            // Procesar firma del cliente
            if (firmaCliente != null && !firmaCliente.isEmpty()) {
                Foto firmaC = new Foto();
                firmaC.setFotoBase64(Base64.getEncoder().encodeToString(firmaCliente.getBytes()));
                firmaC.setMimeType(firmaCliente.getContentType());
                firmaC.setNombre("firma_cliente_" + reporte.getCodigoReporte());
                firmaC = fotoRepo.save(firmaC);
                reporte.setFirmaCliente(firmaC);
            }

            // Guardar el reporte actualizado
            reporte = reporteRepo.save(reporte);

            return ResponseEntity.ok(Map.of("success", true, "reporteId", reporte.getCodigoReporte()));

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(
                Map.of("success", false, "error", "Error interno del servidor: " + e.getMessage()));
        }
    }

    // Actualizar reporte existente
    @PostMapping("/api/reportes/actualizar")
    @Transactional
    @Modifying
    public ResponseEntity<Map<String, Object>> actualizarReporte(
            @RequestParam("equipoMedicoId") Long equipoMedicoId,
            @RequestParam(value = "citaId", required = false) Integer citaId,
            @RequestParam("descripcion") String descripcion,
            @RequestParam(value = "encontre", required = false) String encontre,
            @RequestParam(value = "deje", required = false) String deje,
            @RequestParam(value = "misNotas", required = false) String misNotas,
            @RequestParam(value = "gastosData", required = false) String gastosData,
            @RequestParam(value = "Photos", required = false) MultipartFile[] photos,
            @RequestParam(value = "FirTec", required = false) MultipartFile firmaTecnico,
            @RequestParam(value = "FirCli", required = false) MultipartFile firmaCliente) {
        
        try {
            System.out.println("=== DEBUG: actualizarReporte - equipoId: " + equipoMedicoId + ", citaId: " + citaId + " ===");
            
            // Buscar el reporte existente por equipo en la cita específica
            EquipoMedico equipo = equipoMedicoRepo.findById(equipoMedicoId).orElse(null);
            if (equipo == null) {
                System.out.println("ERROR: Equipo no encontrado con ID: " + equipoMedicoId);
                return ResponseEntity.badRequest().body(
                    Map.of("success", false, "error", "Equipo médico no encontrado"));
            }
            System.out.println("✓ Equipo encontrado: " + equipo.getServiceCode());

            Cita cita;
            if (citaId != null) {
                // Usar cita específica si se proporciona
                cita = citaRepo.findById(citaId).orElse(null);
                if (cita == null) {
                    System.out.println("ERROR: Cita no encontrada con ID: " + citaId);
                    return ResponseEntity.badRequest().body(
                        Map.of("success", false, "error", "Cita no encontrada"));
                }
                System.out.println("✓ Cita específica encontrada: " + cita.getCodigoCita());
            } else {
                // Fallback al método original
                List<Solicitud> solicitudes = solicitudRepo.findByMisEquiposContaining(equipo);
                if (solicitudes.isEmpty()) {
                    System.out.println("ERROR: No se encontró solicitud para el equipo: " + equipoMedicoId);
                    return ResponseEntity.badRequest().body(
                        Map.of("success", false, "error", "No se encontró solicitud para este equipo"));
                }
                
                Solicitud solicitud = solicitudes.get(0);
                System.out.println("✓ Solicitud seleccionada: " + solicitud.getCodigoSolicitud());
                
                cita = citaServices.getCurrentCita(solicitud);
                if (cita == null) {
                    System.out.println("ERROR: No se encontró cita actual para la solicitud: " + solicitud.getCodigoSolicitud());
                    return ResponseEntity.badRequest().body(
                        Map.of("success", false, "error", "No se encontró cita actual"));
                }
                System.out.println("✓ Cita obtenida: " + cita.getCodigoCita());
            }

            // Buscar el reporte específico para este equipo en esta cita
            Reporte reporte = reporteRepo.findByCitaAndEquipoMedico(cita, equipo);
            if (reporte == null) {
                System.out.println("ERROR: No se encontró reporte para equipo " + equipoMedicoId + " en cita " + cita.getCodigoCita());
                return ResponseEntity.notFound().build();
            }
            System.out.println("✓ Reporte encontrado: " + reporte.getCodigoReporte());

            // Actualizar campos
            reporte.setDescripcion(descripcion);
            reporte.setEncontre(encontre);
            reporte.setDeje(deje);
            reporte.setMisNotas(misNotas);

            // Procesar gastos - eliminar los existentes y crear nuevos
            try {
                // Eliminar gastos existentes de forma más eficiente
                gastoRepo.deleteByReporte(reporte);
                gastoRepo.flush(); // Forzar la eliminación inmediata
                
                // Crear nuevos gastos si existen
                if (gastosData != null && !gastosData.isEmpty() && !gastosData.equals("[]")) {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    List<Map<String, Object>> gastos = mapper.readValue(gastosData, 
                        new com.fasterxml.jackson.core.type.TypeReference<List<Map<String, Object>>>() {});
                    
                    for (Map<String, Object> gastoData : gastos) {
                        Gasto nuevoGasto = new Gasto();
                        nuevoGasto.setTipoGasto((String) gastoData.get("tipoGasto"));
                        nuevoGasto.setCosto(((Number) gastoData.get("costo")).doubleValue());
                        nuevoGasto.setNombrePieza((String) gastoData.get("nombrePieza"));
                        nuevoGasto.setDescripcion((String) gastoData.get("descripcion"));
                        nuevoGasto.setReporte(reporte);
                        
                        gastoRepo.save(nuevoGasto);
                    }
                }
            } catch (Exception e) {
                System.err.println("Error procesando gastos en actualización: " + e.getMessage());
                e.printStackTrace();
            }
            
            // TODO: Procesar fotos y firmas si es necesario

            reporte = reporteRepo.save(reporte);
            System.out.println("✓ SUCCESS: Reporte actualizado: " + reporte.getCodigoReporte());

            return ResponseEntity.ok(Map.of("success", true, "reporteId", reporte.getCodigoReporte()));

        } catch (Exception e) {
            System.out.println("❌ EXCEPTION en actualizarReporte: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(
                Map.of("success", false, "error", "Error interno del servidor: " + e.getMessage()));
        }
    }

    // Obtener detalle completo de un reporte por ID
    @GetMapping("/api/reportes/{reporteId}/detalle")
    public ResponseEntity<Reporte> getReporteDetalle(@PathVariable Integer reporteId) {
        try {
            Reporte reporte = reporteRepo.findById(reporteId).orElse(null);
            if (reporte == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(reporte);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}

