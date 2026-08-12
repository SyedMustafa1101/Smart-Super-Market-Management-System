package com.supermarket.model;

import java.math.BigDecimal;

public class EmployeePerformance {
    private String employeeCode;
    private String employeeName;
    private String jobRole;
    private int totalBillsCreated;
    private BigDecimal totalSalesHandled;
    private double attendancePercentage;
    private int productsAdded;
    private int productsUpdated;
    private int lowStockActions;

    public EmployeePerformance(String employeeCode, String employeeName, String jobRole, int totalBillsCreated,
                               BigDecimal totalSalesHandled, double attendancePercentage, int productsAdded,
                               int productsUpdated, int lowStockActions) {
        this.employeeCode = employeeCode; this.employeeName = employeeName; this.jobRole = jobRole;
        this.totalBillsCreated = totalBillsCreated; this.totalSalesHandled = totalSalesHandled == null ? BigDecimal.ZERO : totalSalesHandled;
        this.attendancePercentage = attendancePercentage; this.productsAdded = productsAdded; this.productsUpdated = productsUpdated;
        this.lowStockActions = lowStockActions;
    }

    public String getEmployeeCode() { return employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public String getJobRole() { return jobRole; }
    public int getTotalBillsCreated() { return totalBillsCreated; }
    public BigDecimal getTotalSalesHandled() { return totalSalesHandled; }
    public double getAttendancePercentage() { return attendancePercentage; }
    public String getAttendanceText() { return String.format("%.1f%%", attendancePercentage); }
    public int getProductsAdded() { return productsAdded; }
    public int getProductsUpdated() { return productsUpdated; }
    public int getLowStockActions() { return lowStockActions; }
}
