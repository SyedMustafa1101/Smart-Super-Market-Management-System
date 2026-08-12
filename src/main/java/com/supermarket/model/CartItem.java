package com.supermarket.model;

import java.math.BigDecimal;

public class CartItem {
    private Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getProductId() { return product.getId(); }
    public String getBarcode() { return product.getBarcode(); }
    public String getProductName() { return product.getName(); }
    public BigDecimal getUnitPrice() { return product.getSalePrice(); }
    public BigDecimal getLineTotal() {
        if (product.getSalePrice() == null) return BigDecimal.ZERO;
        return product.getSalePrice().multiply(BigDecimal.valueOf(quantity));
    }
}
