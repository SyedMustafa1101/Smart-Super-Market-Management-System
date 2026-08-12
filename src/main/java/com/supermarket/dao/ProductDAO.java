package com.supermarket.dao;

import com.supermarket.model.Product;
import com.supermarket.util.DBConnection;
import com.supermarket.util.AppSession;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProductDAO {

    public List<Product> findAll() {
        updateExpiryStatuses();
        String sql = """
                SELECT p.*, c.name AS category_name, s.name AS supplier_name
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.id
                LEFT JOIN suppliers s ON p.supplier_id = s.id
                WHERE p.is_deleted = 0
                ORDER BY p.id DESC
                """;
        List<Product> products = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) products.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Unable to load products", e);
        }
        return products;
    }

    public List<Product> findExpiringSoon(int days) {
        updateExpiryStatuses();
        String sql = """
                SELECT p.*, c.name AS category_name, s.name AS supplier_name
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.id
                LEFT JOIN suppliers s ON p.supplier_id = s.id
                WHERE p.is_deleted = 0
                  AND p.expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL ? DAY)
                ORDER BY p.expiry_date ASC
                """;
        return queryByDays(sql, days);
    }

    public List<Product> findExpired() {
        updateExpiryStatuses();
        String sql = """
                SELECT p.*, c.name AS category_name, s.name AS supplier_name
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.id
                LEFT JOIN suppliers s ON p.supplier_id = s.id
                WHERE p.is_deleted = 0 AND p.expiry_date < CURDATE()
                ORDER BY p.expiry_date ASC
                """;
        List<Product> products = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) products.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Unable to load expired products", e);
        }
        return products;
    }

    public List<Product> searchProducts(String keyword) {
        updateExpiryStatuses();
        String safeKeyword = keyword == null ? "" : keyword.trim().toLowerCase();
        if (safeKeyword.isEmpty()) return findAll();
        String sql = """
                SELECT p.*, c.name AS category_name, s.name AS supplier_name
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.id
                LEFT JOIN suppliers s ON p.supplier_id = s.id
                WHERE p.is_deleted = 0
                  AND (LOWER(p.name) LIKE ? OR LOWER(p.barcode) LIKE ? OR LOWER(c.name) LIKE ? OR LOWER(s.name) LIKE ? OR LOWER(p.status) LIKE ?)
                ORDER BY p.id DESC
                """;
        List<Product> products = new ArrayList<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            String q = "%" + safeKeyword + "%";
            for (int i = 1; i <= 5; i++) ps.setString(i, q);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) products.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to search products", e);
        }
        return products;
    }

    public void updateProduct(Product product) {
        validateProduct(product);
        if (product.getId() <= 0) throw new IllegalArgumentException("Please select a valid product to edit");
        String sql = """
                UPDATE products
                SET barcode = ?, name = ?, category_id = ?, supplier_id = ?, quantity = ?, low_stock_limit = ?,
                    purchase_price = ?, sale_price = ?, manufacturing_date = ?, expiry_date = ?, image_path = ?, status = ?
                WHERE id = ? AND is_deleted = 0
                """;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            int categoryId = getOrCreateCategory(con, product.getCategory());
            int supplierId = getOrCreateSupplier(con, product.getSupplierName());
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, product.getBarcode());
                ps.setString(2, product.getName());
                ps.setInt(3, categoryId);
                ps.setInt(4, supplierId);
                ps.setInt(5, product.getQuantity());
                ps.setInt(6, product.getLowStockLimit());
                ps.setBigDecimal(7, product.getPurchasePrice());
                ps.setBigDecimal(8, product.getSalePrice());
                ps.setDate(9, Date.valueOf(product.getManufacturingDate()));
                ps.setDate(10, Date.valueOf(product.getExpiryDate()));
                ps.setString(11, product.getImagePath());
                ps.setString(12, calculateStatus(product));
                ps.setInt(13, product.getId());
                int rows = ps.executeUpdate();
                if (rows == 0) throw new SQLException("Product was not found or has already been deleted");
            }
            insertInventoryLog(con, product.getId(), "EDIT", 0, "Product details updated");
            con.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Unable to update product. Check if barcode is duplicate.", e);
        }
    }

    public Product findByBarcode(String barcode) {
        String sql = """
                SELECT p.*, c.name AS category_name, s.name AS supplier_name
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.id
                LEFT JOIN suppliers s ON p.supplier_id = s.id
                WHERE p.is_deleted = 0 AND p.barcode = ?
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, barcode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to find product by barcode", e);
        }
    }

    public void addProduct(Product product) {
        validateProduct(product);
        String sql = """
                INSERT INTO products(barcode, name, category_id, supplier_id, quantity, low_stock_limit,
                purchase_price, sale_price, manufacturing_date, expiry_date, image_path, status)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?)
                """;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            int categoryId = getOrCreateCategory(con, product.getCategory());
            int supplierId = getOrCreateSupplier(con, product.getSupplierName());
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, product.getBarcode());
                ps.setString(2, product.getName());
                ps.setInt(3, categoryId);
                ps.setInt(4, supplierId);
                ps.setInt(5, product.getQuantity());
                ps.setInt(6, product.getLowStockLimit());
                ps.setBigDecimal(7, product.getPurchasePrice());
                ps.setBigDecimal(8, product.getSalePrice());
                ps.setDate(9, Date.valueOf(product.getManufacturingDate()));
                ps.setDate(10, Date.valueOf(product.getExpiryDate()));
                ps.setString(11, product.getImagePath());
                ps.setString(12, calculateStatus(product));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        insertInventoryLog(con, keys.getInt(1), "ADD", product.getQuantity(), "Initial stock added");
                    }
                }
            }
            con.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Unable to add product. Check if barcode is duplicate.", e);
        }
    }

    public void deleteProduct(int productId) {
        String sql = "UPDATE products SET is_deleted = 1 WHERE id = ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Unable to delete product", e);
        }
    }

    public void reduceStock(Connection con, int productId, int quantity, String invoiceNo) throws SQLException {
        String checkSql = "SELECT quantity FROM products WHERE id = ? AND is_deleted = 0 FOR UPDATE";
        try (PreparedStatement check = con.prepareStatement(checkSql)) {
            check.setInt(1, productId);
            try (ResultSet rs = check.executeQuery()) {
                if (!rs.next()) throw new SQLException("Product not found: " + productId);
                int available = rs.getInt(1);
                if (available < quantity) throw new SQLException("Insufficient stock. Available: " + available);
            }
        }

        String updateSql = "UPDATE products SET quantity = quantity - ? WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(updateSql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, productId);
            ps.executeUpdate();
        }
        insertInventoryLog(con, productId, "SALE", -quantity, "Sold through invoice " + invoiceNo);
    }

    public int countProducts() {
        return count("SELECT COUNT(*) FROM products WHERE is_deleted = 0");
    }

    public int countLowStock() {
        return count("SELECT COUNT(*) FROM products WHERE quantity <= low_stock_limit AND is_deleted = 0");
    }

    public int countExpiringSoon() {
        return count("SELECT COUNT(*) FROM products WHERE expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 7 DAY) AND is_deleted = 0");
    }

    public BigDecimal todayRevenue() {
        String sql = "SELECT COALESCE(SUM(net_total),0) FROM sales WHERE DATE(sale_date) = CURDATE()";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        } catch (SQLException e) {
            return BigDecimal.ZERO;
        }
    }


    public Map<String, Integer> stockByCategory() {
        String sql = """
                SELECT COALESCE(c.name, 'General') AS category_name, COALESCE(SUM(p.quantity),0) AS stock_count
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.id
                WHERE p.is_deleted = 0
                GROUP BY COALESCE(c.name, 'General')
                ORDER BY stock_count DESC
                """;
        Map<String, Integer> data = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) data.put(rs.getString("category_name"), rs.getInt("stock_count"));
        } catch (SQLException e) {
            data.put("No Data", 0);
        }
        return data;
    }

    public Map<String, Integer> expiryBuckets() {
        Map<String, Integer> data = new LinkedHashMap<>();
        data.put("Expired", count("SELECT COUNT(*) FROM products WHERE is_deleted = 0 AND expiry_date < CURDATE()"));
        data.put("0-7 Days", count("SELECT COUNT(*) FROM products WHERE is_deleted = 0 AND expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 7 DAY)"));
        data.put("8-15 Days", count("SELECT COUNT(*) FROM products WHERE is_deleted = 0 AND expiry_date BETWEEN DATE_ADD(CURDATE(), INTERVAL 8 DAY) AND DATE_ADD(CURDATE(), INTERVAL 15 DAY)"));
        data.put("16-30 Days", count("SELECT COUNT(*) FROM products WHERE is_deleted = 0 AND expiry_date BETWEEN DATE_ADD(CURDATE(), INTERVAL 16 DAY) AND DATE_ADD(CURDATE(), INTERVAL 30 DAY)"));
        data.put("30+ Days", count("SELECT COUNT(*) FROM products WHERE is_deleted = 0 AND expiry_date > DATE_ADD(CURDATE(), INTERVAL 30 DAY)"));
        return data;
    }

    public List<Product> lowStockProducts(int limit) {
        updateExpiryStatuses();
        String sql = """
                SELECT p.*, c.name AS category_name, s.name AS supplier_name
                FROM products p
                LEFT JOIN categories c ON p.category_id = c.id
                LEFT JOIN suppliers s ON p.supplier_id = s.id
                WHERE p.is_deleted = 0 AND p.quantity <= p.low_stock_limit
                ORDER BY p.quantity ASC
                LIMIT ?
                """;
        List<Product> products = new ArrayList<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) products.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to load low stock products", e);
        }
        return products;
    }

    private List<Product> queryByDays(String sql, int days) {
        List<Product> products = new ArrayList<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, days);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) products.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Product query failed", e);
        }
        return products;
    }

    private int count(String sql) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }

    private int getOrCreateCategory(Connection con, String name) throws SQLException {
        String safeName = (name == null || name.isBlank()) ? "General" : name.trim();
        return getOrCreate(con, "categories", safeName);
    }

    private int getOrCreateSupplier(Connection con, String name) throws SQLException {
        String safeName = (name == null || name.isBlank()) ? "Default Supplier" : name.trim();
        return getOrCreate(con, "suppliers", safeName);
    }

    private int getOrCreate(Connection con, String table, String name) throws SQLException {
        String selectSql = "SELECT id FROM " + table + " WHERE name = ?";
        try (PreparedStatement ps = con.prepareStatement(selectSql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String insertSql = "INSERT INTO " + table + "(name) VALUES(?)";
        try (PreparedStatement ps = con.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Could not create " + table + " record");
    }

    private void insertInventoryLog(Connection con, int productId, String type, int quantityChange, String note) throws SQLException {
        String sql = "INSERT INTO inventory_logs(product_id, user_id, change_type, quantity_change, note) VALUES(?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, AppSession.getCurrentUserId());
            ps.setString(3, type);
            ps.setInt(4, quantityChange);
            ps.setString(5, note);
            ps.executeUpdate();
        }
    }

    public void updateExpiryStatuses() {
        String sql = """
                UPDATE products
                SET status = CASE
                    WHEN expiry_date < CURDATE() THEN 'EXPIRED'
                    WHEN expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 7 DAY) THEN 'EXPIRING_SOON'
                    WHEN quantity <= low_stock_limit THEN 'LOW_STOCK'
                    ELSE 'ACTIVE'
                END
                WHERE is_deleted = 0
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    private String calculateStatus(Product product) {
        if (product.getExpiryDate().isBefore(LocalDate.now())) return "EXPIRED";
        if (!product.getExpiryDate().isAfter(LocalDate.now().plusDays(7))) return "EXPIRING_SOON";
        if (product.getQuantity() <= product.getLowStockLimit()) return "LOW_STOCK";
        return "ACTIVE";
    }

    private void validateProduct(Product product) {
        if (product.getBarcode() == null || product.getBarcode().isBlank()) throw new IllegalArgumentException("Barcode is required");
        if (product.getName() == null || product.getName().isBlank()) throw new IllegalArgumentException("Product name is required");
        if (product.getQuantity() < 0) throw new IllegalArgumentException("Quantity cannot be negative");
        if (product.getPurchasePrice() == null || product.getPurchasePrice().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Invalid purchase price");
        if (product.getSalePrice() == null || product.getSalePrice().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Invalid sale price");
        if (product.getManufacturingDate() == null) throw new IllegalArgumentException("Manufacturing date is required");
        if (product.getExpiryDate() == null) throw new IllegalArgumentException("Expiry date is required");
        if (product.getExpiryDate().isBefore(product.getManufacturingDate())) throw new IllegalArgumentException("Expiry date cannot be before manufacturing date");
    }

    private Product map(ResultSet rs) throws SQLException {
        Date mfg = rs.getDate("manufacturing_date");
        Date exp = rs.getDate("expiry_date");
        return new Product(
                rs.getInt("id"),
                rs.getString("barcode"),
                rs.getString("name"),
                rs.getString("category_name"),
                rs.getString("supplier_name"),
                rs.getInt("quantity"),
                rs.getInt("low_stock_limit"),
                rs.getBigDecimal("purchase_price"),
                rs.getBigDecimal("sale_price"),
                mfg == null ? null : mfg.toLocalDate(),
                exp == null ? null : exp.toLocalDate(),
                rs.getString("image_path"),
                rs.getString("status")
        );
    }
}
