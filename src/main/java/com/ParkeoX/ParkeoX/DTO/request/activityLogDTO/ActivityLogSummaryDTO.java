package com.ParkeoX.ParkeoX.DTO.request.activityLogDTO;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class ActivityLogSummaryDTO {
    private long total;
    private long failed;
    private long logins;
    private long failedLogins;
    private List<ActivityCountDTO> byAction;
    private List<ActivityCountDTO> topUsers;
}
