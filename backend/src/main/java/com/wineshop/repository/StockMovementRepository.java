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
           "JOIN FETCH m.bottle bt " +
           "JOIN FETCH bt.product p " +
           "JOIN FETCH p.brand b " +
           "JOIN FETCH m.performedBy u " +
           "LEFT JOIN FETCH m.sale s " +
           "WHERE (:type IS NULL OR m.movementType = :type) " +
           "AND (:from IS NULL OR m.createdAt >= :from) " +
           "AND (:to IS NULL OR m.createdAt < :to) " +
           "AND (:search IS NULL OR bt.qrCode LIKE CONCAT('%', :search, '%') " +
           "     OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY m.createdAt DESC, m.id DESC")
    List<StockMovement> findMovementsFiltered(
            @Param("type") MovementType type,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("search") String search);
}
