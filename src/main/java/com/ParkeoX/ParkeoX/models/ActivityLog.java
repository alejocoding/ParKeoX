package com.ParkeoX.ParkeoX.models;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "activity_log", indexes = {
        @Index(name = "idx_activity_log_created_at", columnList = "createdAt"),
        @Index(name = "idx_activity_log_user_email", columnList = "userEmail"),
        @Index(name = "idx_activity_log_company_created", columnList = "companyNit, createdAt")
})
@Builder

public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Se guardan copias (sin llave foranea) para que el historial sobreviva
    // aunque el usuario o la compania se eliminen.
    private Long userId;
    private String userEmail;
    private String userName;
    private String role;
    private String companyNit;

    @Column(nullable = false)
    private String action;

    private String resource;

    @Column(nullable = false)
    private String method;

    @Column(nullable = false, length = 500)
    private String path;

    private Integer statusCode;

    @Column(nullable = false)
    private boolean success;

    private String ipAddress;

    @Column(length = 500)
    private String userAgent;

    @Column(length = 500)
    private String details;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
