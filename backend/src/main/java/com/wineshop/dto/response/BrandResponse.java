package com.wineshop.dto.response;

import com.wineshop.entity.Brand;
import com.wineshop.entity.enums.AccountStatus;
import java.time.LocalDateTime;

public class BrandResponse {

    private Long id;
    private String name;
    private String description;
    private AccountStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static BrandResponse fromEntity(Brand b) {
        BrandResponse dto = new BrandResponse();
        dto.id = b.getId();
        dto.name = b.getName();
        dto.description = b.getDescription();
        dto.status = b.getStatus();
        dto.createdAt = b.getCreatedAt();
        dto.updatedAt = b.getUpdatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
