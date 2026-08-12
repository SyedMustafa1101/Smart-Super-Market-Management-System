package com.supermarket.dao;

import com.supermarket.model.Attendance;
import com.supermarket.model.Employee;
import com.supermarket.model.EmployeePerformance;
import com.supermarket.util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {
    private final UserDAO userDAO = new UserDAO();

    public void addEmployee(String employeeCode, String fullName, String cnic, String phone, String email, String address,
                            String gender, LocalDate dob, LocalDate joiningDate, String jobRole, String shiftTiming,
                            String username, String password) {
        validate(employeeCode, fullName, username, password, jobRole);
        String sql = """
                INSERT INTO employees(user_id, employee_code, full_name, cnic, phone, email, address, gender,
                date_of_birth, joining_date, job_role, shift_timing, is_active)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?,1)
                """;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            int userId = userDAO.createUser(con, fullName, username, password, jobRole);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setString(2, employeeCode.trim());
                ps.setString(3, fullName.trim());
                ps.setString(4, safe(cnic));
                ps.setString(5, safe(phone));
                ps.setString(6, safe(email));
                ps.setString(7, safe(address));
                ps.setString(8, safe(gender));
                ps.setDate(9, dob == null ? null : Date.valueOf(dob));
                ps.setDate(10, joiningDate == null ? Date.valueOf(LocalDate.now()) : Date.valueOf(joiningDate));
                ps.setString(11, jobRole.trim().toUpperCase());
                ps.setString(12, safe(shiftTiming));
                ps.executeUpdate();
            }
            con.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Unable to add employee. Check duplicate Employee ID, CNIC, email or username.", e);
        }
    }

    public List<Employee> findAllEmployees() {
        String sql = """
                SELECT e.*, u.username
                FROM employees e
                JOIN users u ON e.user_id = u.id
                ORDER BY e.id DESC
                """;
        List<Employee> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapEmployee(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Unable to load employees", e);
        }
        return list;
    }

    public void markAttendance(int employeeId, LocalDate date, LocalTime checkIn, LocalTime checkOut, String status) {
        if (employeeId <= 0) throw new IllegalArgumentException("Please select an employee");
        if (date == null) date = LocalDate.now();
        if (status == null || status.isBlank()) status = "PRESENT";
        String sql = """
                INSERT INTO employee_attendance(employee_id, attendance_date, check_in_time, check_out_time, status)
                VALUES(?,?,?,?,?)
                ON DUPLICATE KEY UPDATE check_in_time=VALUES(check_in_time), check_out_time=VALUES(check_out_time), status=VALUES(status)
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, checkIn == null ? null : Time.valueOf(checkIn));
            ps.setTime(4, checkOut == null ? null : Time.valueOf(checkOut));
            ps.setString(5, status.trim().toUpperCase());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Unable to mark attendance", e);
        }
    }

    public List<Attendance> attendanceReport() {
        String sql = """
                SELECT a.id, e.employee_code, e.full_name, a.attendance_date, a.check_in_time, a.check_out_time, a.status
                FROM employee_attendance a
                JOIN employees e ON a.employee_id = e.id
                ORDER BY a.attendance_date DESC, e.full_name
                LIMIT 150
                """;
        List<Attendance> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date d = rs.getDate("attendance_date"); Time in = rs.getTime("check_in_time"); Time out = rs.getTime("check_out_time");
                list.add(new Attendance(rs.getInt("id"), rs.getString("employee_code"), rs.getString("full_name"),
                        d == null ? null : d.toLocalDate(), in == null ? null : in.toLocalTime(), out == null ? null : out.toLocalTime(), rs.getString("status")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to load attendance report", e);
        }
        return list;
    }

    public List<EmployeePerformance> performanceReport() {
        List<EmployeePerformance> list = new ArrayList<>();
        String sql = """
                SELECT e.employee_code, e.full_name, e.job_role, e.user_id,
                    COALESCE((SELECT COUNT(*) FROM sales s WHERE s.user_id = e.user_id),0) AS bills,
                    COALESCE((SELECT SUM(s.net_total) FROM sales s WHERE s.user_id = e.user_id),0) AS sales_total,
                    COALESCE((SELECT COUNT(*) FROM inventory_logs l WHERE l.user_id = e.user_id AND l.change_type='ADD'),0) AS products_added,
                    COALESCE((SELECT COUNT(*) FROM inventory_logs l WHERE l.user_id = e.user_id AND l.change_type='EDIT'),0) AS products_updated,
                    COALESCE((SELECT COUNT(*) FROM inventory_logs l WHERE l.user_id = e.user_id AND l.change_type IN ('EDIT','ADJUSTMENT')),0) AS low_stock_actions,
                    COALESCE((SELECT COUNT(*) FROM employee_attendance a WHERE a.employee_id = e.id),0) AS total_att,
                    COALESCE((SELECT COUNT(*) FROM employee_attendance a WHERE a.employee_id = e.id AND a.status='PRESENT'),0) AS present_att
                FROM employees e
                ORDER BY e.full_name
                """;
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int totalAtt = rs.getInt("total_att");
                int presentAtt = rs.getInt("present_att");
                double percentage = totalAtt == 0 ? 0 : (presentAtt * 100.0 / totalAtt);
                list.add(new EmployeePerformance(rs.getString("employee_code"), rs.getString("full_name"), rs.getString("job_role"),
                        rs.getInt("bills"), rs.getBigDecimal("sales_total"), percentage, rs.getInt("products_added"),
                        rs.getInt("products_updated"), rs.getInt("low_stock_actions")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Unable to load performance report", e);
        }
        return list;
    }

    private void validate(String employeeCode, String fullName, String username, String password, String jobRole) {
        if (employeeCode == null || employeeCode.isBlank()) throw new IllegalArgumentException("Employee ID is required");
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Full name is required");
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Username is required");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters");
        if (jobRole == null || jobRole.isBlank()) throw new IllegalArgumentException("Job role is required");
    }

    private String safe(String value) { return value == null ? "" : value.trim(); }

    private Employee mapEmployee(ResultSet rs) throws SQLException {
        Date dob = rs.getDate("date_of_birth"); Date join = rs.getDate("joining_date");
        return new Employee(rs.getInt("id"), rs.getInt("user_id"), rs.getString("employee_code"), rs.getString("full_name"),
                rs.getString("cnic"), rs.getString("phone"), rs.getString("email"), rs.getString("address"), rs.getString("gender"),
                dob == null ? null : dob.toLocalDate(), join == null ? null : join.toLocalDate(), rs.getString("job_role"),
                rs.getString("shift_timing"), rs.getString("username"), rs.getBoolean("is_active"));
    }
}
