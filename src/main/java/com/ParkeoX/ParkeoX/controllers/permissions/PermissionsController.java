package com.ParkeoX.ParkeoX.controllers.permissions;

import com.ParkeoX.ParkeoX.DTO.request.permissionsDTO.PermissionDTO;
import com.ParkeoX.ParkeoX.DTO.request.permissionsDTO.RolePermissionsDTO;
import com.ParkeoX.ParkeoX.DTO.request.permissionsDTO.UpdateRolePermissionsDTO;
import com.ParkeoX.ParkeoX.services.permissions.IPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@RestController
@RequestMapping("/basics/permissions")
@RequiredArgsConstructor
public class PermissionsController {

    private final IPermissionService permissionService;

    /** Permisos del usuario autenticado (el frontend los usa para menus y botones). */
    @GetMapping("/me")
    public ResponseEntity<Set<String>> misPermisos(Authentication authentication) {
        Set<String> codigos = new TreeSet<>();
        for (GrantedAuthority a : authentication.getAuthorities()) {
            if (a.getAuthority().contains(".")) codigos.add(a.getAuthority());
        }
        return ResponseEntity.ok(codigos);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<List<PermissionDTO>> catalogo() {
        return ResponseEntity.ok(permissionService.catalogo());
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<List<RolePermissionsDTO>> roles() {
        return ResponseEntity.ok(permissionService.rolesConPermisos());
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<RolePermissionsDTO> actualizar(@PathVariable Long id, @RequestBody UpdateRolePermissionsDTO dto) {
        return ResponseEntity.ok(permissionService.actualizarPermisos(id, dto.getPermisos()));
    }
}
