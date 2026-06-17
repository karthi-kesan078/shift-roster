package com.example.roster.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "roster_history")
public class RosterHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int month;

    private int year;

    private int shiftMode;

    private String createdBy;

    //  FULL SYSTEM JSON (everything stored here)
    @Column(columnDefinition = "TEXT")
    private String fullDataJson;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // ================= GETTERS & SETTERS =================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getShiftMode() {
        return shiftMode;
    }

    public void setShiftMode(int shiftMode) {
        this.shiftMode = shiftMode;
    }

    public String getFullDataJson() {
        return fullDataJson;
    }

    public void setFullDataJson(String fullDataJson) {
        this.fullDataJson = fullDataJson;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

}
