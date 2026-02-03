package com.AppReclamos.AppReclamosCms.Controladores;

import com.AppReclamos.AppReclamosCms.Modelos.*;
import com.AppReclamos.AppReclamosCms.Modelos.Enums.*;
import com.AppReclamos.AppReclamosCms.Modelos.dto.ApiResponse;
import com.AppReclamos.AppReclamosCms.Servicios.interfaces.IReclamosServicios;
import com.AppReclamos.AppReclamosCms.Servicios.impl.ReporteTramaServicio;
import com.AppReclamos.AppReclamosCms.Utils.ExcelGenerator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/admin/reclamos")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", maxAge = 3600)
public class ReclamosController {

    private final IReclamosServicios reclamosSvc;
    private final ReporteTramaServicio reporteTramaServicio;

    private static final Logger log = LoggerFactory.getLogger(ReclamosController.class);

    /**
     * Obtiene los valores de los enums para los formularios del frontend
     */
    @GetMapping("/enums")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getEnums() {
        Map<String, Object> enums = new HashMap<>();
        enums.put("estados", EstadoReclamo.values());
        enums.put("etapas", GestionEtapa.values());
        enums.put("tiposDeclarante", TipoDeclarante.values());
        return ResponseEntity.ok(ApiResponse.success(enums));
    }

    /**
     * Lista todos los reclamos con filtros opcionales
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ReclamoTablaDTO>>> listar(
            @RequestParam(defaultValue = "TODOS") String estado,
            @RequestParam(defaultValue = "TODO") String buscarPor,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) Integer anio,
            @RequestParam(required = false) Integer mes) {

        List<ReclamoTablaDTO> reclamos = reclamosSvc.buscarFiltrado(estado, buscarPor, query, anio, mes);
        return ResponseEntity.ok(ApiResponse.success(reclamos));
    }

    /**
     * Obtiene un reclamo por ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReclamoDTO>> obtenerPorId(@PathVariable Integer id) {
        ReclamoDTO dto = reclamosSvc.buscarPorId(id);
        if (dto == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("El reclamo con ID " + id + " no existe."));
        }

        // Refuerzo: asegurar que presentante y afectado no sean nulos
        if (dto.getPresentante() == null) {
            dto.setPresentante(new PersonaReclamoDTO());
            log.warn("El reclamo con ID {} no tenía presentante. Se inicializó uno nuevo.", id);
        }
        if (dto.getAfectado() == null) {
            dto.setAfectado(new PersonaReclamoDTO());
            log.warn("El reclamo con ID {} no tenía afectado. Se inicializó uno nuevo.", id);
        }

        return ResponseEntity.ok(ApiResponse.success(dto));
    }

    /**
     * Obtiene la estructura para un nuevo reclamo
     */
    @GetMapping("/nuevo")
    public ResponseEntity<ApiResponse<ReclamoDTO>> getNuevoReclamo() {
        ReclamoDTO dto = new ReclamoDTO();
        dto.getDetalles().add(new DetalleReclamoDTO());
        dto.setGestion(new GestionReclamoDTO());
        dto.getResultados().add(new ResultadoNotificacionDTO());
        return ResponseEntity.ok(ApiResponse.success(dto));
    }

    /**
     * Guarda un nuevo reclamo o actualiza uno existente
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ReclamoDTO>> guardar(@Valid @RequestBody ReclamoDTO reclamo) {
        try {
            ReclamoDTO reclamoGuardado = reclamosSvc.guardarDesdeDTO(reclamo);
            log.info("Reclamo guardado exitosamente con ID: {}", reclamoGuardado.getIdReclamo());
            
            String mensaje = reclamo.getIdReclamo() != null 
                    ? "Reclamo actualizado correctamente" 
                    : "Reclamo creado correctamente";
            
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(mensaje, reclamoGuardado));
        } catch (Exception e) {
            log.error("Error al guardar el reclamo: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al guardar el reclamo: " + e.getMessage()));
        }
    }

    /**
     * Actualiza un reclamo existente
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ReclamoDTO>> actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody ReclamoDTO reclamo) {
        
        ReclamoDTO existente = reclamosSvc.buscarPorId(id);
        if (existente == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("El reclamo con ID " + id + " no existe."));
        }
        
        reclamo.setIdReclamo(id);
        return guardar(reclamo);
    }

    /**
     * Elimina un reclamo
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable Integer id) {
        try {
            ReclamoDTO existente = reclamosSvc.buscarPorId(id);
            if (existente == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("El reclamo con ID " + id + " no existe."));
            }
            
            reclamosSvc.eliminarPorId(id);
            log.info("Reclamo con ID {} eliminado correctamente.", id);
            return ResponseEntity.ok(ApiResponse.success("Reclamo eliminado correctamente"));
        } catch (Exception e) {
            log.error("Error al intentar eliminar el reclamo con ID {}: ", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al eliminar el reclamo. Es posible que tenga datos asociados."));
        }
    }

    /**
     * Exporta los reclamos a Excel
     */
    @GetMapping("/exportar")
    public ResponseEntity<InputStreamResource> exportarReclamosAExcel(
            @RequestParam(defaultValue = "TODOS") String estado,
            @RequestParam(defaultValue = "TODO") String buscarPor,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) Integer anio,
            @RequestParam(required = false) Integer mes) throws IOException {

        List<ReclamoTablaDTO> reclamos = reclamosSvc.buscarFiltrado(estado, buscarPor, query, anio, mes);
        ByteArrayInputStream in = ExcelGenerator.reclamosToExcel(reclamos);

        HttpHeaders headers = new HttpHeaders();
        String fecha = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        headers.add("Content-Disposition", "attachment; filename=reclamos_" + fecha + ".xlsx");

        return ResponseEntity
                .ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(new InputStreamResource(in));
    }

    /**
     * Importa reclamos desde un archivo Excel
     */
    @PostMapping("/importar")
    public ResponseEntity<ApiResponse<Void>> importarReclamosDesdeExcel(@RequestParam("archivo") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Por favor, seleccione un archivo para subir."));
        }

        try {
            reclamosSvc.procesarTrama(file);
            log.info("Trama de reclamos procesada exitosamente");
            return ResponseEntity.ok(ApiResponse.success("Trama de reclamos procesada exitosamente."));
        } catch (Exception e) {
            log.error("Error al procesar el archivo: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al procesar el archivo: " + e.getMessage()));
        }
    }

    /**
     * Genera un archivo TXT con la trama de reclamos
     */
    @GetMapping("/generarTrama")
    public ResponseEntity<ByteArrayResource> generarTramaTxt(
            @RequestParam(value = "estado", defaultValue = "TODOS") String estado,
            @RequestParam(value = "buscarPor", defaultValue = "TODO") String buscarPor,
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mes", required = false) Integer mes) {

        try {
            ByteArrayResource recurso = reporteTramaServicio.generarTramaTxt(estado, buscarPor, query, anio, mes);
            String nombreArchivo = reporteTramaServicio.generarNombreArchivo();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreArchivo + "\"")
                    .header(HttpHeaders.CONTENT_TYPE, "text/plain; charset=UTF-8")
                    .body(recurso);

        } catch (Exception e) {
            log.error("Error al generar la trama TXT", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
