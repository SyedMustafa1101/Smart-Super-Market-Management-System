package com.supermarket.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Product {
    private int id;
    private String barcode;
    private String name;
    private String category;
    private String supplierName;
    private int quantity;
    private int lowStockLimit;
    private BigDecimal purchasePrice;
    private BigDecimal salePrice;
    private LocalDate manufacturingDate;
    private LocalDate expiryDate;
    private String imagePath;
    private String status;

    public Product() {}

    public Product(int id, String barcode, String name, String category, String supplierName,
                   int quantity, int lowStockLimit, BigDecimal purchasePrice, BigDecimal salePrice,
                   LocalDate manufacturingDate, LocalDate expiryDate, String imagePath, String status) {
        this.id = id;
        this.barcode = barcode;
        this.name = name;
        this.category = category;
        this.supplierName = supplierName;
        this.quantity = quantity;
        this.lowStockLimit = lowStockLimit;
        this.purchasePrice = purchasePrice;
        this.salePrice = salePrice;
        this.manufacturingDate = manufacturingDate;
        this.expiryDate = expiryDate;
        this.imagePath = imagePath;
        this.status = status;
    }

    public long getDaysRemaining() {
        if (expiryDate == null) return 9999;
        return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    public boolean isExpiringSoon() {
        long days = getDaysRemaining();
        return days >= 0 && days <= 7;
    }

    public boolean isExpired() {
        return getDaysRemaining() < 0;
    }

    public boolean isLowStock() {
        return quantity <= lowStockLimit;
    }

    public String getExpiryLabel() {
        if (isExpired()) return "Expired";
        if (isExpiringSoon()) return "Expires in " + getDaysRemaining() + " day(s)";
        return "Safe";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public int getLowStockLimit() { return lowStockLimit; }
    public void setLowStockLimit(int lowStockLimit) { this.lowStockLimit = lowStockLimit; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }
    public BigDecimal getSalePrice() { return salePrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }
    public LocalDate getManufacturingDate() { return manufacturingDate; }
    public void setManufacturingDate(LocalDate manufacturingDate) { this.manufacturingDate = manufacturingDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
