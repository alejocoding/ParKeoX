package com.ParkeoX.ParkeoX.services.activityLog;

import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogFilterDTO;
import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogResponseDTO;
import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogSummaryDTO;
import com.ParkeoX.ParkeoX.models.ActivityLog;
import org.springframework.data.domain.Page;

public interface IActivityLogService {

    void record(ActivityLog log);
    void recordAuthEvent(String email, String action, int statusCode, String details);
    Page<ActivityLogResponseDTO> findAll(ActivityLogFilterDTO filter, int page, int size, String callerEmail, boolean superAdmin);
    ActivityLogSummaryDTO summary(ActivityLogFilterDTO filter, String callerEmail, boolean superAdmin);
}
