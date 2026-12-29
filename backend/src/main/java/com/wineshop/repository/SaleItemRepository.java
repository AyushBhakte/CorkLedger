package com.wineshop.repository;

import com.wineshop.entity.SaleItem;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    @Query("SELECT b.id, b.name, COALESCE(SUM(si.quantity), 0), COALESCE(SUM(si.unitMrp * si.quantity), 0) " +
           "FROM SaleItem si " +
           "JOIN si.sale s " +
           "JOIN si.product p " +
           "JOIN p.brand b " +
           "WHERE s.status <> 'CANCELLED' AND si.itemStatus = 'SOLD' " +
           "AND (:from IS NULL OR s.createdAt >= :from) " +
           "AND (:to IS NULL OR s.createdAt < :to) " +
           "GROUP BY b.id, b.name " +
           "ORDER BY SUM(si.unitMrp * si.quantity) DESC")
    List<Object[]> aggregateByBrand(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT p.id, b.name, p.name, p.volumeMl, COALESCE(SUM(si.quantity), 0), COALESCE(SUM(si.unitMrp * si.quantity), 0) " +
           "FROM SaleItem si " +
           "JOIN si.sale s " +
           "JOIN si.product p " +
           "JOIN p.brand b " +
           "WHERE s.status <> 'CANCELLED' AND si.itemStatus = 'SOLD' " +
           "AND (:from IS NULL OR s.createdAt >= :from) " +
           "AND (:to IS NULL OR s.createdAt < :to) " +
           "GROUP BY p.id, b.name, p.name, p.volumeMl " +
           "ORDER BY SUM(si.unitMrp * si.quantity) DESC")
    List<Object[]> aggregateByProduct(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT si FROM SaleItem si " +
           "JOIN FETCH si.sale s " +
           "JOIN FETCH si.product p " +
           "JOIN FETCH p.brand b " +
           "WHERE s.status <> 'CANCELLED' AND si.itemStatus = 'SOLD' " +
           "AND (:from IS NULL OR s.createdAt >= :from) " +
           "AND (:to IS NULL OR s.createdAt < :to) " +
           "ORDER BY s.createdAt ASC")
    List<SaleItem> findSoldItemsForProfit(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
