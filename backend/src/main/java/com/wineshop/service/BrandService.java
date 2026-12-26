package com.wineshop.service;

import com.wineshop.dto.request.BrandRequest;
import com.wineshop.dto.response.BrandResponse;
import com.wineshop.entity.Brand;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.exception.DuplicateResourceException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.BrandRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BrandService {

    private final BrandRepository brandRepository;

    public BrandService(BrandRepository brandRepository) {
        this.brandRepository = brandRepository;
    }

    @Transactional(readOnly = true)
    public List<BrandResponse> listBrands(String search, AccountStatus status) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return brandRepository.searchBrands(cleanSearch, status).stream()
                .map(BrandResponse::fromEntity)
                .toList();
    }

    @Transactional
    public BrandResponse createBrand(BrandRequest request) {
        String name = request.getName().trim();
        if (brandRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A brand with the name '" + name + "' already exists.");
        }
        Brand brand = new Brand();
        brand.setName(name);
        brand.setDescription(trimToNull(request.getDescription()));
        brand.setStatus(AccountStatus.ACTIVE);
        return BrandResponse.fromEntity(brandRepository.save(brand));
    }

    @Transactional
    public BrandResponse updateBrand(Long id, BrandRequest request) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found with ID: " + id));
        String name = request.getName().trim();
        if (brandRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Another brand with the name '" + name + "' already exists.");
        }
        brand.setName(name);
        brand.setDescription(trimToNull(request.getDescription()));
        return BrandResponse.fromEntity(brandRepository.save(brand));
    }

    @Transactional
    public BrandResponse updateStatus(Long id, AccountStatus status) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found with ID: " + id));
        brand.setStatus(status);
        return BrandResponse.fromEntity(brandRepository.save(brand));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
