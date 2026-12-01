package com.ParkeoX.ParkeoX.controllers.brand;

import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportResultDTO;
import com.ParkeoX.ParkeoX.services.brand.IBrandService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/** Catalogo global de marcas. Leer: cualquier sesion. Modificar: permisos marcas.* */
@RestController
@RequestMapping("/basics/brand")
@RequiredArgsConstructor
public class BrandController {

    private final IBrandService brandService;

    @GetMapping
    public ResponseEntity<List<BrandDTO>> findAll() {
        return ResponseEntity.ok(brandService.findAll());
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('marcas.crear','SUPERADMIN')")
    public ResponseEntity<BrandDTO> create(@RequestBody BrandDTO dto) {
        BrandDTO creada = brandService.create(dto);
        return ResponseEntity.created(URI.create("/basics/brand/" + creada.getId())).body(creada);
    }

    /**
     * Cargue masivo desde Excel (el frontend lee el archivo y envia las filas).
     * simular=true solo valida y devuelve el estado de cada fila, sin guardar.
     */
    @PostMapping("/importar")
    @PreAuthorize("hasAnyAuthority('marcas.crear','SUPERADMIN')")
    public ResponseEntity<BrandImportResultDTO> importar(@RequestBody BrandImportRequestDTO request,
                                                         @RequestParam(defaultValue = "false") boolean simular) {
        return ResponseEntity.ok(brandService.importar(request, simular));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('marcas.editar','SUPERADMIN')")
    public ResponseEntity<BrandDTO> update(@PathVariable Long id, @RequestBody BrandDTO dto) {
        return ResponseEntity.ok(brandService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('marcas.eliminar','SUPERADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        brandService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
