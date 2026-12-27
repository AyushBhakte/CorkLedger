package com.wineshop.repository;

import com.wineshop.entity.Sale;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    @Query("SELECT s FROM Sale s JOIN FETCH s.seller WHERE s.id = :id")
    Optional<Sale> findByIdWithSeller(@Param("id") Long id);

    @Query("SELECT DISTINCT s FROM Sale s " +
           "JOIN FETCH s.seller sel " +
           "LEFT JOIN FETCH s.items i " +
           "LEFT JOIN FETCH i.bottle bt " +
           "LEFT JOIN FETCH bt.product p " +
           "LEFT JOIN FETCH p.brand b " +
           "WHERE s.id = :id")
    Optional<Sale> findByIdWithFullDetails(@Param("id") Long id);

    @Query("SELECT DISTINCT s FROM Sale s " +
           "JOIN FETCH s.seller sel " +
           "WHERE (:sellerId IS NULL OR sel.id = :sellerId) " +
           "AND (:from IS NULL OR s.createdAt >= :from) " +
           "AND (:to IS NULL OR s.createdAt < :to) " +
           "ORDER BY s.createdAt DESC, s.id DESC")
    List<Sale> findSalesFiltered(
            @Param("sellerId") Long sellerId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(s.totalMrpAmount), 0) FROM Sale s " +
           "WHERE s.createdAt >= :from AND s.createdAt < :to")
    BigDecimal sumRevenueBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(s.totalMrpAmount), 0) FROM Sale s")
    BigDecimal sumTotalRevenue();

    @Query("SELECT COALESCE(SUM(s.totalBottles), 0) FROM Sale s " +
           "WHERE s.createdAt >= :from AND s.createdAt < :to")
    long sumBottlesBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(s.totalMrpAmount), 0) FROM Sale s " +
           "WHERE s.seller.id = :sellerId AND s.createdAt >= :from AND s.createdAt < :to")
    BigDecimal sumRevenueBySellerBetween(
            @Param("sellerId") Long sellerId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(s.totalBottles), 0) FROM Sale s " +
           "WHERE s.seller.id = :sellerId AND s.createdAt >= :from AND s.createdAt < :to")
    long sumBottlesBySellerBetween(
            @Param("sellerId") Long sellerId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.createdAt >= :from AND s.createdAt < :to")
    long countBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT s.seller.id, s.seller.fullName, s.seller.email, s.seller.status, " +
           "COUNT(s), COALESCE(SUM(s.totalBottles), 0), COALESCE(SUM(s.totalMrpAmount), 0) " +
           "FROM Sale s " +
           "WHERE (:from IS NULL OR s.createdAt >= :from) " +
           "AND (:to IS NULL OR s.createdAt < :to) " +
           "GROUP BY s.seller.id, s.seller.fullName, s.seller.email, s.seller.status " +
           "ORDER BY SUM(s.totalMrpAmount) DESC")
    List<Object[]> aggregateSalesBySeller(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(s.totalMrpAmount), 0), COALESCE(SUM(s.totalBottles), 0), COUNT(s) " +
           "FROM Sale s WHERE s.seller.id = :sellerId")
    List<Object[]> summarizeSellerLifetime(@Param("sellerId") Long sellerId);

    @EntityGraph(attributePaths = "seller")
    List<Sale> findTop8BySellerIdOrderByCreatedAtDescIdDesc(Long sellerId);

    long countBySellerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long sellerId, LocalDateTime from, LocalDateTime to);
}
