package com.AppReclamos.AppReclamosCms.Servicios.interfaces;

import com.AppReclamos.AppReclamosCms.Modelos.Roles;

import java.util.List;

public interface IRolServicio {
    List<Roles> listarRoles();
    Roles obtenerPorId(Integer id);
}
