package com.ParkeoX.ParkeoX.services.activityLog;

import com.ParkeoX.ParkeoX.models.ActivityLog;
import com.ParkeoX.ParkeoX.models.Users;
import com.ParkeoX.ParkeoX.repository.activityLogRepository.ActivityLogRepository;
import com.ParkeoX.ParkeoX.repository.usersRepository.UsersRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Persiste los registros fuera del hilo de la peticion: auditar no debe sumar latencia ni poder
 * tumbar la operacion del usuario. Es un bean aparte porque @Async solo actua al llamar a traves del proxy.
 * Sin @Transactional a proposito: si el guardado falla no debe dejar una transaccion marcada para rollback.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ActivityLogWriter {

    private final ActivityLogRepository repo;
    private final UsersRepository usersRepository;

    @Async
    public void save(ActivityLog entry) {
        try {
            if (entry.getUserEmail() != null && entry.getUserId() == null) {
                usersRepository.findWithRoleAndCompanyByEmail(entry.getUserEmail()).ifPresent(user -> fillUserData(entry, user));
            }
            repo.save(entry);
        } catch (Exception e) {
            log.error("No se pudo registrar la actividad {} {}: {}", entry.getMethod(), entry.getPath(), e.getMessage());
        }
    }

    private void fillUserData(ActivityLog entry, Users user) {
        entry.setUserId(user.getId());
        entry.setUserName(user.getName());
        entry.setRole(user.getRole().getRol());
        if (user.getCompany() != null) {
            entry.setCompanyNit(user.getCompany().getNit());
        }
    }
}
