package com.example.roster.model;

public class NMonthRosterRequest {

    private int startMonth;
    private int startYear;
    private int numberOfMonths;
    private int shiftMode;
    private String saturdayTeam;
    private String sundayTeam;
    private String pagerManager1;
    private String pagerManager2;
    private String pagerManager3;
    private boolean staticAllocation = false;

    // ===== GETTERS & SETTERS =====

    public int getStartMonth() {
        return startMonth;
    }

    public void setStartMonth(int startMonth) {
        this.startMonth = startMonth;
    }

    public int getStartYear() {
        return startYear;
    }

    public void setStartYear(int startYear) {
        this.startYear = startYear;
    }

    public int getNumberOfMonths() {
        return numberOfMonths;
    }

    public void setNumberOfMonths(int numberOfMonths) {
        this.numberOfMonths = numberOfMonths;
    }

    public int getShiftMode() {
        return shiftMode;
    }

    public void setShiftMode(int shiftMode) {
        this.shiftMode = shiftMode;
    }

    public String getSaturdayTeam() {
        return saturdayTeam;
    }

    public void setSaturdayTeam(String saturdayTeam) {
        this.saturdayTeam = saturdayTeam;
    }

    public String getSundayTeam() {
        return sundayTeam;
    }

    public void setSundayTeam(String sundayTeam) {
        this.sundayTeam = sundayTeam;
    }

    public String getPagerManager1() {
        return pagerManager1;
    }

    public void setPagerManager1(String pagerManager1) {
        this.pagerManager1 = pagerManager1;
    }

    public String getPagerManager2() {
        return pagerManager2;
    }

    public void setPagerManager2(String pagerManager2) {
        this.pagerManager2 = pagerManager2;
    }

    public String getPagerManager3() {
        return pagerManager3;
    }

    public void setPagerManager3(String pagerManager3) {
        this.pagerManager3 = pagerManager3;
    }

    public boolean isStaticAllocation() {
        return staticAllocation;
    }

    public void setStaticAllocation(boolean staticAllocation) {
        this.staticAllocation = staticAllocation;
    }
}

