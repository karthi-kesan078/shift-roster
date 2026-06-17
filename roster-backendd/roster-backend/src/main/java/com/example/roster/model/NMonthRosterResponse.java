package com.example.roster.model;

import java.util.List;
import java.util.Map;

public class NMonthRosterResponse {

    private boolean success;
    private String message;
    private List<Long> savedRosterIds;
    private int monthsGenerated;

    // ===== CONSTRUCTORS =====

    public NMonthRosterResponse() {
    }

    public NMonthRosterResponse(boolean success, String message, List<Long> savedRosterIds, int monthsGenerated) {
        this.success = success;
        this.message = message;
        this.savedRosterIds = savedRosterIds;
        this.monthsGenerated = monthsGenerated;
    }

    // ===== GETTERS & SETTERS =====

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<Long> getSavedRosterIds() {
        return savedRosterIds;
    }

    public void setSavedRosterIds(List<Long> savedRosterIds) {
        this.savedRosterIds = savedRosterIds;
    }

    public int getMonthsGenerated() {
        return monthsGenerated;
    }

    public void setMonthsGenerated(int monthsGenerated) {
        this.monthsGenerated = monthsGenerated;
    }
}

