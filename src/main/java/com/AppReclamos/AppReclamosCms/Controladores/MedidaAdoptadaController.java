package com.AppReclamos.AppReclamosCms.Controladores;

import com.AppReclamos.AppReclamosCms.Modelos.Enums.NaturalezaMedida;
import com.AppReclamos.AppReclamosCms.Modelos.Enums.ProcesoMedida;
import com.AppReclamos.AppReclamosCms.Modelos.MedidaDTO;
import com.AppReclamos.AppReclamosCms.Modelos.ReclamoDTO;
import com.AppReclamos.AppReclamosCms.Modelos.dto.ApiResponse;
import com.AppReclamos.AppReclamosCms.Servicios.interfaces.IMedidaAdoptadaServicio;
import com.AppReclamos.AppReclamosCms.Servicios.interfaces.IReclamosServicios;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/medidas")
@CrossOrigin(origins = "*", maxAge = 3600)
public class MedidaAdoptadaController {

    @Autowired
    private IMedidaAdoptadaServicio medidaService;

    @Autowired
    private IReclamosServicios reclamoService;

    private static final Logger log = LoggerFactory.getLogger(MedidaAdoptadaController.class);

    /**
     * Obtiene los valores de los enums para las medidas
     */
    @GetMapping("/enums")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getEnums() {
        Map<String, Object> enums = new HashMap<>();
        enums.put("naturalezas", NaturalezaMedida.values());
        enums.put("procesos", ProcesoMedida.values());
        return ResponseEntity.ok(ApiResponse.success(enums));
    }

    /**
     * Lista todas las medidas de un reclamo específico
     */
    @GetMapping("/reclamo/{reclamoId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verMedidasPorReclamo(@PathVariable Integer reclamoId) {
        ReclamoDTO reclamo = reclamoService.buscarPorId(reclamoId);
        if (reclamo == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Reclamo no encontrado con ID: " + reclamoId));
        }
        
        List<MedidaDTO> listaMedidas = medidaService.findByReclamoId(reclamoId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("reclamo", reclamo);
        response.put("medidas", listaMedidas);
        
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Obtiene una medida por su ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MedidaDTO>> obtenerMedida(@PathVariable("id") Integer id) {
        MedidaDTO medida = medidaService.findById(id);
        if (medida != null) {
            return ResponseEntity.ok(ApiResponse.success(medida));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Medida no encontrada con ID: " + id));
    }

    /**
     * Crea una nueva medida
     */
    @PostMapping
    public ResponseEntity<ApiResponse<MedidaDTO>> crearMedida(@Valid @RequestBody MedidaDTO medidaDTO) {
        // Validación de fechas
        String errorFechas = validarFechas(medidaDTO);
        if (errorFechas != null) {
            return ResponseEntity.badRequest().body(ApiResponse.error(errorFechas));
        }

        try {
            MedidaDTO guardada = medidaService.save(medidaDTO);
            log.info("Medida creada exitosamente con ID: {}", guardada.getId());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success("Medida guardada correctamente", guardada));
        } catch (Exception e) {
            log.error("Error al crear la medida: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al guardar la medida: " + e.getMessage()));
        }
    }

    /**
     * Actualiza una medida existente
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MedidaDTO>> actualizarMedida(
            @PathVariable("id") Integer id,
            @Valid @RequestBody MedidaDTO medidaDTO) {
        
        MedidaDTO existente = medidaService.findById(id);
        if (existente == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Medida no encontrada con ID: " + id));
        }

        // Validación de fechas
        String errorFechas = validarFechas(medidaDTO);
        if (errorFechas != null) {
            return ResponseEntity.badRequest().body(ApiResponse.error(errorFechas));
        }

        try {
            medidaDTO.setId(id);
            MedidaDTO actualizada = medidaService.save(medidaDTO);
            log.info("Medida con ID {} actualizada correctamente", id);
            return ResponseEntity.ok(ApiResponse.success("Medida actualizada correctamente", actualizada));
        } catch (Exception e) {
            log.error("Error al actualizar la medida: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al actualizar la medida: " + e.getMessage()));
        }
    }

    /**
     * Elimina una medida
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> eliminarMedida(@PathVariable("id") Integer id) {
        try {
            MedidaDTO existente = medidaService.findById(id);
            if (existente == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("Medida no encontrada con ID: " + id));
            }
            
            medidaService.delete(id);
            log.info("Medida con ID {} eliminada correctamente", id);
            return ResponseEntity.ok(ApiResponse.success("Medida eliminada correctamente"));
        } catch (Exception e) {
            log.error("Error al eliminar la medida: ", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al eliminar la medida: " + e.getMessage()));
        }
    }

    /**
     * Valida las fechas de la medida
     */
    private String validarFechas(MedidaDTO medidaDTO) {
        LocalDate fechaInicio = medidaDTO.getFechaInicioAsLocalDate();
        LocalDate fechaCulminacion = medidaDTO.getFechaCulminacionAsLocalDate();

        if (fechaInicio != null && fechaCulminacion != null) {
            if (fechaCulminacion.isBefore(fechaInicio)) {
                return "La fecha de culminación no puede ser anterior a la de inicio.";
            }
        }
        return null;
    }
}
