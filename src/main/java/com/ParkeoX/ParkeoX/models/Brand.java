package com.ParkeoX.ParkeoX.models;

import jakarta.persistence.*;
import lombok.*;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "brand")
@Builder

public class Brand {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Antes el campo se llamaba "Brand" (con mayuscula): Spring Data no lo resolvia al ordenar
    // y el listado fallaba. Se conserva la columna "brand" para no tocar los datos existentes.
    @Column(name = "brand", nullable = false, unique = true)
    private String name;


}
