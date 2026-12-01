package com.ParkeoX.ParkeoX.DTO.request.permissionsDTO;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateRolePermissionsDTO {
    private List<String> permisos;
}
