package com.supermarket.dao;

import com.supermarket.model.CartItem;
import com.supermarket.util.DBConnection;
import com.supermarket.util.AppSession;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SaleDAO {
    private final ProductDAO productDAO = new ProductDAO();

    public String completeSale(List<CartItem> cartItems, BigDecimal discount, BigDecimal tax, BigDecimal paidAmount) {
        if (cartItems == null || cartItems.isEmpty()) throw new IllegalArgumentException("Cart is empty");
        if (discount == null) discount = BigDecimal.ZERO;
        if (tax == null) tax = BigDecimal.ZERO;
        if (paidAmount == null) paidAmount = BigDecimal.ZERO;

        BigDecimal grossTotal = cartItems.stream()
                .map(CartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netTotal = grossTotal.subtract(discount).add(tax);
        if (paidAmount.compareTo(netTotal) < 0) throw new IllegalArgumentException("Paid amount is less than net total");
        BigDecimal changeAmount = paidAmount.subtract(netTotal);
        String invoiceNo = generateInvoiceNo();

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            int saleId;
            String saleSql = """
                    INSERT INTO sales(invoice_no, user_id, gross_total, discount, tax, net_total, paid_amount, change_amount)
                    VALUES(?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement ps = con.prepareStatement(saleSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, invoiceNo);
                ps.setInt(2, AppSession.getCurrentUserId());
                ps.setBigDecimal(3, grossTotal);
                ps.setBigDecimal(4, discount);
                ps.setBigDecimal(5, tax);
                ps.setBigDecimal(6, netTotal);
                ps.setBigDecimal(7, paidAmount);
                ps.setBigDecimal(8, changeAmount);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Sale id was not generated");
                    saleId = keys.getInt(1);
                }
            }

            String itemSql = "INSERT INTO sale_items(sale_id, product_id, quantity, unit_price, line_total) VALUES(?,?,?,?,?)";
            try (PreparedStatement ps = con.prepareStatement(itemSql)) {
                for (CartItem item : cartItems) {
                    productDAO.reduceStock(con, item.getProductId(), item.getQuantity(), invoiceNo);
                    ps.setInt(1, saleId);
                    ps.setInt(2, item.getProductId());
                    ps.setInt(3, item.getQuantity());
                    ps.setBigDecimal(4, item.getUnitPrice());
                    ps.setBigDecimal(5, item.getLineTotal());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            con.commit();
            return invoiceNo;
        } catch (SQLException e) {
            throw new RuntimeException("Unable to complete sale: " + e.getMessage(), e);
        }
    }

    public Map<String, BigDecimal> salesByDayLast7() {
        Map<String, BigDecimal> data = new LinkedHashMap<>();
        LocalDate start = LocalDate.now().minusDays(6);
        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            data.put(d.getDayOfWeek().toString().substring(0, 3), BigDecimal.ZERO);
        }
        String sql = """
                SELECT DATE(sale_date) AS sale_day, COALESCE(SUM(net_total),0) AS revenue
                FROM sales
                WHERE DATE(sale_date) BETWEEN DATE_SUB(CURDATE(), INTERVAL 6 DAY) AND CURDATE()
                GROUP BY DATE(sale_date)
                ORDER BY sale_day
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LocalDate d = rs.getDate("sale_day").toLocalDate();
                data.put(d.getDayOfWeek().toString().substring(0, 3), rs.getBigDecimal("revenue"));
            }
        } catch (SQLException ignored) {}
        return data;
    }

    public Map<String, Integer> invoiceCountByDayLast7() {
        Map<String, Integer> data = new LinkedHashMap<>();
        LocalDate start = LocalDate.now().minusDays(6);
        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            data.put(d.getDayOfWeek().toString().substring(0, 3), 0);
        }
        String sql = """
                SELECT DATE(sale_date) AS sale_day, COUNT(*) AS invoice_count
                FROM sales
                WHERE DATE(sale_date) BETWEEN DATE_SUB(CURDATE(), INTERVAL 6 DAY) AND CURDATE()
                GROUP BY DATE(sale_date)
                ORDER BY sale_day
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LocalDate d = rs.getDate("sale_day").toLocalDate();
                data.put(d.getDayOfWeek().toString().substring(0, 3), rs.getInt("invoice_count"));
            }
        } catch (SQLException ignored) {}
        return data;
    }

    public Map<String, BigDecimal> monthlyRevenueTrend() {
        Map<String, BigDecimal> data = new LinkedHashMap<>();
        LocalDate month = LocalDate.now().minusMonths(5).withDayOfMonth(1);
        for (int i = 0; i < 6; i++) {
            LocalDate d = month.plusMonths(i);
            data.put(d.getMonth().toString().substring(0, 3), BigDecimal.ZERO);
        }
        String sql = """
                SELECT DATE_FORMAT(sale_date, '%b') AS month_name, COALESCE(SUM(net_total),0) AS revenue
                FROM sales
                WHERE sale_date >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH)
                GROUP BY YEAR(sale_date), MONTH(sale_date), DATE_FORMAT(sale_date, '%b')
                ORDER BY YEAR(sale_date), MONTH(sale_date)
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) data.put(rs.getString("month_name"), rs.getBigDecimal("revenue"));
        } catch (SQLException ignored) {}
        return data;
    }

    public Map<String, Integer> bestSellingProducts(int limit) {
        String sql = """
                SELECT p.name, COALESCE(SUM(si.quantity),0) AS units_sold
                FROM sale_items si
                JOIN products p ON si.product_id = p.id
                GROUP BY p.id, p.name
                ORDER BY units_sold DESC
                LIMIT ?
                """;
        Map<String, Integer> data = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) data.put(shortLabel(rs.getString("name")), rs.getInt("units_sold"));
            }
        } catch (SQLException ignored) {}
        if (data.isEmpty()) data.put("No Sales", 0);
        return data;
    }

    public Map<String, BigDecimal> salesByCategory() {
        String sql = """
                SELECT COALESCE(c.name, 'General') AS category_name, COALESCE(SUM(si.line_total),0) AS sales_amount
                FROM sale_items si
                JOIN products p ON si.product_id = p.id
                LEFT JOIN categories c ON p.category_id = c.id
                GROUP BY COALESCE(c.name, 'General')
                ORDER BY sales_amount DESC
                """;
        Map<String, BigDecimal> data = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) data.put(rs.getString("category_name"), rs.getBigDecimal("sales_amount"));
        } catch (SQLException ignored) {}
        if (data.isEmpty()) data.put("No Sales", BigDecimal.ZERO);
        return data;
    }

    public BigDecimal monthlyRevenue() {
        return money("SELECT COALESCE(SUM(net_total),0) FROM sales WHERE YEAR(sale_date)=YEAR(CURDATE()) AND MONTH(sale_date)=MONTH(CURDATE())");
    }

    public BigDecimal monthlyProfit() {
        String sql = """
                SELECT COALESCE(SUM((si.unit_price - p.purchase_price) * si.quantity),0) AS profit
                FROM sale_items si
                JOIN sales s ON si.sale_id = s.id
                JOIN products p ON si.product_id = p.id
                WHERE YEAR(s.sale_date)=YEAR(CURDATE()) AND MONTH(s.sale_date)=MONTH(CURDATE())
                """;
        return money(sql);
    }

    public int countInvoicesToday() {
        String sql = "SELECT COUNT(*) FROM sales WHERE DATE(sale_date)=CURDATE()";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }

    private BigDecimal money(String sql) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        } catch (SQLException e) {
            return BigDecimal.ZERO;
        }
    }

    private String shortLabel(String value) {
        if (value == null) return "Unknown";
        return value.length() > 18 ? value.substring(0, 18) + "…" : value;
    }

    private String generateInvoiceNo() {
        return "INV-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    }
}
