package com.wineshop.repository;

import com.wineshop.entity.Bottle;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.QrSource;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BottleRepository extends JpaRepository<Bottle, Long> {

    boolean existsByQrCode(String qrCode);

    long countByStatus(BottleStatus status);

    @Query("SELECT bt FROM Bottle bt " +
           "JOIN FETCH bt.product p " +
           "JOIN FETCH p.brand b " +
           "JOIN FETCH bt.addedBy u " +
           "WHERE bt.qrCode = :qrCode")
    Optional<Bottle> findByQrCodeWithDetails(@Param("qrCode") String qrCode);

    @Query("SELECT bt FROM Bottle bt " +
           "JOIN FETCH bt.product p " +
           "JOIN FETCH p.brand b " +
           "JOIN FETCH bt.addedBy u " +
           "WHERE bt.id = :id")
    Optional<Bottle> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT bt FROM Bottle bt " +
           "JOIN FETCH bt.product p " +
           "JOIN FETCH p.brand b " +
           "WHERE bt.qrCode IN :qrCodes")
    List<Bottle> findAllByQrCodeInForUpdate(@Param("qrCodes") Collection<String> qrCodes);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT bt FROM Bottle bt WHERE bt.id = :id")
    Optional<Bottle> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT bt FROM Bottle bt " +
           "JOIN FETCH bt.product p " +
           "JOIN FETCH p.brand b " +
           "JOIN FETCH bt.addedBy u " +
           "WHERE (:productId IS NULL OR p.id = :productId) " +
           "AND (:brandId IS NULL OR b.id = :brandId) " +
           "AND (:status IS NULL OR bt.status = :status) " +
           "AND (:qrSource IS NULL OR bt.qrSource = :qrSource) " +
           "AND (:search IS NULL OR bt.qrCode LIKE CONCAT('%', :search, '%') " +
           "     OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY bt.createdAt DESC, bt.id DESC")
    List<Bottle> searchBottles(
            @Param("productId") Long productId,
            @Param("brandId") Long brandId,
            @Param("status") BottleStatus status,
            @Param("qrSource") QrSource qrSource,
            @Param("search") String search);

    @Query("SELECT bt.product.id, bt.status, COUNT(bt) FROM Bottle bt GROUP BY bt.product.id, bt.status")
    List<Object[]> countGroupedByProductAndStatus();

    @Query("SELECT p.brand.id, p.brand.name, bt.status, COUNT(bt) " +
           "FROM Bottle bt JOIN bt.product p " +
           "GROUP BY p.brand.id, p.brand.name, bt.status")
    List<Object[]> countGroupedByBrandAndStatus();
}
