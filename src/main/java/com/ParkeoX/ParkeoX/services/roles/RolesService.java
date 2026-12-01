package com.ParkeoX.ParkeoX.services.roles;

import com.ParkeoX.ParkeoX.services.permissions.IPermissionService;
import com.ParkeoX.ParkeoX.constants.PermissionConstants;
import com.ParkeoX.ParkeoX.DTO.request.rolesDTO.RolesDTO;
import com.ParkeoX.ParkeoX.exceptions.NotFoundException;
import com.ParkeoX.ParkeoX.mappers.Mapper;
import com.ParkeoX.ParkeoX.models.Roles;
import com.ParkeoX.ParkeoX.repository.rolesRepository.RolesRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RolesService implements IRolesService {

    private final RolesRepository repo;
    private final IPermissionService permissionService;

    @Override
    public List<RolesDTO> findAll() {
        return repo.findAll().stream().map(Mapper::toDTO).toList();
    }

    @Override
    public RolesDTO createRol(RolesDTO rolesDTO) {

        String nombre = nombreValido(rolesDTO.getRol());
        if (repo.findByRol(nombre).isPresent()) throw new RuntimeException("Ya existe un rol con ese nombre");

        // nace sin permisos: el SuperAdmin se los asigna en "Roles y permisos"
        Roles created = Roles.builder()
                .rol(nombre)
                .permissionsInitialized(true)
                .build();

        return  Mapper.toDTO(repo.save(created));
    }

    @Override
    public RolesDTO updateRol(Long id, RolesDTO rolesDTO) {

        //if exist

        Roles rol = repo.findById(id).orElseThrow(()-> new NotFoundException("Roles not found"));
        protegerSistema(rol, "renombrar");
        String nombre = nombreValido(rolesDTO.getRol());
        repo.findByRol(nombre).filter(otro -> !otro.getId().equals(id)).ifPresent(otro -> {
            throw new RuntimeException("Ya existe un rol con ese nombre");
        });
        rol.setRol(nombre);
        permissionService.limpiarCache();

        return  Mapper.toDTO(repo.save(rol));

    }

    @Override
    public void deleteRol(Long id) {

        Roles rol = repo.findById(id).orElseThrow(()-> new NotFoundException("Roles not found to delete"));
        protegerSistema(rol, "eliminar");

        repo.deleteById(id);
        permissionService.limpiarCache();

    }

    /**
     * Nombre en MAYUSCULAS, sin espacios ni puntos (los puntos distinguen los permisos de los roles
     * en las autoridades de Spring Security). Ej.: SUPERVISOR, CAJERO_NOCHE.
     */
    private String nombreValido(String rol) {
        String nombre = rol == null ? "" : rol.trim().toUpperCase().replace(' ', '_');
        if (!nombre.matches("^[A-Z][A-Z0-9_]{2,29}$")) {
            throw new RuntimeException("El nombre del rol debe tener entre 3 y 30 caracteres: letras, numeros o guion bajo, empezando por una letra");
        }
        return nombre;
    }

    private void protegerSistema(Roles rol, String accion) {
        if (PermissionConstants.ROLES_SISTEMA.contains(rol.getRol())) {
            throw new RuntimeException("No se puede " + accion + " el rol " + rol.getRol() + ": es un rol del sistema");
        }
    }
}
