package com.ParkeoX.ParkeoX.DTO.request.activityLogDTO;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class ActivityLogResponseDTO {
    private Long id;
    private Long userId;
    private String userEmail;
    private String userName;
    private String role;
    private String companyNit;
    private String action;
    private String resource;
    private String method;
    private String path;
    private Integer statusCode;
    private boolean success;
    private String ipAddress;
    private String userAgent;
    private String details;
    private LocalDateTime createdAt;
}
