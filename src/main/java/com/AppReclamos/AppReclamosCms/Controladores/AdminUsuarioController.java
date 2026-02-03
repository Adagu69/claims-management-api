package com.AppReclamos.AppReclamosCms.Controladores;


import com.AppReclamos.AppReclamosCms.Modelos.Roles;
import com.AppReclamos.AppReclamosCms.Modelos.Usuarios;
import com.AppReclamos.AppReclamosCms.Modelos.dto.ApiResponse;
import com.AppReclamos.AppReclamosCms.Modelos.dto.UsuarioDTO;
import com.AppReclamos.AppReclamosCms.Servicios.interfaces.IRolServicio;
import com.AppReclamos.AppReclamosCms.Servicios.interfaces.IUsuarioServicios;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/usuarios")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AdminUsuarioController {

    private static final Logger logger = LoggerFactory.getLogger(AdminUsuarioController.class);

    @Autowired
    private IUsuarioServicios usuarioServicios;

    @Autowired
    private IRolServicio rolServicio;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UsuarioDTO>>> listarUsuarios() {
        List<UsuarioDTO> usuarios = usuarioServicios.listarTodos().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(usuarios));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UsuarioDTO>> obtenerUsuario(@PathVariable Integer id) {
        try {
            Usuarios usuario = usuarioServicios.obtenerPorId(id);
            if (usuario == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(ApiResponse.success(convertToDTO(usuario)));
        } catch (Exception e) {
            logger.error("Error al obtener usuario con ID {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al obtener el usuario"));
        }
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UsuarioDTO>> crearUsuario(@Valid @RequestBody UsuarioDTO usuarioDTO) {
        try {
            Usuarios usuario = convertToEntity(usuarioDTO);
            usuario.setActivo(true);
            usuario.setFechaRegistro(LocalDate.now());
            
            if (usuarioDTO.getPassword() == null || usuarioDTO.getPassword().isBlank()) {
                usuario.setContraseña(passwordEncoder.encode("123456"));
            } else {
                usuario.setContraseña(passwordEncoder.encode(usuarioDTO.getPassword()));
            }
            
            Usuarios guardado = usuarioServicios.guardar(usuario);
            logger.info("Usuario creado exitosamente con ID: {}", guardado.getIdUsuario());
            
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success("Usuario creado exitosamente", convertToDTO(guardado)));
        } catch (Exception e) {
            logger.error("Error al crear usuario: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al crear el usuario: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UsuarioDTO>> actualizarUsuario(
            @PathVariable Integer id,
            @Valid @RequestBody UsuarioDTO usuarioDTO) {
        try {
            Usuarios existente = usuarioServicios.obtenerPorId(id);
            if (existente == null) {
                return ResponseEntity.notFound().build();
            }
            
            existente.setNombre(usuarioDTO.getNombre());
            existente.setEmail(usuarioDTO.getEmail());
            
            if (usuarioDTO.getRolId() != null) {
                Roles rol = rolServicio.obtenerPorId(usuarioDTO.getRolId());
                existente.setRol(rol);
            }
            
            if (usuarioDTO.getPassword() != null && !usuarioDTO.getPassword().isBlank()) {
                existente.setContraseña(passwordEncoder.encode(usuarioDTO.getPassword()));
            }
            
            Usuarios actualizado = usuarioServicios.guardar(existente);
            logger.info("Usuario con ID {} actualizado exitosamente", id);
            
            return ResponseEntity.ok(ApiResponse.success("Usuario actualizado exitosamente", convertToDTO(actualizado)));
        } catch (Exception e) {
            logger.error("Error al actualizar usuario con ID {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al actualizar el usuario"));
        }
    }

    @PatchMapping("/{id}/desactivar")
    public ResponseEntity<ApiResponse<UsuarioDTO>> desactivar(@PathVariable Integer id) {
        try {
            Usuarios u = usuarioServicios.obtenerPorId(id);
            if (u == null) {
                return ResponseEntity.notFound().build();
            }
            u.setActivo(false);
            Usuarios actualizado = usuarioServicios.guardar(u);
            logger.info("Usuario con ID {} desactivado", id);
            return ResponseEntity.ok(ApiResponse.success("Usuario desactivado exitosamente", convertToDTO(actualizado)));
        } catch (Exception e) {
            logger.error("Error al desactivar usuario: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al desactivar el usuario"));
        }
    }

    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<ApiResponse<UsuarioDTO>> reactivar(@PathVariable Integer id) {
        try {
            Usuarios u = usuarioServicios.obtenerPorId(id);
            if (u == null) {
                return ResponseEntity.notFound().build();
            }
            u.setActivo(true);
            Usuarios actualizado = usuarioServicios.guardar(u);
            logger.info("Usuario con ID {} reactivado", id);
            return ResponseEntity.ok(ApiResponse.success("Usuario reactivado exitosamente", convertToDTO(actualizado)));
        } catch (Exception e) {
            logger.error("Error al reactivar usuario: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al reactivar el usuario"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable Integer id) {
        try {
            Usuarios usuario = usuarioServicios.obtenerPorId(id);
            if (usuario == null) {
                return ResponseEntity.notFound().build();
            }
            // Soft delete - solo desactivamos
            usuario.setActivo(false);
            usuarioServicios.guardar(usuario);
            logger.info("Usuario con ID {} eliminado (soft delete)", id);
            return ResponseEntity.ok(ApiResponse.success("Usuario eliminado exitosamente"));
        } catch (Exception e) {
            logger.error("Error al eliminar usuario: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Error al eliminar el usuario"));
        }
    }

    @GetMapping("/roles")
    public ResponseEntity<ApiResponse<List<Roles>>> listarRoles() {
        List<Roles> roles = rolServicio.listarRoles();
        return ResponseEntity.ok(ApiResponse.success(roles));
    }

    // --- Métodos de conversión ---
    private UsuarioDTO convertToDTO(Usuarios usuario) {
        return UsuarioDTO.builder()
                .id(usuario.getIdUsuario())
                .nombre(usuario.getNombre())
                .email(usuario.getEmail())
                .rolId(usuario.getRol() != null ? usuario.getRol().getIdRol() : null)
                .rolNombre(usuario.getRol() != null ? usuario.getRol().getNombre() : null)
                .fechaRegistro(usuario.getFechaRegistro())
                .activo(usuario.isActivo())
                .build();
    }

    private Usuarios convertToEntity(UsuarioDTO dto) {
        Usuarios usuario = new Usuarios();
        usuario.setNombre(dto.getNombre());
        usuario.setEmail(dto.getEmail());
        if (dto.getRolId() != null) {
            Roles rol = rolServicio.obtenerPorId(dto.getRolId());
            usuario.setRol(rol);
        }
        return usuario;
    }
}
