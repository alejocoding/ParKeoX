package com.ParkeoX.ParkeoX.services.brand;

import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportResultDTO;

import java.util.List;

public interface IBrandService {
    List<BrandDTO> findAll();
    BrandDTO create(BrandDTO dto);
    BrandDTO update(Long id, BrandDTO dto);
    void delete(Long id);
    BrandImportResultDTO importar(BrandImportRequestDTO request, boolean simular);
}
