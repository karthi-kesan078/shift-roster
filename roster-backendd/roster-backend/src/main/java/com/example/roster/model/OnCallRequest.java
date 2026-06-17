package com.example.roster.model;

public class OnCallRequest {

    private String saturdayTeam;
    private String sundayTeam;

    // ===== GETTER =====
    public  String getSaturdayTeam() {
        return saturdayTeam;
    }

    public  String getSundayTeam() {
        return sundayTeam;
    }

    // ===== SETTER =====
    public void setSaturdayTeam(String saturdayTeam) {
        this.saturdayTeam = saturdayTeam;
    }

    public void setSundayTeam(String sundayTeam) {
        this.sundayTeam = sundayTeam;
    }
}
