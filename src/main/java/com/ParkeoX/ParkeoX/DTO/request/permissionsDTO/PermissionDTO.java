package com.ParkeoX.ParkeoX.DTO.request.permissionsDTO;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PermissionDTO {
    private String code;
    private String module;
    private String description;
}
