package com.wineshop.repository;

import com.wineshop.entity.ReturnRequest;
import com.wineshop.entity.enums.ApprovalStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    @Query("SELECT r FROM ReturnRequest r " +
           "JOIN FETCH r.sale s " +
           "LEFT JOIN FETCH r.saleItem si " +
           "LEFT JOIN FETCH si.product p " +
           "LEFT JOIN FETCH p.brand b " +
           "LEFT JOIN FETCH si.bottle bt " +
           "JOIN FETCH r.requestedBy req " +
           "LEFT JOIN FETCH r.reviewedBy rev " +
           "WHERE (:status IS NULL OR r.status = :status) " +
           "ORDER BY r.createdAt DESC, r.id DESC")
    List<ReturnRequest> findAllFiltered(@Param("status") ApprovalStatus status);

    @Query("SELECT r FROM ReturnRequest r " +
           "JOIN FETCH r.sale s " +
           "LEFT JOIN FETCH r.saleItem si " +
           "LEFT JOIN FETCH si.product p " +
           "LEFT JOIN FETCH p.brand b " +
           "LEFT JOIN FETCH si.bottle bt " +
           "JOIN FETCH r.requestedBy req " +
           "LEFT JOIN FETCH r.reviewedBy rev " +
           "WHERE req.id = :sellerId " +
           "ORDER BY r.createdAt DESC, r.id DESC")
    List<ReturnRequest> findByRequestedById(@Param("sellerId") Long sellerId);

    boolean existsBySaleIdAndSaleItemIdAndStatus(Long saleId, Long saleItemId, ApprovalStatus status);

    boolean existsBySaleIdAndSaleItemIsNullAndStatus(Long saleId, ApprovalStatus status);
}
