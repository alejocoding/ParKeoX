package com.ParkeoX.ParkeoX.controllers.company;

import com.ParkeoX.ParkeoX.repository.companyRepository.CompanyRepository;
import com.ParkeoX.ParkeoX.security.permissions.AlcanceEmpresa;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;


import com.ParkeoX.ParkeoX.DTO.request.companyDTO.CompanyRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.companyDTO.CompanyResponseDTO;
import com.ParkeoX.ParkeoX.services.company.ICompanyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/basics/company")
@CrossOrigin(origins = "http://localhost:4200")
public class companyController {

    @Autowired
    ICompanyService companyService;

    @Autowired
    AlcanceEmpresa alcance;

    @Autowired
    CompanyRepository companyRepository;


    /** Todas las empresas: solo SUPERADMIN. */
    @GetMapping
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<List<CompanyResponseDTO>> getCompanies() {
        return ResponseEntity.ok(companyService.findAll());
    }
    @GetMapping("/unique/{nit}")
    public ResponseEntity<CompanyResponseDTO> getCompany(@PathVariable String nit, Authentication authentication) {
        alcance.exigirNit(nit, authentication);
        return ResponseEntity.ok(companyService.findCompany(nit));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<CompanyRequestDTO> createCompany(@RequestBody CompanyRequestDTO dto) {
        CompanyRequestDTO created = companyService.createCompany(dto);
        return ResponseEntity.created(URI.create("/basics/brand" + created.getId())).body(created);
    }

    @PutMapping("/{nit}")
    @PreAuthorize("hasAnyAuthority('configuracion.empresa','SUPERADMIN')")
    public ResponseEntity<CompanyRequestDTO> updateCompany(@PathVariable String nit, @RequestBody CompanyRequestDTO dto,
                                                           Authentication authentication){
        alcance.exigirNit(nit, authentication);
        // el estado de la empresa (activa/inactiva) solo lo cambia el SUPERADMIN
        if (!alcance.esSuperAdmin(authentication)) {
            companyRepository.findBynit(nit).ifPresent(c -> dto.setStatus(c.getStatus() != null ? c.getStatus().getId() : null));
        }
        return ResponseEntity.ok(companyService.updateCompany(nit, dto));   
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPERADMIN')")
    public ResponseEntity<Void> deleteCompany(@PathVariable long id){
        companyService.deleteCompany(id);
        return ResponseEntity.noContent().build();
    }
}
