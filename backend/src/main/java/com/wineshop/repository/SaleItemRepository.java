package com.wineshop.repository;

import com.wineshop.entity.SaleItem;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    @Query("SELECT b.id, b.name, COUNT(si), COALESCE(SUM(si.unitMrp), 0) " +
           "FROM SaleItem si " +
           "JOIN si.sale s " +
           "JOIN si.bottle bt " +
           "JOIN bt.product p " +
           "JOIN p.brand b " +
           "WHERE (:from IS NULL OR s.createdAt >= :from) " +
           "AND (:to IS NULL OR s.createdAt < :to) " +
           "GROUP BY b.id, b.name " +
           "ORDER BY SUM(si.unitMrp) DESC")
    List<Object[]> aggregateByBrand(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT p.id, b.name, p.name, p.volumeMl, COUNT(si), COALESCE(SUM(si.unitMrp), 0) " +
           "FROM SaleItem si " +
           "JOIN si.sale s " +
           "JOIN si.bottle bt " +
           "JOIN bt.product p " +
           "JOIN p.brand b " +
           "WHERE (:from IS NULL OR s.createdAt >= :from) " +
           "AND (:to IS NULL OR s.createdAt < :to) " +
           "GROUP BY p.id, b.name, p.name, p.volumeMl " +
           "ORDER BY SUM(si.unitMrp) DESC")
    List<Object[]> aggregateByProduct(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
