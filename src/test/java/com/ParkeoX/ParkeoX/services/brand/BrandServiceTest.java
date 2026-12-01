package com.ParkeoX.ParkeoX.services.brand;

import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportResultDTO;
import com.ParkeoX.ParkeoX.models.Brand;
import com.ParkeoX.ParkeoX.repository.brandRepository.BrandRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Validaciones de marcas y del cargue masivo (sin base de datos). */
class BrandServiceTest {

    private BrandRepository repo;
    private BrandService service;

    @BeforeEach
    void setUp() {
        repo = mock(BrandRepository.class);
        service = new BrandService(repo);
        when(repo.findAll()).thenReturn(List.of(
                Brand.builder().id(1L).name("Toyota").build(),
                Brand.builder().id(2L).name("Citroën").build()));
        when(repo.save(any(Brand.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static BrandImportRequestDTO filas(String... nombres) {
        return new BrandImportRequestDTO(IntStream.range(0, nombres.length)
                .mapToObj(i -> new BrandImportRequestDTO.Fila(i + 2, nombres[i])).toList());
    }

    private static String estado(BrandImportResultDTO r, int indice) {
        return r.getFilas().get(indice).getEstado();
    }

    @Test
    void simulacionClasificaCadaFilaYNoGuarda() {
        BrandImportResultDTO r = service.importar(filas(
                "Mazda",          // valida
                "  TOYOTA ",      // ya existe (mayusculas/espacios)
                "citroen",        // ya existe (sin tilde)
                "Kia", "KIA",     // repetida en el archivo
                "",               // vacia
                "X",              // muy corta
                "Ford<script>",   // caracteres no permitidos
                "Mercedes-Benz",  // valida (guion permitido)
                "Mazda  "         // repetida en el archivo
        ), true);

        assertTrue(r.isSimulacion());
        assertEquals(10, r.getTotal());
        assertEquals(3, r.getCreadas()); // Mazda, Kia, Mercedes-Benz
        assertEquals("VALIDA", estado(r, 0));
        assertEquals("YA_EXISTE", estado(r, 1));
        assertEquals("YA_EXISTE", estado(r, 2));
        assertEquals("VALIDA", estado(r, 3));
        assertEquals("REPETIDA_ARCHIVO", estado(r, 4));
        assertEquals("Repetida en el archivo (fila 5)", r.getFilas().get(4).getMotivo());
        assertEquals("INVALIDA", estado(r, 5));
        assertEquals("INVALIDA", estado(r, 6));
        assertEquals("INVALIDA", estado(r, 7));
        assertEquals("VALIDA", estado(r, 8));
        assertEquals("REPETIDA_ARCHIVO", estado(r, 9));
        verify(repo, never()).saveAll(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void importacionGuardaSoloLasValidasLimpias() {
        BrandImportResultDTO r = service.importar(filas("  Renault   Trucks ", "Toyota", "Renault Trucks"), false);

        ArgumentCaptor<List<Brand>> guardadas = ArgumentCaptor.forClass(List.class);
        verify(repo).saveAll(guardadas.capture());
        assertEquals(List.of("Renault Trucks"), guardadas.getValue().stream().map(Brand::getName).toList());
        assertEquals("CREADA", estado(r, 0));
        assertEquals(1, r.getCreadas());
    }

    @Test
    void rechazaArchivoVacioYDemasiadoGrande() {
        assertThrows(RuntimeException.class, () -> service.importar(filas(), false));
        String[] muchas = IntStream.range(0, BrandService.MAX_FILAS_IMPORTACION + 1).mapToObj(i -> "M" + i).toArray(String[]::new);
        assertThrows(RuntimeException.class, () -> service.importar(filas(muchas), true));
    }

    @Test
    void crearYEditarNoPermitenRepetidosSinImportarMayusculasNiTildes() {
        assertThrows(RuntimeException.class, () -> service.create(new BrandDTO(null, "TOYOTA")));
        assertThrows(RuntimeException.class, () -> service.create(new BrandDTO(null, "Citroen")));

        when(repo.findById(1L)).thenReturn(java.util.Optional.of(Brand.builder().id(1L).name("Toyota").build()));
        // renombrar la misma marca cambiando solo mayusculas es valido
        assertEquals("TOYOTA", service.update(1L, new BrandDTO(1L, "TOYOTA")).getName());
        // pero no puede tomar el nombre de otra
        assertThrows(RuntimeException.class, () -> service.update(1L, new BrandDTO(1L, "citroën")));
    }
}
