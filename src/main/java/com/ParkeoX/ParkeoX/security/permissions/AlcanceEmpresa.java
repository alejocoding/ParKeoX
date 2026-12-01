package com.ParkeoX.ParkeoX.security.permissions;

import com.ParkeoX.ParkeoX.constants.PermissionConstants;
import com.ParkeoX.ParkeoX.models.Company;
import com.ParkeoX.ParkeoX.models.Users;
import com.ParkeoX.ParkeoX.repository.usersRepository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Aislamiento multiempresa: cada usuario (que no sea SUPERADMIN) solo ve y modifica
 * datos de SU empresa. La empresa se toma de la base de datos (no del token), asi un
 * cambio de NIT o un token manipulado no permiten saltarse el limite.
 * Las violaciones lanzan AccessDeniedException (403).
 */
@Component
@RequiredArgsConstructor
public class AlcanceEmpresa {

    private final UsersRepository usersRepository;

    public boolean esSuperAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> PermissionConstants.SUPERADMIN.equals(a.getAuthority()));
    }

    /** Usuario autenticado con su rol y empresa. */
    public Users actor(Authentication auth) {
        if (auth == null) throw new AccessDeniedException("Sesion no valida");
        return usersRepository.findWithRoleAndCompanyByEmail(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Sesion no valida"));
    }

    /** Empresa del usuario autenticado (403 si no pertenece a ninguna). */
    public Company empresa(Authentication auth) {
        Company c = actor(auth).getCompany();
        if (c == null) throw new AccessDeniedException("Tu usuario no pertenece a ninguna empresa");
        return c;
    }

    /** Exige que el NIT sea el de la empresa del usuario (el SUPERADMIN pasa siempre). */
    public void exigirNit(String nit, Authentication auth) {
        if (esSuperAdmin(auth)) return;
        if (nit == null || !nit.equals(empresa(auth).getNit())) {
            throw new AccessDeniedException("Solo puedes acceder a los datos de tu empresa");
        }
    }

    /** Exige que la empresa (por id) sea la del usuario (el SUPERADMIN pasa siempre). */
    public void exigirEmpresa(Company company, Authentication auth) {
        if (esSuperAdmin(auth)) return;
        if (company == null || !Objects.equals(company.getId(), empresa(auth).getId())) {
            throw new AccessDeniedException("Solo puedes acceder a los datos de tu empresa");
        }
    }
}
