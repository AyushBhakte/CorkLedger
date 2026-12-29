package com.wineshop.repository;

import com.wineshop.entity.PurchaseInvoice;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseInvoiceRepository extends JpaRepository<PurchaseInvoice, Long> {

    boolean existsBySupplierIdAndInvoiceNumberIgnoreCase(Long supplierId, String invoiceNumber);

    @Query("SELECT DISTINCT pi FROM PurchaseInvoice pi " +
           "JOIN FETCH pi.supplier sup " +
           "JOIN FETCH pi.recordedBy rb " +
           "LEFT JOIN FETCH pi.items i " +
           "LEFT JOIN FETCH i.product p " +
           "LEFT JOIN FETCH p.brand b " +
           "ORDER BY pi.invoiceDate DESC, pi.id DESC")
    List<PurchaseInvoice> findAllWithDetails();

    @Query("SELECT DISTINCT pi FROM PurchaseInvoice pi " +
           "JOIN FETCH pi.supplier sup " +
           "JOIN FETCH pi.recordedBy rb " +
           "LEFT JOIN FETCH pi.items i " +
           "LEFT JOIN FETCH i.product p " +
           "LEFT JOIN FETCH p.brand b " +
           "WHERE pi.id = :id")
    Optional<PurchaseInvoice> findByIdWithDetails(@Param("id") Long id);
}
