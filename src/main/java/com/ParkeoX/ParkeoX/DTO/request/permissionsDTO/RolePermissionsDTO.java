package com.ParkeoX.ParkeoX.DTO.request.permissionsDTO;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RolePermissionsDTO {
    private Long id;
    private String rol;
    /** false para SUPERADMIN: siempre tiene todos los permisos. */
    private boolean editable;
    private List<String> permisos;
}
