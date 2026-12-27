package com.wineshop.service;

import com.wineshop.dto.request.CreateSellerRequest;
import com.wineshop.dto.request.UpdateSellerRequest;
import com.wineshop.dto.response.SellerResponse;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.Role;
import com.wineshop.exception.DuplicateResourceException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.SaleRepository;
import com.wineshop.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import com.wineshop.security.PasswordPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SellerManagementService {

    private final UserRepository userRepository;
    private final SaleRepository saleRepository;
    private final PasswordEncoder passwordEncoder;

    public SellerManagementService(
            UserRepository userRepository,
            SaleRepository saleRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.saleRepository = saleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<SellerResponse> listSellers() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.SELLER).stream()
                .map(this::toSellerResponse)
                .toList();
    }

    @Transactional
    public SellerResponse createSeller(CreateSellerRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("An account with email '" + email + "' already exists.");
        }
        User seller = new User();
        seller.setFullName(request.getFullName().trim());
        seller.setEmail(email);
        seller.setPhone(trimToNull(request.getPhone()));
        PasswordPolicy.requireEncodable(request.getPassword());
        seller.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        seller.setRole(Role.SELLER);
        seller.setStatus(AccountStatus.ACTIVE);
        return SellerResponse.fromEntity(userRepository.save(seller), 0, 0, BigDecimal.ZERO);
    }

    @Transactional
    public SellerResponse updateSeller(Long id, UpdateSellerRequest request) {
        User seller = findSellerOrThrow(id);
        String email = request.getEmail().trim().toLowerCase();
        if (!seller.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Another account with email '" + email + "' already exists.");
        }
        seller.setFullName(request.getFullName().trim());
        seller.setEmail(email);
        seller.setPhone(trimToNull(request.getPhone()));
        return toSellerResponse(userRepository.save(seller));
    }

    @Transactional
    public SellerResponse updateStatus(Long id, AccountStatus status) {
        User seller = findSellerOrThrow(id);
        seller.setStatus(status);
        return toSellerResponse(userRepository.save(seller));
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User seller = findSellerOrThrow(id);
        PasswordPolicy.requireEncodable(newPassword);
        seller.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(seller);
    }

    @Transactional(readOnly = true)
    public SellerResponse getSellerPerformance(Long id) {
        return toSellerResponse(findSellerOrThrow(id));
    }

    private User findSellerOrThrow(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller not found with ID: " + id));
        if (user.getRole() != Role.SELLER) {
            throw new ResourceNotFoundException("Seller not found with ID: " + id);
        }
        return user;
    }

    private SellerResponse toSellerResponse(User user) {
        List<Object[]> summary = saleRepository.summarizeSellerLifetime(user.getId());
        BigDecimal revenue = BigDecimal.ZERO;
        long bottles = 0;
        long count = 0;
        if (!summary.isEmpty()) {
            Object[] row = summary.get(0);
            revenue = (BigDecimal) row[0];
            bottles = ((Number) row[1]).longValue();
            count = ((Number) row[2]).longValue();
        }
        return SellerResponse.fromEntity(user, count, bottles, revenue);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
