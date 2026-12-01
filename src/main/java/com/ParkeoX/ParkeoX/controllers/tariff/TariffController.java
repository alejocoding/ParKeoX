package com.ParkeoX.ParkeoX.controllers.tariff;

import com.ParkeoX.ParkeoX.repository.tariffRepository.TariffRepository;
import com.ParkeoX.ParkeoX.models.Tariff;
import com.ParkeoX.ParkeoX.exceptions.NotFoundException;
import com.ParkeoX.ParkeoX.security.permissions.AlcanceEmpresa;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import com.ParkeoX.ParkeoX.DTO.request.tariffDTO.TariffRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.tariffDTO.TariffResponseDTO;
import com.ParkeoX.ParkeoX.services.tariff.ITariffService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("basics/tariff")
@RequiredArgsConstructor

public class TariffController {

    private final ITariffService tariffService;
    private final AlcanceEmpresa alcance;
    private final TariffRepository tariffRepository;

    /** Quien no es SUPERADMIN solo toca tarifas de su empresa, y las crea/edita siempre en ella. */
    private void limitarAEmpresa(Long tariffId, TariffRequestDTO dto, Authentication auth) {
        if (alcance.esSuperAdmin(auth)) return;
        if (tariffId != null) {
            Tariff t = tariffRepository.findById(tariffId).orElseThrow(() -> new NotFoundException("Tariff not found"));
            alcance.exigirEmpresa(t.getCompany(), auth);
        }
        if (dto != null) dto.setCompany(alcance.empresa(auth).getId());
    }

    /** SUPERADMIN: todas las tarifas. Con tarifas.ver: las de su empresa. */
    @GetMapping
    @PreAuthorize("hasAnyAuthority('tarifas.ver','SUPERADMIN')")
    public ResponseEntity<List<TariffResponseDTO>> getTariffs(Authentication authentication) {
        if (!alcance.esSuperAdmin(authentication)) {
            return ResponseEntity.ok().body(tariffService.findTariffByCompany(alcance.empresa(authentication).getNit()));
        }
        return ResponseEntity.ok().body(tariffService.findAll());
    }

    // TARIFFS BY NIT
    @GetMapping("/company/{nit}")
    public ResponseEntity<List<TariffResponseDTO>> getTariff(@PathVariable String nit, Authentication authentication) {
        alcance.exigirNit(nit, authentication);
        return ResponseEntity.ok().body(tariffService.findTariffByCompany(nit));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('tarifas.crear','SUPERADMIN')")
    public ResponseEntity<TariffRequestDTO> createTariff(@RequestBody TariffRequestDTO tariffRequestDTO, Authentication authentication) {
        limitarAEmpresa(null, tariffRequestDTO, authentication);
        TariffRequestDTO create = tariffService.CreateTariff(tariffRequestDTO);
        return ResponseEntity.created(URI.create("basics/tariff/" + create.getId())).body(create);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('tarifas.editar','SUPERADMIN')")
    public ResponseEntity<TariffRequestDTO> updateTariff(@PathVariable Long id, @RequestBody TariffRequestDTO tariffRequestDTO,
                                                         Authentication authentication) {
        limitarAEmpresa(id, tariffRequestDTO, authentication);
        return ResponseEntity.ok().body(tariffService.UpdateTariff(id, tariffRequestDTO));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('tarifas.eliminar','SUPERADMIN')")
    public ResponseEntity<TariffRequestDTO> deleteTariff(@PathVariable Long id, Authentication authentication) {
        limitarAEmpresa(id, null, authentication);
        tariffService.DeleteTariff(id);
        return ResponseEntity.noContent().build();
    }
}
