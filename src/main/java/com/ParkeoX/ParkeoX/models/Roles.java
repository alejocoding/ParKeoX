package com.ParkeoX.ParkeoX.models;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "role")
@Builder
public class Roles {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private  Long id;
    private  String rol;
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;


    /** Permisos asignados al rol (el SUPERADMIN los tiene todos sin necesidad de asignarlos). */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "role_permission",
            joinColumns = @JoinColumn(name = "role_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"))
    @Builder.Default
    private Set<Permission> permissions = new HashSet<>();

    /** true cuando ya se asignaron los permisos por defecto (no se reasignan si el SuperAdmin los quito). */
    private Boolean permissionsInitialized;
}
