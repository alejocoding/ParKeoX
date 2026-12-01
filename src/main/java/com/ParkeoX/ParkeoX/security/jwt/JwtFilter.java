package com.ParkeoX.ParkeoX.security.jwt;

import java.util.ArrayList;

import com.ParkeoX.ParkeoX.repository.usersRepository.UsersRepository;
import com.ParkeoX.ParkeoX.services.permissions.IPermissionService;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor

public class JwtFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final IPermissionService permissionService;
    private final UsersRepository usersRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        try {
            String email = jwtService.extractUsername(token);

            if (email != null) {
                // Sesión única: el token debe pertenecer a la sesión vigente del usuario.
                // Si hubo un login más reciente (u otro cierre), este token queda inválido.
                String sid = jwtService.extractSessionId(token);
                String vigente = usersRepository.findSessionIdByEmail(email).orElse(null);
                if (sid == null || !sid.equals(vigente)) {
                    rechazarSesion(response, vigente != null);
                    return;
                }

                String rol = jwtService.extractRole(token);
                // Rol + permisos vigentes del rol: se leen en cada peticion (con cache), asi un cambio
                // hecho por el SuperAdmin aplica de inmediato sin esperar a un nuevo login.
                List<GrantedAuthority> authorities = new ArrayList<>();
                if (rol != null) {
                    authorities.add(new SimpleGrantedAuthority(rol));
                    permissionService.permisosDeRol(rol).forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));
                }

                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(email, null, authorities);

                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        } catch (JwtException | IllegalArgumentException e) {
            // Token invalido, manipulado o expirado: se sigue sin autenticar,
            // Spring Security respondera 401/403 en lugar de reventar con un error sin capturar.
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 401 con un código que el frontend usa para explicar por qué se cerró la sesión.
     * Los encabezados CORS ya los puso el CorsFilter de Spring Security, que corre antes.
     */
    private void rechazarSesion(HttpServletResponse response, boolean reemplazada) throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(reemplazada
                ? "{\"codigo\":\"SESION_REEMPLAZADA\",\"message\":\"Tu cuenta inició sesión en otro dispositivo o navegador.\"}"
                : "{\"codigo\":\"SESION_CERRADA\",\"message\":\"Tu sesión fue cerrada. Inicia sesión nuevamente.\"}");
    }
}
