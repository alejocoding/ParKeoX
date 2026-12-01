package com.ParkeoX.ParkeoX.services.permissions;

import com.ParkeoX.ParkeoX.DTO.request.permissionsDTO.PermissionDTO;
import com.ParkeoX.ParkeoX.DTO.request.permissionsDTO.RolePermissionsDTO;
import com.ParkeoX.ParkeoX.constants.PermissionConstants;
import com.ParkeoX.ParkeoX.exceptions.NotFoundException;
import com.ParkeoX.ParkeoX.models.Permission;
import com.ParkeoX.ParkeoX.models.Roles;
import com.ParkeoX.ParkeoX.repository.permissionRepository.PermissionRepository;
import com.ParkeoX.ParkeoX.repository.rolesRepository.RolesRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermissionService implements IPermissionService {

    private final PermissionRepository permissionRepository;
    private final RolesRepository rolesRepository;

    /** rol -> permisos. JwtFilter lo consulta en cada peticion; se limpia al editar permisos. */
    private final Map<String, Set<String>> cache = new ConcurrentHashMap<>();

    private static final Set<String> TODOS = PermissionConstants.CATALOGO.stream()
            .map(PermissionConstants.Def::code)
            .collect(Collectors.toUnmodifiableSet());

    /** Crea/actualiza el catalogo y asigna los permisos por defecto a los roles que aun no los tienen. */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void sincronizar() {
        for (PermissionConstants.Def def : PermissionConstants.CATALOGO) {
            Permission p = permissionRepository.findByCode(def.code())
                    .orElseGet(() -> Permission.builder().code(def.code()).build());
            p.setModule(def.module());
            p.setDescription(def.description());
            permissionRepository.save(p);
        }

        PermissionConstants.POR_DEFECTO.forEach((rol, codigos) ->
                rolesRepository.findByRol(rol).ifPresent(role -> {
                    if (Boolean.TRUE.equals(role.getPermissionsInitialized())) return;
                    role.getPermissions().addAll(permissionRepository.findByCodeIn(codigos));
                    role.setPermissionsInitialized(true);
                    rolesRepository.save(role);
                }));
        cache.clear();
    }

    @Override
    public List<PermissionDTO> catalogo() {
        return PermissionConstants.CATALOGO.stream()
                .map(d -> PermissionDTO.builder().code(d.code()).module(d.module()).description(d.description()).build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RolePermissionsDTO> rolesConPermisos() {
        return rolesRepository.findAll().stream()
                .sorted(Comparator.comparing(Roles::getId))
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public RolePermissionsDTO actualizarPermisos(Long roleId, List<String> permisos) {
        Roles role = rolesRepository.findById(roleId)
                .orElseThrow(() -> new NotFoundException("Rol no encontrado"));
        if (PermissionConstants.SUPERADMIN.equals(role.getRol())) {
            throw new RuntimeException("Los permisos del SUPERADMIN no se pueden modificar");
        }

        Set<String> pedidos = new HashSet<>(permisos == null ? List.of() : permisos);
        Set<String> invalidos = pedidos.stream().filter(c -> !TODOS.contains(c)).collect(Collectors.toSet());
        if (!invalidos.isEmpty()) {
            throw new RuntimeException("Permisos desconocidos: " + String.join(", ", invalidos));
        }

        role.getPermissions().clear();
        role.getPermissions().addAll(permissionRepository.findByCodeIn(pedidos));
        role.setPermissionsInitialized(true);
        rolesRepository.save(role);
        cache.remove(role.getRol());
        return toDTO(role);
    }

    @Override
    public Set<String> permisosDeRol(String rol) {
        if (rol == null) return Set.of();
        if (PermissionConstants.SUPERADMIN.equals(rol)) return TODOS;
        return cache.computeIfAbsent(rol, r -> Set.copyOf(rolesRepository.findPermissionCodesByRol(r)));
    }

    @Override
    public void limpiarCache() {
        cache.clear();
    }

    private RolePermissionsDTO toDTO(Roles role) {
        boolean esSuper = PermissionConstants.SUPERADMIN.equals(role.getRol());
        List<String> codigos = esSuper
                ? new ArrayList<>(TODOS)
                : role.getPermissions().stream().map(Permission::getCode).toList();
        return RolePermissionsDTO.builder()
                .id(role.getId())
                .rol(role.getRol())
                .editable(!esSuper)
                .permisos(codigos.stream().sorted().toList())
                .build();
    }
}
