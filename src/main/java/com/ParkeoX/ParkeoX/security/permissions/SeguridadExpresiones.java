package com.ParkeoX.ParkeoX.security.permissions;

import com.ParkeoX.ParkeoX.repository.usersRepository.UsersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Expresiones de apoyo para @PreAuthorize.
 * Ej.: @PreAuthorize("hasAuthority('personal.editar') or @seguridad.esMismoUsuario(#cedula, authentication)")
 */
@Component("seguridad")
@RequiredArgsConstructor
public class SeguridadExpresiones {

    private final UsersRepository usersRepository;

    /** true si la cedula corresponde al usuario autenticado (editar su propio perfil). */
    public boolean esMismoUsuario(String cedula, Authentication authentication) {
        if (cedula == null || authentication == null) return false;
        return usersRepository.findByCedula(cedula)
                .map(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(authentication.getName()))
                .orElse(false);
    }
}
