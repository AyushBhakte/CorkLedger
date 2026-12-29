package com.wineshop.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SupplierRequest {

    @NotBlank(message = "Supplier name is required.")
    @Size(max = 150)
    private String name;

    @Size(max = 25)
    private String phone;

    @Size(max = 50)
    private String gstNo;

    @Size(max = 300)
    private String address;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getGstNo() { return gstNo; }
    public void setGstNo(String gstNo) { this.gstNo = gstNo; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}
