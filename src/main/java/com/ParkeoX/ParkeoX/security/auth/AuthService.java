package com.ParkeoX.ParkeoX.security.auth;

import com.ParkeoX.ParkeoX.services.permissions.IPermissionService;

import com.ParkeoX.ParkeoX.constants.ActivityConstants;
import com.ParkeoX.ParkeoX.constants.StatusConstants;
import com.ParkeoX.ParkeoX.models.Licenses;
import com.ParkeoX.ParkeoX.models.Users;
import com.ParkeoX.ParkeoX.repository.licensesRepository.LicenseRepository;
import com.ParkeoX.ParkeoX.repository.statusRepository.StatusRepository;
import com.ParkeoX.ParkeoX.repository.usersRepository.UsersRepository;
import com.ParkeoX.ParkeoX.security.jwt.JwtService;
import com.ParkeoX.ParkeoX.services.activityLog.IActivityLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.JwtException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsersRepository usersRepository;
    private final LicenseRepository licenseRepository;
    private final StatusRepository statusRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final IActivityLogService activityLogService;
    private final IPermissionService permissionService;

    public ResponseEntity<?> login(AuthRequest request) {

        Optional<Users> optionalUser = usersRepository.findByEmail(request.getEmail());

        if(optionalUser.isEmpty()) {
            activityLogService.recordAuthEvent(request.getEmail(), ActivityConstants.LOGIN_FAILED, HttpStatus.UNAUTHORIZED.value(), "Usuario no encontrado");
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Credenciales incorrectas, intentelo de nuevo"));
        }

        Users user = optionalUser.get();

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            activityLogService.recordAuthEvent(user.getEmail(), ActivityConstants.LOGIN_FAILED, HttpStatus.UNAUTHORIZED.value(), "Contraseña incorrecta");
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Credenciales incorrectas, intentelo de nuevo"));
        }

        if (StatusConstants.INACTIVE_ID.equals(user.getStatus().getId())) {
            activityLogService.recordAuthEvent(user.getEmail(), ActivityConstants.LOGIN_BLOCKED, HttpStatus.FORBIDDEN.value(), "Usuario inactivo");
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponse("Usuario inactivo"));
        }

        if (user.getCompany() != null) {
            ResponseEntity<?> licenseError = validateCompanyLicense(user.getCompany().getId());
            if (licenseError != null) {
                activityLogService.recordAuthEvent(user.getEmail(), ActivityConstants.LOGIN_BLOCKED, licenseError.getStatusCode().value(), "Licencia no valida");
                return licenseError;
            }
        }

        // Sesión única: un nuevo login reemplaza la sesión anterior del mismo usuario
        // (sus tokens dejan de ser aceptados por JwtFilter).
        String sessionId = UUID.randomUUID().toString();
        user.setSessionId(sessionId);
        usersRepository.save(user);

        String token = jwtService.generateToken(
                user.getName(),
                user.getEmail(),
                user.getRole().getRol(),
                user.getStatus().getStatus(),
                user.getCompany() != null ? user.getCompany().getNit() : null,
                permissionService.permisosDeRol(user.getRole().getRol()),
                sessionId
        );

        activityLogService.recordAuthEvent(user.getEmail(), ActivityConstants.LOGIN_SUCCESS, HttpStatus.OK.value(), null);

        return ResponseEntity.ok(new AuthResponse(token));
    }

    /**
     * Cierra la sesión del token recibido (solo si sigue siendo la vigente).
     * Siempre responde 200: cerrar sesión no debe fallar desde el punto de vista del usuario.
     */
    public void logout(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return;
        try {
            String token = authHeader.substring(7);
            String email = jwtService.extractUsername(token);
            String sid = jwtService.extractSessionId(token);
            if (email != null && sid != null) {
                usersRepository.cerrarSesion(email, sid);
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            // token inválido o vencido: no hay nada que cerrar
        }
    }

    private ResponseEntity<?> validateCompanyLicense(Long companyId) {
        Optional<Licenses> latestLicense = licenseRepository.findFirstByCompany_IdOrderByEndAtDesc(companyId);

        if (latestLicense.isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponse("Tu compañía no tiene una licencia registrada. Por favor contáctate al 314 282 2521."));
        }

        Licenses license = latestLicense.get();

        if (license.getEndAt() != null && license.getEndAt().isBefore(LocalDateTime.now())) {
            if (!StatusConstants.INACTIVE_ID.equals(license.getStatus().getId())) {
                statusRepository.findById(StatusConstants.INACTIVE_ID).ifPresent(inactive -> {
                    license.setStatus(inactive);
                    licenseRepository.save(license);
                });
            }
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponse("Licencia vencida. Por favor contáctate al 314 282 2521 para renovarla."));
        }

        return null;
    }
}
