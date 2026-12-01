package com.ParkeoX.ParkeoX.scheduled;

import com.ParkeoX.ParkeoX.repository.activityLogRepository.ActivityLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class ActivityLogCleanupJob {

    private final ActivityLogRepository activityLogRepository;

    // 0 desactiva la limpieza (se conserva todo el historial)
    @Value("${app.activity-log.retention-days:180}")
    private long retentionDays;

    @Scheduled(cron = "0 0 2 * * *")
    public void deleteOldLogs() {
        if (retentionDays <= 0) {
            return;
        }

        int deleted = activityLogRepository.deleteOlderThan(LocalDateTime.now().minusDays(retentionDays));

        if (deleted > 0) {
            log.info("Se eliminaron {} registro(s) de actividad con mas de {} dias", deleted, retentionDays);
        }
    }
}
