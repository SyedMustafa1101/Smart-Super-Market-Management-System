package com.supermarket.dao;

import com.supermarket.model.User;
import com.supermarket.util.DBConnection;
import com.supermarket.util.PasswordUtil;

import java.sql.*;

public class UserDAO {
    public User login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Username and password are required");
        }
        String sql = """
                SELECT u.id, u.full_name, u.username, u.password_hash, u.is_active, r.name AS role_name
                FROM users u
                JOIN roles r ON u.role_id = r.id
                WHERE u.username = ?
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Invalid username or password");
                if (!rs.getBoolean("is_active")) throw new IllegalArgumentException("This account is inactive");
                if (!PasswordUtil.matches(password, rs.getString("password_hash"))) {
                    throw new IllegalArgumentException("Invalid username or password");
                }
                return map(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Login failed: " + e.getMessage(), e);
        }
    }

    public int createUser(Connection con, String fullName, String username, String password, String roleName) throws SQLException {
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Full name is required");
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Username is required");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters");
        int roleId = getRoleId(con, roleName);
        String sql = "INSERT INTO users(full_name, username, password_hash, role_id, is_active) VALUES(?,?,?,?,1)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, username.trim());
            ps.setString(3, PasswordUtil.hash(password));
            ps.setInt(4, roleId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("User id was not generated");
    }

    private int getRoleId(Connection con, String roleName) throws SQLException {
        String safeRole = (roleName == null || roleName.isBlank()) ? "CASHIER" : roleName.trim().toUpperCase();
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM roles WHERE name = ?")) {
            ps.setString(1, safeRole);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO roles(name) VALUES(?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, safeRole);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Could not create role");
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("full_name"), rs.getString("username"), rs.getString("role_name"), rs.getBoolean("is_active"));
    }
}
