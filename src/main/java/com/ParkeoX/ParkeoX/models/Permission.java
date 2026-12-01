package com.ParkeoX.ParkeoX.models;

import jakarta.persistence.*;
import lombok.*;

/**
 * Permiso granular "modulo.accion" (p. ej. tickets.crear).
 * El catalogo lo define PermissionConstants y se sincroniza al arrancar.
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "permission")
public class Permission {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 40)
    private String module;

    @Column(nullable = false, length = 120)
    private String description;
}
