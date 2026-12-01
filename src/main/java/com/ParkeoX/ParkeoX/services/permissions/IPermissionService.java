package com.ParkeoX.ParkeoX.services.permissions;

import com.ParkeoX.ParkeoX.DTO.request.permissionsDTO.PermissionDTO;
import com.ParkeoX.ParkeoX.DTO.request.permissionsDTO.RolePermissionsDTO;

import java.util.List;
import java.util.Set;

public interface IPermissionService {

    List<PermissionDTO> catalogo();

    List<RolePermissionsDTO> rolesConPermisos();

    RolePermissionsDTO actualizarPermisos(Long roleId, List<String> permisos);

    /** Permisos efectivos de un rol (SUPERADMIN = todos). Cacheado en memoria. */
    Set<String> permisosDeRol(String rol);

    /** Descarta la cache (p. ej. al renombrar o eliminar un rol). */
    void limpiarCache();
}
