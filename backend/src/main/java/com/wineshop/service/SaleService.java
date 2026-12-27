package com.wineshop.service;

import com.wineshop.dto.request.CheckoutRequest;
import com.wineshop.dto.response.BottleResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.entity.Bottle;
import com.wineshop.entity.Sale;
import com.wineshop.entity.SaleItem;
import com.wineshop.entity.ShopSettings;
import com.wineshop.entity.StockMovement;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.exception.BadRequestException;
import com.wineshop.exception.ConflictException;
import com.wineshop.exception.ForbiddenException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.BottleRepository;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaleService {

    private static final DateTimeFormatter INV_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BottleRepository bottleRepository;
    private final SaleRepository saleRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;
    private final ShopSettingsService shopSettingsService;

    public SaleService(
            BottleRepository bottleRepository,
            SaleRepository saleRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository,
            ShopSettingsService shopSettingsService) {
        this.bottleRepository = bottleRepository;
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

    @Transactional
    public SaleResponse checkout(CheckoutRequest request, Long sellerId) {
        Set<String> uniqueQrs = new LinkedHashSet<>();
        for (String raw : request.getQrCodes()) {
            if (raw == null || raw.trim().isEmpty()) {
                throw new BadRequestException("QR code in cart cannot be blank.");
            }
            String qr = raw.trim();
            if (!uniqueQrs.add(qr)) {
                throw new BadRequestException("Duplicate bottle in cart: " + qr);
            }
        }

        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller account not found."));
        ShopSettings settings = shopSettingsService.getSettingsEntity();
        BigDecimal taxRate = settings.getTaxRatePercent().setScale(2, RoundingMode.HALF_UP);

        // Lock all bottle rows in DB to eliminate concurrent double-selling race conditions
        List<Bottle> lockedBottles = bottleRepository.findAllByQrCodeInForUpdate(uniqueQrs);
        Map<String, Bottle> byQr = new LinkedHashMap<>();
        for (Bottle bt : lockedBottles) {
            byQr.put(bt.getQrCode(), bt);
        }

        // Re-verify every single bottle BEFORE making any updates (all-or-nothing transaction)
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

        LocalDateTime now = LocalDateTime.now();
        BigDecimal subtotalBase = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalTax = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalMrp = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        Sale sale = new Sale();
        sale.setInvoiceNumber(generateInvoiceNumber(settings.getInvoicePrefix()));
        sale.setSeller(seller);
        sale.setTotalBottles(uniqueQrs.size());
        sale.setTaxRatePercent(taxRate);
        sale.setPaymentMethod(request.getPaymentMethod());
        sale.setCreatedAt(now);

        for (String qr : uniqueQrs) {
            Bottle bt = byQr.get(qr);
            TaxCalculator.TaxBreakdown breakdown =
                    TaxCalculator.calculateInclusive(bt.getProduct().getMrpPrice(), taxRate);

            subtotalBase = subtotalBase.add(breakdown.getBasePrice());
            totalTax = totalTax.add(breakdown.getTaxAmount());
            totalMrp = totalMrp.add(breakdown.getMrp());

            SaleItem item = new SaleItem();
            item.setBottle(bt);
            item.setUnitMrp(breakdown.getMrp());
            item.setUnitBasePrice(breakdown.getBasePrice());
            item.setUnitTaxAmount(breakdown.getTaxAmount());
            sale.addItem(item);

            bt.setStatus(BottleStatus.SOLD);
            bt.setSoldAt(now);
            bottleRepository.save(bt);
        }

        sale.setSubtotalBase(subtotalBase);
        sale.setTaxAmount(totalTax);
        sale.setTotalMrpAmount(totalMrp);

        Sale savedSale = saleRepository.save(sale);

        for (String qr : uniqueQrs) {
            Bottle bt = byQr.get(qr);
            StockMovement movement = new StockMovement();
            movement.setBottle(bt);
            movement.setSale(savedSale);
            movement.setMovementType(MovementType.SALE);
            movement.setPerformedBy(seller);
            movement.setNote("Sold under invoice " + savedSale.getInvoiceNumber());
            movement.setCreatedAt(now);
            stockMovementRepository.save(movement);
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

    /** Dashboard figures, without loading the seller's whole sales history. */
    @Transactional(readOnly = true)
    public List<SaleResponse> recentSales(Long sellerId) {
        return saleRepository.findTop8BySellerIdOrderByCreatedAtDescIdDesc(sellerId).stream()
                .map(s -> SaleResponse.fromEntity(s, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public long countSales(Long sellerId, LocalDateTime from, LocalDateTime to) {
        return saleRepository.countBySellerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(sellerId, from, to);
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
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + saleId));
        return PdfReceiptGenerator.generateReceipt(sale, shopSettingsService.getSettingsEntity());
    }

    @Transactional(readOnly = true)
    public byte[] generateReceiptPdfForSeller(Long saleId, Long sellerId) {
        Sale sale = saleRepository.findByIdWithFullDetails(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + saleId));
        if (!sale.getSeller().getId().equals(sellerId)) {
            throw new ForbiddenException("You can only download receipts for your own sales.");
        }
        return PdfReceiptGenerator.generateReceipt(sale, shopSettingsService.getSettingsEntity());
    }

    private String generateInvoiceNumber(String prefix) {
        String cleanPrefix = (prefix == null || prefix.isBlank()) ? "INV" : prefix.trim().toUpperCase();
        String datePart = LocalDate.now().format(INV_DATE);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return cleanPrefix + "-" + datePart + "-" + suffix;
    }
}
