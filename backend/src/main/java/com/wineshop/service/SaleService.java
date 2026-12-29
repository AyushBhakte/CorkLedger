package com.wineshop.service;

import com.wineshop.dto.request.CheckoutRequest;
import com.wineshop.dto.response.BottleResponse;
import com.wineshop.dto.response.ProductResponse;
import com.wineshop.dto.response.SaleLookupResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.entity.Bottle;
import com.wineshop.entity.Product;
import com.wineshop.entity.Sale;
import com.wineshop.entity.SaleItem;
import com.wineshop.entity.ShopSettings;
import com.wineshop.entity.StockMovement;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.entity.enums.SaleItemStatus;
import com.wineshop.entity.enums.SaleStatus;
import com.wineshop.entity.enums.TrackingMode;
import com.wineshop.exception.BadRequestException;
import com.wineshop.exception.ConflictException;
import com.wineshop.exception.ForbiddenException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.BottleRepository;
import com.wineshop.repository.ProductRepository;
import com.wineshop.repository.SaleRepository;
import com.wineshop.repository.StockMovementRepository;
import com.wineshop.repository.UserRepository;
import com.wineshop.util.PdfReceiptGenerator;
import com.wineshop.util.TaxCalculator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaleService {

    private static final DateTimeFormatter INV_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BottleRepository bottleRepository;
    private final ProductRepository productRepository;
    private final SaleRepository saleRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;
    private final ShopSettingsService shopSettingsService;

    public SaleService(
            BottleRepository bottleRepository,
            ProductRepository productRepository,
            SaleRepository saleRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository,
            ShopSettingsService shopSettingsService) {
        this.bottleRepository = bottleRepository;
        this.productRepository = productRepository;
        this.saleRepository = saleRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
        this.shopSettingsService = shopSettingsService;
    }

    @Transactional(readOnly = true)
    public BottleResponse lookupBottleForSale(String rawQrCode) {
        if (rawQrCode == null || rawQrCode.trim().isEmpty()) {
            throw new BadRequestException("QR code cannot be blank.");
        }
        String qr = rawQrCode.trim();
        Bottle bottle = bottleRepository.findByQrCodeWithDetails(qr)
                .orElseThrow(() -> new ResourceNotFoundException("Unregistered QR code: this bottle is not in inventory."));

        if (bottle.getStatus() == BottleStatus.SOLD) {
            throw new ConflictException("This bottle has already been sold (QR: " + qr + ").");
        }
        if (bottle.getStatus() == BottleStatus.DAMAGED) {
            throw new ConflictException("This bottle is marked as DAMAGED and cannot be sold.");
        }
        if (bottle.getProduct().getStatus() != AccountStatus.ACTIVE
                || bottle.getProduct().getBrand().getStatus() != AccountStatus.ACTIVE) {
            throw new ConflictException("This product or brand is currently inactive and cannot be sold.");
        }
        return BottleResponse.fromEntity(bottle);
    }

    /** Unified lookup: checks physical QR bottle first, then company barcode for bulk items (e.g., beer). */
    @Transactional(readOnly = true)
    public SaleLookupResponse lookupCodeForSale(String rawCode) {
        if (rawCode == null || rawCode.trim().isEmpty()) {
            throw new BadRequestException("Scan code or barcode cannot be blank.");
        }
        String code = rawCode.trim();
        Optional<Bottle> maybeBottle = bottleRepository.findByQrCodeWithDetails(code);
        if (maybeBottle.isPresent()) {
            return SaleLookupResponse.forQrBottle(lookupBottleForSale(code));
        }

        Optional<Product> maybeBulk = productRepository.findFirstByEanBarcodeAndTrackingMode(code, TrackingMode.BULK_BARCODE);
        if (maybeBulk.isPresent()) {
            Product p = maybeBulk.get();
            if (p.getStatus() != AccountStatus.ACTIVE || p.getBrand().getStatus() != AccountStatus.ACTIVE) {
                throw new ConflictException("This product or brand is currently inactive.");
            }
            if (p.getBulkQuantity() == null || p.getBulkQuantity() <= 0) {
                throw new ConflictException("Out of stock: " + p.getBrand().getName() + " " + p.getName() + ".");
            }
            int threshold = shopSettingsService.getSettingsEntity().getDefaultLowStockThreshold();
            return SaleLookupResponse.forBulkProduct(
                    ProductResponse.fromEntity(p, p.getBulkQuantity(), 0, 0, threshold, false));
        }

        throw new ResourceNotFoundException("No registered bottle QR or bulk barcode found for: " + code);
    }

    @Transactional
    public SaleResponse checkout(CheckoutRequest request, Long sellerId) {
        List<String> rawQrs = request.getQrCodes() == null ? List.of() : request.getQrCodes();
        List<CheckoutRequest.BulkCartItem> rawBulk = request.getBulkItems() == null ? List.of() : request.getBulkItems();

        if (rawQrs.isEmpty() && rawBulk.isEmpty()) {
            throw new BadRequestException("Billing cart cannot be empty.");
        }

        Set<String> uniqueQrs = new LinkedHashSet<>();
        for (String raw : rawQrs) {
            if (raw == null || raw.trim().isEmpty()) {
                throw new BadRequestException("QR code in cart cannot be blank.");
            }
            String qr = raw.trim();
            if (!uniqueQrs.add(qr)) {
                throw new BadRequestException("Duplicate bottle in cart: " + qr);
            }
        }

        Map<Long, Integer> bulkQtyByProduct = new LinkedHashMap<>();
        for (CheckoutRequest.BulkCartItem bi : rawBulk) {
            bulkQtyByProduct.merge(bi.getProductId(), bi.getQuantity(), Integer::sum);
        }

        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller account not found."));
        ShopSettings settings = shopSettingsService.getSettingsEntity();
        BigDecimal taxRate = settings.getTaxRatePercent().setScale(2, RoundingMode.HALF_UP);

        // Lock QR bottles
        Map<String, Bottle> byQr = new LinkedHashMap<>();
        if (!uniqueQrs.isEmpty()) {
            List<Bottle> lockedBottles = bottleRepository.findAllByQrCodeInForUpdate(uniqueQrs);
            for (Bottle bt : lockedBottles) {
                byQr.put(bt.getQrCode(), bt);
            }
            for (String qr : uniqueQrs) {
                Bottle bt = byQr.get(qr);
                if (bt == null) {
                    throw new ResourceNotFoundException("Unregistered QR code in cart: " + qr);
                }
                if (bt.getStatus() != BottleStatus.AVAILABLE) {
                    throw new ConflictException("Bottle " + qr + " is not available (status: " + bt.getStatus() + ").");
                }
                if (bt.getProduct().getStatus() != AccountStatus.ACTIVE
                        || bt.getProduct().getBrand().getStatus() != AccountStatus.ACTIVE) {
                    throw new ConflictException("Product or brand for bottle " + qr + " is inactive.");
                }
            }
        }

        // Lock bulk barcode products
        Map<Long, Product> lockedBulk = new LinkedHashMap<>();
        if (!bulkQtyByProduct.isEmpty()) {
            for (Product p : productRepository.findAllByIdInForUpdate(bulkQtyByProduct.keySet())) {
                lockedBulk.put(p.getId(), p);
            }
            for (Map.Entry<Long, Integer> entry : bulkQtyByProduct.entrySet()) {
                Product p = lockedBulk.get(entry.getKey());
                if (p == null) {
                    throw new ResourceNotFoundException("Product not found with ID: " + entry.getKey());
                }
                if (p.getTrackingMode() != TrackingMode.BULK_BARCODE) {
                    throw new BadRequestException(p.getName() + " must be sold by scanning individual QR bottles.");
                }
                if (p.getStatus() != AccountStatus.ACTIVE || p.getBrand().getStatus() != AccountStatus.ACTIVE) {
                    throw new ConflictException("Product or brand for " + p.getName() + " is inactive.");
                }
                int have = p.getBulkQuantity() == null ? 0 : p.getBulkQuantity();
                if (have < entry.getValue()) {
                    throw new ConflictException("Not enough stock for " + p.getName() + ". Available: " + have);
                }
            }
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal subtotalBase = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalTax = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalMrp = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int totalUnits = uniqueQrs.size();
        for (int q : bulkQtyByProduct.values()) totalUnits += q;

        Sale sale = new Sale();
        sale.setInvoiceNumber(generateInvoiceNumber(settings.getInvoicePrefix()));
        sale.setSeller(seller);
        sale.setCustomerPhone(cleanPhone(request.getCustomerPhone()));
        sale.setTotalBottles(totalUnits);
        sale.setTaxRatePercent(taxRate);
        sale.setPaymentMethod(request.getPaymentMethod());
        sale.setStatus(SaleStatus.COMPLETED);
        sale.setRefundedAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        sale.setCreatedAt(now);

        List<StockMovement> pendingMovements = new ArrayList<>();

        // QR bottle line items
        for (String qr : uniqueQrs) {
            Bottle bt = byQr.get(qr);
            Product prod = bt.getProduct();
            TaxCalculator.TaxBreakdown breakdown = TaxCalculator.calculateInclusive(prod.getMrpPrice(), taxRate);

            subtotalBase = subtotalBase.add(breakdown.getBasePrice());
            totalTax = totalTax.add(breakdown.getTaxAmount());
            totalMrp = totalMrp.add(breakdown.getMrp());

            SaleItem item = new SaleItem();
            item.setProduct(prod);
            item.setBottle(bt);
            item.setActiveBottleId(bt.getId());
            item.setQuantity(1);
            item.setUnitPurchasePrice(prod.getPurchasePrice().setScale(2, RoundingMode.HALF_UP));
            item.setUnitMrp(breakdown.getMrp());
            item.setUnitBasePrice(breakdown.getBasePrice());
            item.setUnitTaxAmount(breakdown.getTaxAmount());
            item.setItemStatus(SaleItemStatus.SOLD);
            sale.addItem(item);

            bt.setStatus(BottleStatus.SOLD);
            bt.setSoldAt(now);
            bottleRepository.save(bt);

            StockMovement m = new StockMovement();
            m.setBottle(bt);
            m.setProduct(prod);
            m.setQuantity(1);
            m.setMovementType(MovementType.SALE);
            m.setPerformedBy(seller);
            m.setCreatedAt(now);
            pendingMovements.add(m);
        }

        // Bulk barcode line items (e.g., beer)
        for (Map.Entry<Long, Integer> entry : bulkQtyByProduct.entrySet()) {
            Product prod = lockedBulk.get(entry.getKey());
            int qty = entry.getValue();
            BigDecimal qDec = BigDecimal.valueOf(qty);
            TaxCalculator.TaxBreakdown breakdown = TaxCalculator.calculateInclusive(prod.getMrpPrice(), taxRate);

            subtotalBase = subtotalBase.add(breakdown.getBasePrice().multiply(qDec));
            totalTax = totalTax.add(breakdown.getTaxAmount().multiply(qDec));
            totalMrp = totalMrp.add(breakdown.getMrp().multiply(qDec));

            SaleItem item = new SaleItem();
            item.setProduct(prod);
            item.setBottle(null);
            item.setActiveBottleId(null);
            item.setQuantity(qty);
            item.setUnitPurchasePrice(prod.getPurchasePrice().setScale(2, RoundingMode.HALF_UP));
            item.setUnitMrp(breakdown.getMrp());
            item.setUnitBasePrice(breakdown.getBasePrice());
            item.setUnitTaxAmount(breakdown.getTaxAmount());
            item.setItemStatus(SaleItemStatus.SOLD);
            sale.addItem(item);

            prod.setBulkQuantity(prod.getBulkQuantity() - qty);
            productRepository.save(prod);

            StockMovement m = new StockMovement();
            m.setBottle(null);
            m.setProduct(prod);
            m.setQuantity(qty);
            m.setMovementType(MovementType.SALE);
            m.setPerformedBy(seller);
            m.setCreatedAt(now);
            pendingMovements.add(m);
        }

        sale.setSubtotalBase(subtotalBase);
        sale.setTaxAmount(totalTax);
        sale.setTotalMrpAmount(totalMrp);

        // Record exact payment split (supports single mode or SPLIT across Cash / UPI / Card)
        if (request.getPaymentMethod() == com.wineshop.entity.enums.PaymentMethod.SPLIT) {
            BigDecimal cashAmt = request.getCashAmount() != null ? request.getCashAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal upiAmt = request.getUpiAmount() != null ? request.getUpiAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal cardAmt = request.getCardAmount() != null ? request.getCardAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            if (cashAmt.compareTo(BigDecimal.ZERO) < 0 || upiAmt.compareTo(BigDecimal.ZERO) < 0 || cardAmt.compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Split payment amounts cannot be negative.");
            }
            if (cashAmt.add(upiAmt).add(cardAmt).compareTo(totalMrp) != 0) {
                throw new BadRequestException("Split payment amounts must add up exactly to " + totalMrp + ".");
            }
            sale.setCashAmount(cashAmt);
            sale.setUpiAmount(upiAmt);
            sale.setCardAmount(cardAmt);
        } else if (request.getPaymentMethod() == com.wineshop.entity.enums.PaymentMethod.CASH) {
            sale.setCashAmount(totalMrp);
            sale.setUpiAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            sale.setCardAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        } else if (request.getPaymentMethod() == com.wineshop.entity.enums.PaymentMethod.UPI) {
            sale.setCashAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            sale.setUpiAmount(totalMrp);
            sale.setCardAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        } else {
            sale.setCashAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            sale.setUpiAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            sale.setCardAmount(totalMrp);
        }

        Sale savedSale = saleRepository.save(sale);
        for (StockMovement m : pendingMovements) {
            m.setSale(savedSale);
            m.setNote("Sold under invoice " + savedSale.getInvoiceNumber());
            stockMovementRepository.save(m);
        }

        Sale full = saleRepository.findByIdWithFullDetails(savedSale.getId()).orElse(savedSale);
        return SaleResponse.fromEntity(full, true);
    }

    @Transactional(readOnly = true)
    public List<SaleResponse> listSales(Long sellerId, LocalDate fromDate, LocalDate toDate) {
        LocalDateTime from = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime to = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
        return saleRepository.findSalesFiltered(sellerId, from, to).stream()
                .map(s -> SaleResponse.fromEntity(s, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SaleResponse> recentSales(Long sellerId) {
        return saleRepository.findTop8BySellerIdOrderByCreatedAtDescIdDesc(sellerId).stream()
                .map(s -> SaleResponse.fromEntity(s, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public long countSales(Long sellerId, LocalDateTime from, LocalDateTime to) {
        return saleRepository.countActiveBySellerBetween(sellerId, from, to);
    }

    @Transactional(readOnly = true)
    public SaleResponse getSaleForAdmin(Long saleId) {
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + saleId));
        return SaleResponse.fromEntity(sale, true);
    }

    @Transactional(readOnly = true)
    public SaleResponse getSaleForSeller(Long saleId, Long sellerId) {
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + saleId));
        if (!sale.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("You can only view your own sales.");
        }
        return SaleResponse.fromEntity(sale, true);
    }

    @Transactional(readOnly = true)
    public byte[] generateReceiptPdfForAdmin(Long saleId) {
        return generateReceiptPdfForAdmin(saleId, "a5");
    }

    @Transactional(readOnly = true)
    public byte[] generateReceiptPdfForAdmin(Long saleId, String format) {
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + saleId));
        return PdfReceiptGenerator.generateReceipt(sale, shopSettingsService.getSettingsEntity(), format);
    }

    @Transactional(readOnly = true)
    public byte[] generateReceiptPdfForSeller(Long saleId, Long sellerId) {
        return generateReceiptPdfForSeller(saleId, sellerId, "a5");
    }

    @Transactional(readOnly = true)
    public byte[] generateReceiptPdfForSeller(Long saleId, Long sellerId, String format) {
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + saleId));
        if (!sale.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("You can only download receipts for your own sales.");
        }
        return PdfReceiptGenerator.generateReceipt(sale, shopSettingsService.getSettingsEntity(), format);
    }

    private String cleanPhone(String phone) {
        if (phone == null) return null;
        String digits = phone.replaceAll("[^0-9+]", "");
        return digits.isEmpty() ? null : (digits.length() > 20 ? digits.substring(0, 20) : digits);
    }

    private String generateInvoiceNumber(String prefix) {
        String cleanPrefix = (prefix == null || prefix.isBlank()) ? "INV" : prefix.trim().toUpperCase();
        String datePart = LocalDate.now().format(INV_DATE);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return cleanPrefix + "-" + datePart + "-" + suffix;
    }
}
