package com.ParkeoX.ParkeoX.DTO.request.activityLogDTO;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class ActivityCountDTO {
    private String label;
    private long count;
}
