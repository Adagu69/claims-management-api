package com.AppReclamos.AppReclamosCms.Controladores;

import com.AppReclamos.AppReclamosCms.Modelos.Usuarios;
import com.AppReclamos.AppReclamosCms.Modelos.dto.ApiResponse;
import com.AppReclamos.AppReclamosCms.Modelos.dto.UsuarioDTO;
import com.AppReclamos.AppReclamosCms.Repositorios.UsuarioRepositorio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
@CrossOrigin(origins = "*", maxAge = 3600)
public class UserController {

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    /**
     * Obtiene el perfil del usuario autenticado
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UsuarioDTO>> getProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        
        return usuarioRepositorio.findByEmail(email)
                .map(usuario -> {
                    UsuarioDTO dto = UsuarioDTO.builder()
                            .id(usuario.getIdUsuario())
                            .nombre(usuario.getNombre())
                            .email(usuario.getEmail())
                            .rolId(usuario.getRol() != null ? usuario.getRol().getIdRol() : null)
                            .rolNombre(usuario.getRol() != null ? usuario.getRol().getNombre() : null)
                            .fechaRegistro(usuario.getFechaRegistro())
                            .activo(usuario.isActivo())
                            .build();
                    return ResponseEntity.ok(ApiResponse.success(dto));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Dashboard del usuario con estadísticas básicas
     */
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        
        return usuarioRepositorio.findByEmail(email)
                .map(usuario -> {
                    Map<String, Object> dashboardData = new HashMap<>();
                    dashboardData.put("usuario", usuario.getNombre());
                    dashboardData.put("email", usuario.getEmail());
                    dashboardData.put("rol", usuario.getRol() != null ? usuario.getRol().getNombre() : "Sin rol");
                    dashboardData.put("mensaje", "Bienvenido al sistema de reclamos");
                    
                    return ResponseEntity.ok(ApiResponse.success(dashboardData));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
