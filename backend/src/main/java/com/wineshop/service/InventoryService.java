package com.wineshop.service;

import com.wineshop.dto.response.BrandInventoryResponse;
import com.wineshop.dto.response.ProductResponse;
import com.wineshop.dto.response.StockMovementResponse;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.repository.BottleRepository;
import com.wineshop.repository.ProductRepository;
import com.wineshop.repository.StockMovementRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final BottleRepository bottleRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final StockMovementRepository stockMovementRepository;

    public InventoryService(
            BottleRepository bottleRepository,
            ProductRepository productRepository,
            ProductService productService,
            StockMovementRepository stockMovementRepository) {
        this.bottleRepository = bottleRepository;
        this.productRepository = productRepository;
        this.productService = productService;
        this.stockMovementRepository = stockMovementRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getSummary() {
        long bulkAvailable = productRepository.sumAllBulkQuantity();
        long available = bottleRepository.countByStatus(BottleStatus.AVAILABLE) + bulkAvailable;
        long sold = bottleRepository.countByStatus(BottleStatus.SOLD);
        long damaged = bottleRepository.countByStatus(BottleStatus.DAMAGED);
        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("available", available);
        summary.put("bulkAvailable", bulkAvailable);
        summary.put("sold", sold);
        summary.put("damaged", damaged);
        summary.put("total", available + sold + damaged);
        return summary;
    }

    @Transactional(readOnly = true)
    public List<BrandInventoryResponse> getInventoryByBrand() {
        List<Object[]> rows = bottleRepository.countGroupedByBrandAndStatus();
        Map<Long, long[]> counts = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();
        for (Object[] row : rows) {
            Long brandId = (Long) row[0];
            String brandName = (String) row[1];
            BottleStatus status = (BottleStatus) row[2];
            long count = ((Number) row[3]).longValue();
            names.put(brandId, brandName);
            long[] arr = counts.computeIfAbsent(brandId, k -> new long[]{0, 0, 0});
            if (status == BottleStatus.AVAILABLE) arr[0] = count;
            else if (status == BottleStatus.SOLD) arr[1] = count;
            else if (status == BottleStatus.DAMAGED) arr[2] = count;
        }
        // Include bulk barcode product stock (e.g., beer) in brand totals
        for (var p : productRepository.searchProducts(null, null, AccountStatus.ACTIVE)) {
            if (p.getTrackingMode() == com.wineshop.entity.enums.TrackingMode.BULK_BARCODE) {
                Long brandId = p.getBrand().getId();
                names.put(brandId, p.getBrand().getName());
                long[] arr = counts.computeIfAbsent(brandId, k -> new long[]{0, 0, 0});
                arr[0] += p.getBulkQuantity() == null ? 0 : p.getBulkQuantity();
            }
        }
        return counts.entrySet().stream()
                .map(e -> new BrandInventoryResponse(
                        e.getKey(), names.get(e.getKey()), e.getValue()[0], e.getValue()[1], e.getValue()[2]))
                .sorted(Comparator.comparing(BrandInventoryResponse::getBrandName))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getInventoryByProduct(String search, Long brandId, boolean includePurchasePrice) {
        return productService.listProducts(search, brandId, AccountStatus.ACTIVE, includePurchasePrice);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts() {
        return productService.listProducts(null, null, AccountStatus.ACTIVE, true).stream()
                .filter(ProductResponse::isLowStock)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getMovements(
            MovementType type, LocalDate fromDate, LocalDate toDate, String search) {
        LocalDateTime from = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime to = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return stockMovementRepository.findMovementsFiltered(type, from, to, cleanSearch).stream()
                .map(StockMovementResponse::fromEntity)
                .toList();
    }
}
