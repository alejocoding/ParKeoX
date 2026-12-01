package com.ParkeoX.ParkeoX.DTO.request.activityLogDTO;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class ActivityLogFilterDTO {
    private String email;
    private String action;
    private String resource;
    private Boolean success;
    private String companyNit;
    private LocalDateTime from;
    private LocalDateTime to;
}
