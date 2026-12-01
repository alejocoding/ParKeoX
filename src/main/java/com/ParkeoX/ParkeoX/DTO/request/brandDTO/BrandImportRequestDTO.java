package com.ParkeoX.ParkeoX.DTO.request.brandDTO;

import lombok.*;

import java.util.List;

/** Filas leidas del Excel en el frontend: numero de fila + nombre de la marca. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BrandImportRequestDTO {

    private List<Fila> filas;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Fila {
        private Integer fila;
        private String nombre;
    }
}
