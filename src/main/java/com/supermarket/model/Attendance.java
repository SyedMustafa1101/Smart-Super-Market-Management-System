package com.supermarket.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Attendance {
    private int id;
    private String employeeCode;
    private String employeeName;
    private LocalDate date;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private String status;

    public Attendance(int id, String employeeCode, String employeeName, LocalDate date, LocalTime checkInTime, LocalTime checkOutTime, String status) {
        this.id = id; this.employeeCode = employeeCode; this.employeeName = employeeName; this.date = date;
        this.checkInTime = checkInTime; this.checkOutTime = checkOutTime; this.status = status;
    }

    public int getId() { return id; }
    public String getEmployeeCode() { return employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public LocalDate getDate() { return date; }
    public LocalTime getCheckInTime() { return checkInTime; }
    public LocalTime getCheckOutTime() { return checkOutTime; }
    public String getStatus() { return status; }
}
