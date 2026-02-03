package com.AppReclamos.AppReclamosCms.Controladores;

import com.AppReclamos.AppReclamosCms.Modelos.Roles;
import com.AppReclamos.AppReclamosCms.Modelos.Usuarios;
import com.AppReclamos.AppReclamosCms.Modelos.dto.ApiResponse;
import com.AppReclamos.AppReclamosCms.Modelos.dto.LoginRequest;
import com.AppReclamos.AppReclamosCms.Modelos.dto.LoginResponse;
import com.AppReclamos.AppReclamosCms.Modelos.dto.RegisterRequest;
import com.AppReclamos.AppReclamosCms.Modelos.dto.UsuarioDTO;
import com.AppReclamos.AppReclamosCms.Repositorios.RolRepositorio;
import com.AppReclamos.AppReclamosCms.Repositorios.UsuarioRepositorio;
import com.AppReclamos.AppReclamosCms.Seguridad.jwt.JwtUtils;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    @Autowired
    private RolRepositorio rolRepositorio;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getEmail(),
                            loginRequest.getPassword()
                    )
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtUtils.generateJwtToken(authentication);

            Usuarios usuario = usuarioRepositorio.findByEmail(loginRequest.getEmail())
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

            if (!usuario.isActivo()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("La cuenta de usuario está desactivada"));
            }

            LoginResponse loginResponse = new LoginResponse(
                    jwt,
                    usuario.getIdUsuario(),
                    usuario.getEmail(),
                    usuario.getNombre(),
                    usuario.getRol().getNombre()
            );

            logger.info("Usuario {} autenticado exitosamente", loginRequest.getEmail());

            return ResponseEntity.ok(ApiResponse.success("Login exitoso", loginResponse));

        } catch (BadCredentialsException e) {
            logger.error("Credenciales inválidas para el usuario: {}", loginRequest.getEmail());
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Credenciales inválidas"));
        } catch (Exception e) {
            logger.error("Error durante la autenticación: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Error en el servidor durante la autenticación"));
        }
    }

    /**
     * Endpoint para registrar nuevos usuarios (público para pruebas)
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UsuarioDTO>> registerUser(@Valid @RequestBody RegisterRequest registerRequest) {
        try {
            // Verificar si el email ya existe
            if (usuarioRepositorio.findByEmail(registerRequest.getEmail()).isPresent()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("El email ya está registrado"));
            }

            // Buscar el rol (por defecto ROLE_USER si no se especifica)
            Roles rol;
            if (registerRequest.getRolId() != null) {
                rol = rolRepositorio.findById(registerRequest.getRolId())
                        .orElseThrow(() -> new RuntimeException("Rol no encontrado"));
            } else {
                // Buscar rol USER por defecto
                rol = rolRepositorio.findByNombre("ROLE_USER")
                        .orElseGet(() -> {
                            // Si no existe, buscar ROLE_ADMIN
                            return rolRepositorio.findByNombre("ROLE_ADMIN")
                                    .orElseThrow(() -> new RuntimeException("No hay roles disponibles"));
                        });
            }

            // Crear el usuario
            Usuarios usuario = new Usuarios();
            usuario.setNombre(registerRequest.getNombre());
            usuario.setEmail(registerRequest.getEmail());
            usuario.setContraseña(passwordEncoder.encode(registerRequest.getPassword()));
            usuario.setRol(rol);
            usuario.setFechaRegistro(LocalDate.now());
            usuario.setActivo(true);

            Usuarios guardado = usuarioRepositorio.save(usuario);

            UsuarioDTO response = UsuarioDTO.builder()
                    .id(guardado.getIdUsuario())
                    .nombre(guardado.getNombre())
                    .email(guardado.getEmail())
                    .rolId(guardado.getRol().getIdRol())
                    .rolNombre(guardado.getRol().getNombre())
                    .fechaRegistro(guardado.getFechaRegistro())
                    .activo(guardado.isActivo())
                    .build();

            logger.info("Usuario registrado exitosamente: {}", guardado.getEmail());

            return ResponseEntity.ok(ApiResponse.success("Usuario registrado exitosamente", response));

        } catch (Exception e) {
            logger.error("Error al registrar usuario: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Error al registrar usuario: " + e.getMessage()));
        }
    }

    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<String>> validateToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            return ResponseEntity.ok(ApiResponse.success("Token válido", authentication.getName()));
        }
        return ResponseEntity.badRequest().body(ApiResponse.error("Token inválido"));
    }
}
