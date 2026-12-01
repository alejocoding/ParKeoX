package com.ParkeoX.ParkeoX.DTO.request.brandDTO;

import lombok.*;

import java.util.List;

/** Resultado del cargue masivo de marcas (o de su simulacion). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BrandImportResultDTO {

    /** true si solo se valido, sin guardar. */
    private boolean simulacion;
    private int total;
    /** Filas validas (en simulacion: las que se crearian). */
    private int creadas;
    private List<Fila> filas;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Fila {
        /** Numero de fila en el archivo (para que el usuario la ubique). */
        private Integer fila;
        private String nombre;
        /** CREADA | VALIDA | REPETIDA_ARCHIVO | YA_EXISTE | INVALIDA */
        private String estado;
        private String motivo;
    }
}
