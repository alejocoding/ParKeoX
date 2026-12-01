package com.ParkeoX.ParkeoX.repository.activityLogRepository;

import com.ParkeoX.ParkeoX.models.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long>, JpaSpecificationExecutor<ActivityLog> {

    @Modifying
    @Transactional
    @Query("DELETE FROM ActivityLog a WHERE a.createdAt < :limit")
    int deleteOlderThan(@Param("limit") LocalDateTime limit);
}
