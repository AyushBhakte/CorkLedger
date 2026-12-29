package com.wineshop.service;

import com.wineshop.dto.request.PurchaseRequest;
import com.wineshop.dto.request.SupplierRequest;
import com.wineshop.dto.response.PurchaseResponse;
import com.wineshop.dto.response.SupplierResponse;
import com.wineshop.entity.Product;
import com.wineshop.entity.PurchaseInvoice;
import com.wineshop.entity.PurchaseItem;
import com.wineshop.entity.StockMovement;
import com.wineshop.entity.Supplier;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.entity.enums.PurchasePaymentStatus;
import com.wineshop.entity.enums.TrackingMode;
import com.wineshop.exception.DuplicateResourceException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.ProductRepository;
import com.wineshop.repository.PurchaseInvoiceRepository;
import com.wineshop.repository.StockMovementRepository;
import com.wineshop.repository.SupplierRepository;
import com.wineshop.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseService {

    private final SupplierRepository supplierRepository;
    private final PurchaseInvoiceRepository purchaseRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;

    public PurchaseService(
            SupplierRepository supplierRepository,
            PurchaseInvoiceRepository purchaseRepository,
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository) {
        this.supplierRepository = supplierRepository;
        this.purchaseRepository = purchaseRepository;
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> listSuppliers() {
        return supplierRepository.findAllByOrderByNameAsc().stream()
                .map(SupplierResponse::fromEntity)
                .toList();
    }

    @Transactional
    public SupplierResponse createSupplier(SupplierRequest req) {
        String name = req.getName().trim();
        if (supplierRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Supplier '" + name + "' already exists.");
        }
        Supplier s = new Supplier();
        s.setName(name);
        s.setPhone(trimToNull(req.getPhone()));
        s.setGstNo(trimToNull(req.getGstNo()));
        s.setAddress(trimToNull(req.getAddress()));
        s.setStatus(AccountStatus.ACTIVE);
        return SupplierResponse.fromEntity(supplierRepository.save(s));
    }

    @Transactional
    public SupplierResponse updateSupplier(Long id, SupplierRequest req) {
        Supplier s = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found."));
        String name = req.getName().trim();
        if (supplierRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Another supplier named '" + name + "' already exists.");
        }
        s.setName(name);
        s.setPhone(trimToNull(req.getPhone()));
        s.setGstNo(trimToNull(req.getGstNo()));
        s.setAddress(trimToNull(req.getAddress()));
        return SupplierResponse.fromEntity(supplierRepository.save(s));
    }

    @Transactional
    public SupplierResponse updateSupplierStatus(Long id, AccountStatus status) {
        Supplier s = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found."));
        s.setStatus(status);
        return SupplierResponse.fromEntity(supplierRepository.save(s));
    }

    @Transactional(readOnly = true)
    public List<PurchaseResponse> listPurchases() {
        return purchaseRepository.findAllWithDetails().stream()
                .map(PurchaseResponse::fromEntity)
                .toList();
    }

    @Transactional
    public PurchaseResponse recordPurchase(PurchaseRequest req, Long adminId) {
        Supplier supplier = supplierRepository.findById(req.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found."));
        String invNo = req.getInvoiceNumber().trim();
        if (purchaseRepository.existsBySupplierIdAndInvoiceNumberIgnoreCase(supplier.getId(), invNo)) {
            throw new DuplicateResourceException("Invoice " + invNo + " already recorded for " + supplier.getName() + ".");
        }
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));

        LocalDateTime now = LocalDateTime.now();
        PurchaseInvoice pi = new PurchaseInvoice();
        pi.setSupplier(supplier);
        pi.setInvoiceNumber(invNo);
        pi.setInvoiceDate(req.getInvoiceDate());
        pi.setPaymentStatus(req.getPaymentStatus() != null ? req.getPaymentStatus() : PurchasePaymentStatus.PAID);
        pi.setNote(trimToNull(req.getNote()));
        pi.setRecordedBy(admin);
        pi.setCreatedAt(now);

        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (PurchaseRequest.PurchaseItemInput line : req.getItems()) {
            Product product = productRepository.findByIdForUpdate(line.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + line.getProductId()));
            BigDecimal cost = line.getUnitCost().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = cost.multiply(BigDecimal.valueOf(line.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            total = total.add(lineTotal);

            PurchaseItem item = new PurchaseItem();
            item.setProduct(product);
            item.setQuantity(line.getQuantity());
            item.setUnitCost(cost);
            item.setLineTotal(lineTotal);
            pi.addItem(item);

            // Keep product purchase price updated for future profit calculations
            product.setPurchasePrice(cost);
            if (product.getTrackingMode() == TrackingMode.BULK_BARCODE) {
                product.setBulkQuantity((product.getBulkQuantity() == null ? 0 : product.getBulkQuantity()) + line.getQuantity());
            }
            productRepository.save(product);

            if (product.getTrackingMode() == TrackingMode.BULK_BARCODE) {
                StockMovement m = new StockMovement();
                m.setBottle(null);
                m.setProduct(product);
                m.setQuantity(line.getQuantity());
                m.setMovementType(MovementType.STOCK_IN);
                m.setPerformedBy(admin);
                m.setNote("Supplier bill " + invNo + " (" + supplier.getName() + ")");
                m.setCreatedAt(now);
                stockMovementRepository.save(m);
            }
        }
        pi.setTotalAmount(total);
        PurchaseInvoice saved = purchaseRepository.save(pi);
        PurchaseInvoice full = purchaseRepository.findByIdWithDetails(saved.getId()).orElse(saved);
        return PurchaseResponse.fromEntity(full);
    }

    private String trimToNull(String v) {
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }
}
