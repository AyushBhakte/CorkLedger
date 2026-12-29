package com.wineshop.dto.response;

import com.wineshop.entity.Supplier;
import com.wineshop.entity.enums.AccountStatus;
import java.time.LocalDateTime;

public class SupplierResponse {

    private Long id;
    private String name;
    private String phone;
    private String gstNo;
    private String address;
    private AccountStatus status;
    private LocalDateTime createdAt;

    public static SupplierResponse fromEntity(Supplier s) {
        SupplierResponse r = new SupplierResponse();
        r.id = s.getId();
        r.name = s.getName();
        r.phone = s.getPhone();
        r.gstNo = s.getGstNo();
        r.address = s.getAddress();
        r.status = s.getStatus();
        r.createdAt = s.getCreatedAt();
        return r;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getGstNo() { return gstNo; }
    public String getAddress() { return address; }
    public AccountStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
