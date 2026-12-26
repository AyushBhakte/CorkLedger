package com.wineshop.dto.response;

import com.wineshop.entity.User;
import com.wineshop.entity.enums.AccountStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SellerResponse {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private AccountStatus status;
    private long totalSalesCount;
    private long totalBottlesSold;
    private BigDecimal totalRevenue;
    private LocalDateTime createdAt;

    public static SellerResponse fromEntity(
            User u, long salesCount, long bottlesSold, BigDecimal revenue) {
        SellerResponse dto = new SellerResponse();
        dto.id = u.getId();
        dto.fullName = u.getFullName();
        dto.email = u.getEmail();
        dto.phone = u.getPhone();
        dto.status = u.getStatus();
        dto.totalSalesCount = salesCount;
        dto.totalBottlesSold = bottlesSold;
        dto.totalRevenue = revenue != null ? revenue : BigDecimal.ZERO;
        dto.createdAt = u.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public long getTotalSalesCount() {
        return totalSalesCount;
    }

    public long getTotalBottlesSold() {
        return totalBottlesSold;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
