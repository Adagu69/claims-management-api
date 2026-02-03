package com.AppReclamos.AppReclamosCms.Modelos.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponse {
    
    private String token;
    @Builder.Default
    private String type = "Bearer";
    private Integer id;
    private String email;
    private String nombre;
    private String rol;
    
    public LoginResponse(String token, Integer id, String email, String nombre, String rol) {
        this.token = token;
        this.type = "Bearer";
        this.id = id;
        this.email = email;
        this.nombre = nombre;
        this.rol = rol;
    }
}
