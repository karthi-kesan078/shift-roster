package com.example.roster.model;

import java.util.List;

public class NMonthGeneratedResponse {

    private boolean success;
    private String message;
    private List<GeneratedNMonthData> generatedMonths;

    // ===== CONSTRUCTORS =====
    public NMonthGeneratedResponse() {
    }

    public NMonthGeneratedResponse(boolean success, String message, List<GeneratedNMonthData> generatedMonths) {
        this.success = success;
        this.message = message;
        this.generatedMonths = generatedMonths;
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

    public List<GeneratedNMonthData> getGeneratedMonths() {
        return generatedMonths;
    }

    public void setGeneratedMonths(List<GeneratedNMonthData> generatedMonths) {
        this.generatedMonths = generatedMonths;
    }
}

