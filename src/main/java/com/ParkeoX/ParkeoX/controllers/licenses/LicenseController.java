package com.ParkeoX.ParkeoX.controllers.licenses;

import com.ParkeoX.ParkeoX.repository.licensesRepository.LicenseRepository;
import com.ParkeoX.ParkeoX.models.Licenses;
import com.ParkeoX.ParkeoX.exceptions.NotFoundException;
import com.ParkeoX.ParkeoX.security.permissions.AlcanceEmpresa;

import com.ParkeoX.ParkeoX.DTO.request.licensesDTO.LicenseRenewalRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.licensesDTO.LicensesRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.licensesDTO.LicensesResponseDTO;
import com.ParkeoX.ParkeoX.services.licenses.ILicensesService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("advanced/licenses")
@AllArgsConstructor
public class LicenseController {


    private  final ILicensesService service;
    private final AlcanceEmpresa alcance;
    private final LicenseRepository licenseRepository;

    private void exigirLicenciaPropia(String id, Authentication auth) {
        if (alcance.esSuperAdmin(auth)) return;
        Licenses l = licenseRepository.findByIdLicense(id).orElseThrow(() -> new NotFoundException("Licencia no encontrada"));
        alcance.exigirEmpresa(l.getCompany(), auth);
    }
    @GetMapping
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<List<LicensesResponseDTO>> findAll() {

        return ResponseEntity.ok().body(service.findAll());

    }

    @GetMapping("/company/{nit}")
    public ResponseEntity<List<LicensesResponseDTO>> findByCompany(@PathVariable String nit, Authentication authentication) {
        alcance.exigirNit(nit, authentication);
        return ResponseEntity.ok().body(service.findByCompany(nit));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LicensesResponseDTO> findById(@PathVariable String id, Authentication authentication) {
        exigirLicenciaPropia(id, authentication);
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<LicensesResponseDTO> create(@RequestBody LicensesRequestDTO request) {
        return ResponseEntity.ok(service.createLicense(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<LicensesResponseDTO> update(@PathVariable String id,@RequestBody LicensesRequestDTO request) {
        return ResponseEntity.ok(service.updateLicense(id, request));
    }


    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.deleteLicense(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/renewal-request")
    @PreAuthorize("hasAnyAuthority('licencia.renovar','SUPERADMIN')")
    public ResponseEntity<LicenseRenewalRequestDTO> requestRenewal(@PathVariable String id, Authentication authentication) {
        exigirLicenciaPropia(id, authentication);
        return ResponseEntity.ok(service.requestRenewal(id, authentication.getName()));
    }

    @GetMapping("/renewal-requests")
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<List<LicenseRenewalRequestDTO>> getRenewalRequests() {
        return ResponseEntity.ok(service.getRenewalRequests());
    }

    @PutMapping("/renewal-requests/{id}/resolve")
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<LicenseRenewalRequestDTO> resolveRenewalRequest(@PathVariable Long id) {
        return ResponseEntity.ok(service.resolveRenewalRequest(id));
    }
}
