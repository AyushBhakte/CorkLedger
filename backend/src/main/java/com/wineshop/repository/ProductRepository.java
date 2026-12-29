package com.wineshop.repository;

import com.wineshop.entity.Product;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.TrackingMode;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByBrandIdAndNameIgnoreCaseAndVolumeMl(Long brandId, String name, Integer volumeMl);

    boolean existsByBrandIdAndNameIgnoreCaseAndVolumeMlAndIdNot(
            Long brandId, String name, Integer volumeMl, Long id);

    long countByStatus(AccountStatus status);

    @Query("SELECT p FROM Product p JOIN FETCH p.brand b WHERE p.id = :id")
    Optional<Product> findByIdWithBrand(@Param("id") Long id);

    @Query("SELECT p FROM Product p JOIN FETCH p.brand b WHERE p.eanBarcode = :ean AND p.trackingMode = :mode")
    Optional<Product> findFirstByEanBarcodeAndTrackingMode(
            @Param("ean") String ean, @Param("mode") TrackingMode mode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids")
    List<Product> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);

    @Query("SELECT COALESCE(SUM(p.bulkQuantity), 0) FROM Product p WHERE p.trackingMode = 'BULK_BARCODE'")
    long sumAllBulkQuantity();

    @Query("SELECT p FROM Product p JOIN FETCH p.brand b " +
           "WHERE (:search IS NULL " +
           "       OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "       OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "       OR LOWER(p.category) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "       OR LOWER(COALESCE(p.eanBarcode, '')) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:brandId IS NULL OR b.id = :brandId) " +
           "AND (:status IS NULL OR p.status = :status) " +
           "ORDER BY b.name ASC, p.name ASC, p.volumeMl ASC")
    List<Product> searchProducts(
            @Param("search") String search,
            @Param("brandId") Long brandId,
            @Param("status") AccountStatus status);
}
