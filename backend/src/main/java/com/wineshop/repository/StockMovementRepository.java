package com.wineshop.repository;

import com.wineshop.entity.StockMovement;
import com.wineshop.entity.enums.MovementType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @Query("SELECT m FROM StockMovement m " +
           "LEFT JOIN FETCH m.bottle bt " +
           "LEFT JOIN FETCH bt.product bp " +
           "LEFT JOIN FETCH bp.brand bb " +
           "LEFT JOIN FETCH m.product dp " +
           "LEFT JOIN FETCH dp.brand db " +
           "JOIN FETCH m.performedBy u " +
           "LEFT JOIN FETCH m.sale s " +
           "WHERE (:type IS NULL OR m.movementType = :type) " +
           "AND (:from IS NULL OR m.createdAt >= :from) " +
           "AND (:to IS NULL OR m.createdAt < :to) " +
           "AND (:search IS NULL " +
           "     OR LOWER(COALESCE(bt.qrCode, '')) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(COALESCE(bp.name, dp.name, '')) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(COALESCE(bb.name, db.name, '')) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY m.createdAt DESC, m.id DESC")
    List<StockMovement> findMovementsFiltered(
            @Param("type") MovementType type,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("search") String search);

    @Query("SELECT COALESCE(m.product.id, m.bottle.product.id), m.movementType, COALESCE(SUM(m.quantity), 0) " +
           "FROM StockMovement m " +
           "WHERE m.createdAt >= :from AND m.createdAt < :to " +
           "GROUP BY COALESCE(m.product.id, m.bottle.product.id), m.movementType")
    List<Object[]> summarizeMovementsByProductBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
