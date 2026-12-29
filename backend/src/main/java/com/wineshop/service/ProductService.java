package com.wineshop.service;

import com.wineshop.dto.request.ProductRequest;
import com.wineshop.dto.response.ProductResponse;
import com.wineshop.entity.Brand;
import com.wineshop.entity.Product;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.TrackingMode;
import com.wineshop.exception.DuplicateResourceException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.BottleRepository;
import com.wineshop.repository.BrandRepository;
import com.wineshop.repository.ProductRepository;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;
    private final BottleRepository bottleRepository;
    private final ShopSettingsService shopSettingsService;

    public ProductService(
            ProductRepository productRepository,
            BrandRepository brandRepository,
            BottleRepository bottleRepository,
            ShopSettingsService shopSettingsService) {
        this.productRepository = productRepository;
        this.brandRepository = brandRepository;
        this.bottleRepository = bottleRepository;
        this.shopSettingsService = shopSettingsService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts(
            String search, Long brandId, AccountStatus status, boolean includePurchasePrice) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        List<Product> products = productRepository.searchProducts(cleanSearch, brandId, status);
        Map<Long, long[]> counts = loadBottleCountsByProduct();
        int defaultThreshold = shopSettingsService.getSettingsEntity().getDefaultLowStockThreshold();

        return products.stream().map(p -> {
            long[] c = counts.getOrDefault(p.getId(), new long[]{0, 0, 0});
            return ProductResponse.fromEntity(p, c[0], c[1], c[2], defaultThreshold, includePurchasePrice);
        }).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id, boolean includePurchasePrice) {
        Product p = productRepository.findByIdWithBrand(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));
        long[] c = loadBottleCountsByProduct().getOrDefault(p.getId(), new long[]{0, 0, 0});
        int defaultThreshold = shopSettingsService.getSettingsEntity().getDefaultLowStockThreshold();
        return ProductResponse.fromEntity(p, c[0], c[1], c[2], defaultThreshold, includePurchasePrice);
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found with ID: " + request.getBrandId()));
        String name = request.getName().trim();
        if (productRepository.existsByBrandIdAndNameIgnoreCaseAndVolumeMl(brand.getId(), name, request.getVolumeMl())) {
            throw new DuplicateResourceException(
                    "Product '" + name + " " + request.getVolumeMl() + "ml' already exists for brand " + brand.getName() + ".");
        }

        Product p = new Product();
        p.setBrand(brand);
        p.setName(name);
        p.setCategory(request.getCategory().trim().toUpperCase());
        p.setVolumeMl(request.getVolumeMl());
        p.setEanBarcode(trimToNull(request.getEanBarcode()));
        p.setTrackingMode(request.getTrackingMode() != null ? request.getTrackingMode() : TrackingMode.QR_UNIT);
        p.setBulkQuantity(p.getTrackingMode() == TrackingMode.BULK_BARCODE && request.getBulkQuantity() != null
                ? request.getBulkQuantity() : 0);
        p.setPurchasePrice(request.getPurchasePrice().setScale(2, RoundingMode.HALF_UP));
        p.setMrpPrice(request.getMrpPrice().setScale(2, RoundingMode.HALF_UP));
        p.setLowStockThreshold(request.getLowStockThreshold());
        p.setStatus(AccountStatus.ACTIVE);

        Product saved = productRepository.save(p);
        int defaultThreshold = shopSettingsService.getSettingsEntity().getDefaultLowStockThreshold();
        return ProductResponse.fromEntity(saved, 0, 0, 0, defaultThreshold, true);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product p = productRepository.findByIdWithBrand(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));
        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found with ID: " + request.getBrandId()));
        String name = request.getName().trim();
        if (productRepository.existsByBrandIdAndNameIgnoreCaseAndVolumeMlAndIdNot(
                brand.getId(), name, request.getVolumeMl(), id)) {
            throw new DuplicateResourceException(
                    "Another product '" + name + " " + request.getVolumeMl() + "ml' already exists for brand " + brand.getName() + ".");
        }

        p.setBrand(brand);
        p.setName(name);
        p.setCategory(request.getCategory().trim().toUpperCase());
        p.setVolumeMl(request.getVolumeMl());
        p.setEanBarcode(trimToNull(request.getEanBarcode()));
        if (request.getTrackingMode() != null) {
            p.setTrackingMode(request.getTrackingMode());
        }
        if (p.getTrackingMode() == TrackingMode.BULK_BARCODE && request.getBulkQuantity() != null) {
            p.setBulkQuantity(request.getBulkQuantity());
        }
        p.setPurchasePrice(request.getPurchasePrice().setScale(2, RoundingMode.HALF_UP));
        p.setMrpPrice(request.getMrpPrice().setScale(2, RoundingMode.HALF_UP));
        p.setLowStockThreshold(request.getLowStockThreshold());

        Product saved = productRepository.save(p);
        long[] c = loadBottleCountsByProduct().getOrDefault(saved.getId(), new long[]{0, 0, 0});
        int defaultThreshold = shopSettingsService.getSettingsEntity().getDefaultLowStockThreshold();
        return ProductResponse.fromEntity(saved, c[0], c[1], c[2], defaultThreshold, true);
    }

    @Transactional
    public ProductResponse updateStatus(Long id, AccountStatus status) {
        Product p = productRepository.findByIdWithBrand(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));
        p.setStatus(status);
        Product saved = productRepository.save(p);
        long[] c = loadBottleCountsByProduct().getOrDefault(saved.getId(), new long[]{0, 0, 0});
        int defaultThreshold = shopSettingsService.getSettingsEntity().getDefaultLowStockThreshold();
        return ProductResponse.fromEntity(saved, c[0], c[1], c[2], defaultThreshold, true);
    }

    public Map<Long, long[]> loadBottleCountsByProduct() {
        Map<Long, long[]> map = new HashMap<>();
        List<Object[]> rows = bottleRepository.countGroupedByProductAndStatus();
        for (Object[] row : rows) {
            Long productId = (Long) row[0];
            BottleStatus status = (BottleStatus) row[1];
            long count = ((Number) row[2]).longValue();
            long[] arr = map.computeIfAbsent(productId, k -> new long[]{0, 0, 0});
            if (status == BottleStatus.AVAILABLE) arr[0] = count;
            else if (status == BottleStatus.SOLD) arr[1] = count;
            else if (status == BottleStatus.DAMAGED) arr[2] = count;
        }
        return map;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
