package com.ParkeoX.ParkeoX.controllers.activityLog;

import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogFilterDTO;
import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogResponseDTO;
import com.ParkeoX.ParkeoX.DTO.request.activityLogDTO.ActivityLogSummaryDTO;
import com.ParkeoX.ParkeoX.services.activityLog.IActivityLogService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/basics/activity-logs")
@AllArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class ActivityLogController {

    private static final String SUPERADMIN_ROLE = "SUPERADMIN";

    private final IActivityLogService activityLogService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('actividad.ver','SUPERADMIN')")
    public ResponseEntity<Page<ActivityLogResponseDTO>> getAll(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resource,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) String companyNit,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        ActivityLogFilterDTO filter = ActivityLogFilterDTO.builder()
                .email(email)
                .action(action)
                .resource(resource)
                .success(success)
                .companyNit(companyNit)
                .from(from)
                .to(to)
                .build();

        return ResponseEntity.ok(activityLogService.findAll(filter, page, size, authentication.getName(), isSuperAdmin(authentication)));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyAuthority('actividad.ver','SUPERADMIN')")
    public ResponseEntity<ActivityLogSummaryDTO> getSummary(
            Authentication authentication,
            @RequestParam(required = false) String companyNit,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        ActivityLogFilterDTO filter = ActivityLogFilterDTO.builder()
                .companyNit(companyNit)
                .from(from)
                .to(to)
                .build();

        return ResponseEntity.ok(activityLogService.summary(filter, authentication.getName(), isSuperAdmin(authentication)));
    }

    private boolean isSuperAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> SUPERADMIN_ROLE.equals(a.getAuthority()));
    }
}
