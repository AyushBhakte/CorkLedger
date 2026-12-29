package com.wineshop.service;

import com.wineshop.dto.request.BulkRegisterBottleRequest;
import com.wineshop.dto.request.GenerateBottlesRequest;
import com.wineshop.dto.request.RegisterBottleRequest;
import com.wineshop.dto.response.BottleResponse;
import com.wineshop.dto.response.QrCheckResponse;
import com.wineshop.entity.Bottle;
import com.wineshop.entity.Product;
import com.wineshop.entity.StockMovement;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.entity.enums.QrSource;
import com.wineshop.exception.BadRequestException;
import com.wineshop.exception.ConflictException;
import com.wineshop.exception.DuplicateResourceException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.BottleRepository;
import com.wineshop.repository.ProductRepository;
import com.wineshop.repository.StockMovementRepository;
import com.wineshop.repository.UserRepository;
import com.wineshop.util.QrCodeGenerator;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BottleService {

    private static final DateTimeFormatter COMPACT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BottleRepository bottleRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final UserRepository userRepository;

    public BottleService(
            BottleRepository bottleRepository,
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            UserRepository userRepository) {
        this.bottleRepository = bottleRepository;
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<BottleResponse> listBottles(
            Long productId, Long brandId, BottleStatus status, QrSource qrSource, String search) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return bottleRepository.searchBottles(productId, brandId, status, qrSource, cleanSearch)
                .stream()
                .map(BottleResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public QrCheckResponse checkQr(String rawQrCode) {
        String qr = normalizeQr(rawQrCode);
        boolean exists = bottleRepository.existsByQrCode(qr);
        return new QrCheckResponse(
                qr,
                exists,
                exists ? "This bottle is already registered" : "QR code is available for registration."
        );
    }

    @Transactional
    public BottleResponse registerSingleBottle(RegisterBottleRequest request, Long adminUserId) {
        Product product = findProductOrThrow(request.getProductId());
        User admin = findUserOrThrow(adminUserId);
        String qr = normalizeQr(request.getQrCode());

        if (bottleRepository.existsByQrCode(qr)) {
            throw new DuplicateResourceException("This bottle is already registered");
        }

        Bottle saved = persistBottleWithMovement(
                product, qr, QrSource.MANUFACTURER, admin,
                request.getNote() != null && !request.getNote().isBlank()
                        ? request.getNote().trim()
                        : "Single QR bottle registration"
        );
        return BottleResponse.fromEntity(saved);
    }

    @Transactional
    public List<BottleResponse> registerBulkBottles(BulkRegisterBottleRequest request, Long adminUserId) {
        Product product = findProductOrThrow(request.getProductId());
        User admin = findUserOrThrow(adminUserId);

        Set<String> uniqueQrs = new LinkedHashSet<>();
        for (String raw : request.getQrCodes()) {
            String qr = normalizeQr(raw);
            if (!uniqueQrs.add(qr)) {
                throw new BadRequestException("Duplicate QR code found in batch: " + qr);
            }
        }

        for (String qr : uniqueQrs) {
            if (bottleRepository.existsByQrCode(qr)) {
                throw new DuplicateResourceException("This bottle is already registered: " + qr);
            }
        }

        String note = (request.getNote() != null && !request.getNote().isBlank())
                ? request.getNote().trim()
                : "Bulk QR registration (" + uniqueQrs.size() + " bottles)";

        List<BottleResponse> results = new ArrayList<>();
        for (String qr : uniqueQrs) {
            Bottle saved = persistBottleWithMovement(product, qr, QrSource.MANUFACTURER, admin, note);
            results.add(BottleResponse.fromEntity(saved));
        }
        return results;
    }

    @Transactional
    public List<BottleResponse> generateShopQrBottles(GenerateBottlesRequest request, Long adminUserId) {
        Product product = findProductOrThrow(request.getProductId());
        User admin = findUserOrThrow(adminUserId);

        String datePart = LocalDate.now().format(COMPACT_DATE);
        String note = (request.getNote() != null && !request.getNote().isBlank())
                ? request.getNote().trim()
                : "Shop-generated QR stickers (" + request.getQuantity() + " bottles)";

        List<BottleResponse> results = new ArrayList<>();
        for (int i = 0; i < request.getQuantity(); i++) {
            String qr = generateUniqueShopQr(datePart);
            Bottle saved = persistBottleWithMovement(product, qr, QrSource.SHOP_GENERATED, admin, note);
            results.add(BottleResponse.fromEntity(saved));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public byte[] getQrStickerPng(Long bottleId, int size) {
        Bottle bottle = bottleRepository.findByIdWithDetails(bottleId)
                .orElseThrow(() -> new ResourceNotFoundException("Bottle not found with ID: " + bottleId));
        int safeSize = Math.max(120, Math.min(size, 600));
        return QrCodeGenerator.generatePng(bottle.getQrCode(), safeSize);
    }

    @Transactional
    public BottleResponse markBottleDamaged(Long bottleId, String note, Long adminUserId) {
        Bottle bottle = bottleRepository.findByIdForUpdate(bottleId)
                .orElseThrow(() -> new ResourceNotFoundException("Bottle not found with ID: " + bottleId));
        if (bottle.getStatus() != BottleStatus.AVAILABLE) {
            throw new ConflictException("Only AVAILABLE bottles can be marked as damaged. Current status: " + bottle.getStatus());
        }
        if (note != null && note.length() > 255) {
            throw new BadRequestException("Note must be at most 255 characters.");
        }
        User admin = findUserOrThrow(adminUserId);
        bottle.setStatus(BottleStatus.DAMAGED);
        bottleRepository.save(bottle);

        StockMovement movement = new StockMovement();
        movement.setBottle(bottle);
        movement.setProduct(bottle.getProduct());
        movement.setQuantity(1);
        movement.setMovementType(MovementType.DAMAGED);
        movement.setPerformedBy(admin);
        movement.setNote(note != null && !note.isBlank() ? note.trim() : "Marked as damaged/broken");
        stockMovementRepository.save(movement);

        return BottleResponse.fromEntity(bottleRepository.findByIdWithDetails(bottleId).orElseThrow());
    }

    private Bottle persistBottleWithMovement(
            Product product, String qrCode, QrSource qrSource, User admin, String note) {
        Bottle bottle = new Bottle();
        bottle.setProduct(product);
        bottle.setQrCode(qrCode);
        bottle.setQrSource(qrSource);
        bottle.setStatus(BottleStatus.AVAILABLE);
        bottle.setAddedBy(admin);
        Bottle saved = bottleRepository.save(bottle);

        StockMovement movement = new StockMovement();
        movement.setBottle(saved);
        movement.setProduct(product);
        movement.setQuantity(1);
        movement.setMovementType(MovementType.STOCK_IN);
        movement.setPerformedBy(admin);
        movement.setNote(note);
        stockMovementRepository.save(movement);
        return saved;
    }

    private String generateUniqueShopQr(String datePart) {
        for (int attempt = 0; attempt < 10; attempt++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
            String candidate = "WSP-" + datePart + "-" + suffix;
            if (!bottleRepository.existsByQrCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique shop QR code. Please retry.");
    }

    private String normalizeQr(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BadRequestException("QR code cannot be blank.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 150) {
            throw new BadRequestException("QR code exceeds maximum length of 150 characters.");
        }
        return trimmed;
    }

    private Product findProductOrThrow(Long productId) {
        return productRepository.findByIdWithBrand(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + productId));
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
    }
}
