package com.wineshop.service;

import com.wineshop.dto.request.ReturnRequestCreateDto;
import com.wineshop.dto.request.ReturnReviewDto;
import com.wineshop.dto.response.ReturnRequestResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.entity.Bottle;
import com.wineshop.entity.Product;
import com.wineshop.entity.ReturnRequest;
import com.wineshop.entity.Sale;
import com.wineshop.entity.SaleItem;
import com.wineshop.entity.StockMovement;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.ApprovalStatus;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.entity.enums.ReturnCondition;
import com.wineshop.entity.enums.ReturnRequestType;
import com.wineshop.entity.enums.SaleItemStatus;
import com.wineshop.entity.enums.SaleStatus;
import com.wineshop.entity.enums.TrackingMode;
import com.wineshop.exception.BadRequestException;
import com.wineshop.exception.ConflictException;
import com.wineshop.exception.ForbiddenException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.BottleRepository;
import com.wineshop.repository.ProductRepository;
import com.wineshop.repository.ReturnRequestRepository;
import com.wineshop.repository.SaleRepository;
import com.wineshop.repository.StockMovementRepository;
import com.wineshop.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReturnRequestService {

    private final ReturnRequestRepository returnRequestRepository;
    private final SaleRepository saleRepository;
    private final BottleRepository bottleRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;

    public ReturnRequestService(
            ReturnRequestRepository returnRequestRepository,
            SaleRepository saleRepository,
            BottleRepository bottleRepository,
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository) {
        this.returnRequestRepository = returnRequestRepository;
        this.saleRepository = saleRepository;
        this.bottleRepository = bottleRepository;
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ReturnRequestResponse createSellerRequest(ReturnRequestCreateDto req, Long sellerId) {
        Sale sale = saleRepository.findByIdWithFullDetails(req.getSaleId())
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found."));
        if (!sale.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("You can only request returns or cancellations for your own bills.");
        }
        if (sale.getStatus() == SaleStatus.CANCELLED) {
            throw new ConflictException("This bill is already cancelled.");
        }

        SaleItem item = null;
        if (req.getRequestType() == ReturnRequestType.RETURN_BOTTLE) {
            if (req.getSaleItemId() == null) {
                throw new BadRequestException("Select the bottle/item to return.");
            }
            item = sale.getItems().stream()
                    .filter(i -> i.getId().equals(req.getSaleItemId()))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found on this invoice."));
            if (item.getItemStatus() != SaleItemStatus.SOLD) {
                throw new ConflictException("This item is already returned.");
            }
            if (returnRequestRepository.existsBySaleIdAndSaleItemIdAndStatus(sale.getId(), item.getId(), ApprovalStatus.PENDING)) {
                throw new ConflictException("A return request for this item is already waiting for owner approval.");
            }
        } else {
            if (returnRequestRepository.existsBySaleIdAndSaleItemIsNullAndStatus(sale.getId(), ApprovalStatus.PENDING)) {
                throw new ConflictException("A cancellation request for this bill is already waiting for owner approval.");
            }
        }

        User requester = userRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        ReturnRequest rr = new ReturnRequest();
        rr.setSale(sale);
        rr.setSaleItem(item);
        rr.setRequestType(req.getRequestType());
        rr.setConditionType(req.getConditionType() != null ? req.getConditionType() : ReturnCondition.RESELLABLE);
        rr.setReason(req.getReason().trim());
        rr.setStatus(ApprovalStatus.PENDING);
        rr.setRequestedBy(requester);
        return ReturnRequestResponse.fromEntity(returnRequestRepository.save(rr));
    }

    @Transactional(readOnly = true)
    public List<ReturnRequestResponse> listForAdmin(ApprovalStatus status) {
        return returnRequestRepository.findAllFiltered(status).stream()
                .map(ReturnRequestResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReturnRequestResponse> listForSeller(Long sellerId) {
        return returnRequestRepository.findByRequestedById(sellerId).stream()
                .map(ReturnRequestResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ReturnRequestResponse approveRequest(Long requestId, ReturnReviewDto review, Long adminId) {
        ReturnRequest rr = returnRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Return request not found."));
        if (rr.getStatus() != ApprovalStatus.PENDING) {
            throw new ConflictException("This request has already been reviewed.");
        }
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));
        ReturnCondition condition = (review != null && review.getConditionType() != null)
                ? review.getConditionType()
                : rr.getConditionType();

        if (rr.getRequestType() == ReturnRequestType.CANCEL_BILL) {
            applyBillCancel(rr.getSale().getId(), condition, rr.getReason(), admin);
        } else if (rr.getSaleItem() != null) {
            applyItemReturn(rr.getSale().getId(), rr.getSaleItem().getId(), condition, rr.getReason(), admin);
        }

        rr.setConditionType(condition);
        rr.setStatus(ApprovalStatus.APPROVED);
        rr.setReviewedBy(admin);
        rr.setReviewNote(review != null && review.getNote() != null ? review.getNote().trim() : null);
        rr.setReviewedAt(LocalDateTime.now());
        return ReturnRequestResponse.fromEntity(returnRequestRepository.save(rr));
    }

    @Transactional
    public ReturnRequestResponse rejectRequest(Long requestId, ReturnReviewDto review, Long adminId) {
        ReturnRequest rr = returnRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Return request not found."));
        if (rr.getStatus() != ApprovalStatus.PENDING) {
            throw new ConflictException("This request has already been reviewed.");
        }
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));
        rr.setStatus(ApprovalStatus.REJECTED);
        rr.setReviewedBy(admin);
        rr.setReviewNote(review != null && review.getNote() != null ? review.getNote().trim() : "Rejected by owner");
        rr.setReviewedAt(LocalDateTime.now());
        return ReturnRequestResponse.fromEntity(returnRequestRepository.save(rr));
    }

    @Transactional
    public SaleResponse cancelBillByAdmin(Long saleId, ReturnCondition condition, String reason, Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));
        Sale updated = applyBillCancel(
                saleId,
                condition != null ? condition : ReturnCondition.RESELLABLE,
                reason != null && !reason.isBlank() ? reason.trim() : "Cancelled by owner",
                admin);
        return SaleResponse.fromEntity(updated, true);
    }

    @Transactional
    public SaleResponse returnItemByAdmin(
            Long saleId, Long itemId, ReturnCondition condition, String reason, Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));
        Sale updated = applyItemReturn(
                saleId,
                itemId,
                condition != null ? condition : ReturnCondition.RESELLABLE,
                reason != null && !reason.isBlank() ? reason.trim() : "Returned by owner",
                admin);
        return SaleResponse.fromEntity(updated, true);
    }

    private Sale applyBillCancel(Long saleId, ReturnCondition condition, String reason, User admin) {
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found."));
        if (sale.getStatus() == SaleStatus.CANCELLED) {
            throw new ConflictException("Bill is already cancelled.");
        }
        LocalDateTime now = LocalDateTime.now();
        for (SaleItem item : sale.getItems()) {
            if (item.getItemStatus() == SaleItemStatus.SOLD) {
                restoreItem(sale, item, condition, MovementType.CANCEL_RESTORE, "Bill cancelled: " + reason, admin, now);
            }
        }
        sale.setStatus(SaleStatus.CANCELLED);
        sale.setRefundedAmount(sale.getTotalMrpAmount().setScale(2, RoundingMode.HALF_UP));
        sale.setCancelledAt(now);
        sale.setCancelledBy(admin);
        sale.setCancelReason(reason);
        return saleRepository.save(sale);
    }

    private Sale applyItemReturn(Long saleId, Long itemId, ReturnCondition condition, String reason, User admin) {
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found."));
        if (sale.getStatus() == SaleStatus.CANCELLED) {
            throw new ConflictException("Bill is already cancelled.");
        }
        SaleItem target = sale.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Item not found on this invoice."));
        if (target.getItemStatus() != SaleItemStatus.SOLD) {
            throw new ConflictException("Item has already been returned.");
        }
        LocalDateTime now = LocalDateTime.now();
        restoreItem(sale, target, condition, MovementType.RETURN_IN, "Returned: " + reason, admin, now);

        BigDecimal refunded = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        boolean allReturned = true;
        for (SaleItem si : sale.getItems()) {
            if (si.getItemStatus() == SaleItemStatus.SOLD) {
                allReturned = false;
            } else {
                refunded = refunded.add(si.getLineMrp());
            }
        }
        sale.setRefundedAmount(refunded.min(sale.getTotalMrpAmount()));
        if (allReturned) {
            sale.setStatus(SaleStatus.CANCELLED);
            sale.setCancelledAt(now);
            sale.setCancelledBy(admin);
            sale.setCancelReason(reason);
        } else {
            sale.setStatus(SaleStatus.PARTIALLY_RETURNED);
        }
        return saleRepository.save(sale);
    }

    private void restoreItem(
            Sale sale, SaleItem item, ReturnCondition condition,
            MovementType movementType, String note, User admin, LocalDateTime now) {
        boolean damaged = condition == ReturnCondition.DAMAGED;
        item.setItemStatus(damaged ? SaleItemStatus.DAMAGED_RETURN : SaleItemStatus.RETURNED);
        item.setActiveBottleId(null); // frees unique lock so a resellable bottle can be sold again
        item.setReturnedAt(now);

        if (item.getBottle() != null) {
            Bottle bt = bottleRepository.findByIdForUpdate(item.getBottle().getId()).orElse(item.getBottle());
            bt.setStatus(damaged ? BottleStatus.DAMAGED : BottleStatus.AVAILABLE);
            if (!damaged) {
                bt.setSoldAt(null);
            }
            bottleRepository.save(bt);

            StockMovement m = new StockMovement();
            m.setBottle(bt);
            m.setProduct(item.getProduct());
            m.setQuantity(1);
            m.setSale(sale);
            m.setMovementType(damaged ? MovementType.DAMAGED : movementType);
            m.setPerformedBy(admin);
            m.setNote(note + " (" + sale.getInvoiceNumber() + ")");
            m.setCreatedAt(now);
            stockMovementRepository.save(m);
        } else {
            Product p = productRepository.findByIdForUpdate(item.getProduct().getId()).orElse(item.getProduct());
            int qty = item.getQuantity() == null ? 1 : item.getQuantity();
            if (!damaged && p.getTrackingMode() == TrackingMode.BULK_BARCODE) {
                p.setBulkQuantity((p.getBulkQuantity() == null ? 0 : p.getBulkQuantity()) + qty);
                productRepository.save(p);
            }
            StockMovement m = new StockMovement();
            m.setBottle(null);
            m.setProduct(p);
            m.setQuantity(qty);
            m.setSale(sale);
            m.setMovementType(damaged ? MovementType.DAMAGED : movementType);
            m.setPerformedBy(admin);
            m.setNote(note + " (" + sale.getInvoiceNumber() + ")");
            m.setCreatedAt(now);
            stockMovementRepository.save(m);
        }
    }
}
