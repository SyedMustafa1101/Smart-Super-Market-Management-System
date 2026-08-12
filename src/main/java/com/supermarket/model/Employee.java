package com.supermarket.model;

import java.time.LocalDate;

public class Employee {
    private int id;
    private int userId;
    private String employeeCode;
    private String fullName;
    private String cnic;
    private String phone;
    private String email;
    private String address;
    private String gender;
    private LocalDate dateOfBirth;
    private LocalDate joiningDate;
    private String jobRole;
    private String shiftTiming;
    private String username;
    private boolean active;

    public Employee(int id, int userId, String employeeCode, String fullName, String cnic, String phone, String email,
                    String address, String gender, LocalDate dateOfBirth, LocalDate joiningDate, String jobRole,
                    String shiftTiming, String username, boolean active) {
        this.id = id; this.userId = userId; this.employeeCode = employeeCode; this.fullName = fullName; this.cnic = cnic;
        this.phone = phone; this.email = email; this.address = address; this.gender = gender; this.dateOfBirth = dateOfBirth;
        this.joiningDate = joiningDate; this.jobRole = jobRole; this.shiftTiming = shiftTiming; this.username = username; this.active = active;
    }

    public int getId() { return id; }
    public int getUserId() { return userId; }
    public String getEmployeeCode() { return employeeCode; }
    public String getFullName() { return fullName; }
    public String getCnic() { return cnic; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getGender() { return gender; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public String getJobRole() { return jobRole; }
    public String getShiftTiming() { return shiftTiming; }
    public String getUsername() { return username; }
    public boolean isActive() { return active; }
    public String getActiveText() { return active ? "Active" : "Inactive"; }
}
