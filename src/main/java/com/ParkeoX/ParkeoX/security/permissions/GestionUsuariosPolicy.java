package com.ParkeoX.ParkeoX.security.permissions;

import com.ParkeoX.ParkeoX.DTO.request.usersDTO.UserRequestDTO;
import com.ParkeoX.ParkeoX.constants.PermissionConstants;
import com.ParkeoX.ParkeoX.models.Company;
import com.ParkeoX.ParkeoX.models.Roles;
import com.ParkeoX.ParkeoX.models.Users;
import com.ParkeoX.ParkeoX.repository.rolesRepository.RolesRepository;
import com.ParkeoX.ParkeoX.repository.usersRepository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Limites de la gestion de usuarios para quien NO es SUPERADMIN (ADMIN o cualquier rol con
 * permisos de personal):
 *  - solo ve y gestiona usuarios de su propia empresa;
 *  - no puede mover usuarios a otra empresa;
 *  - no puede crear, editar, eliminar ni asignar el rol SUPERADMIN;
 *  - no puede eliminarse a si mismo.
 * El SUPERADMIN no tiene limites. Las violaciones responden 403.
 */
@Component
@RequiredArgsConstructor
public class GestionUsuariosPolicy {

    private final UsersRepository usersRepository;
    private final RolesRepository rolesRepository;
    private final AlcanceEmpresa alcance;

    private boolean esSuperAdmin(Authentication auth) { return alcance.esSuperAdmin(auth); }
    private Users actor(Authentication auth) { return alcance.actor(auth); }

    /** Listar usuarios de una empresa: solo la propia. */
    public void validarVerEmpresa(String nit, Authentication auth) {
        alcance.exigirNit(nit, auth);
    }

    /** Crear: el usuario nuevo queda siempre en la empresa de quien lo crea. */
    public void validarCrear(UserRequestDTO dto, Authentication auth) {
        if (esSuperAdmin(auth)) return;
        dto.setCompany(empresaDe(actor(auth)).getId());
        validarRolAsignable(dto.getRole());
    }

    /** Editar: el usuario debe ser de la misma empresa y no puede cambiar de empresa ni volverse SUPERADMIN. */
    public void validarEditar(String cedula, UserRequestDTO dto, Authentication auth) {
        if (esSuperAdmin(auth)) return;
        Users actor = actor(auth);
        usersRepository.findByCedula(cedula).ifPresent(objetivo -> validarObjetivo(actor, objetivo));
        dto.setCompany(null);
        validarRolAsignable(dto.getRole());
    }

    /** Eliminar: misma empresa, no SUPERADMIN y nunca a si mismo. */
    public void validarEliminar(String cedula, Authentication auth) {
        if (esSuperAdmin(auth)) return;
        Users actor = actor(auth);
        usersRepository.findByCedula(cedula).ifPresent(objetivo -> {
            if (Objects.equals(objetivo.getId(), actor.getId())) {
                throw new AccessDeniedException("No puedes eliminar tu propio usuario");
            }
            validarObjetivo(actor, objetivo);
        });
    }

    private void validarObjetivo(Users actor, Users objetivo) {
        if (objetivo.getRole() != null && PermissionConstants.SUPERADMIN.equals(objetivo.getRole().getRol())) {
            throw new AccessDeniedException("No puedes gestionar a un SuperAdministrador");
        }
        Company propia = empresaDe(actor);
        if (objetivo.getCompany() == null || !Objects.equals(objetivo.getCompany().getId(), propia.getId())) {
            throw new AccessDeniedException("Solo puedes gestionar el personal de tu empresa");
        }
    }

    private void validarRolAsignable(Long roleId) {
        if (roleId == null) return;
        String rol = rolesRepository.findById(roleId).map(Roles::getRol).orElse(null);
        if (PermissionConstants.SUPERADMIN.equals(rol)) {
            throw new AccessDeniedException("No puedes asignar el rol SUPERADMIN");
        }
    }

    private Company empresaDe(Users actor) {
        if (actor.getCompany() == null) {
            throw new AccessDeniedException("Tu usuario no pertenece a ninguna empresa");
        }
        return actor.getCompany();
    }
}
