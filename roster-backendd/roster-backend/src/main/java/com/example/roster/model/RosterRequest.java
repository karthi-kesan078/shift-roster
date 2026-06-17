package com.example.roster.model;

public class RosterRequest {

    private int month;
    private int year;
    private int shiftMode;
    private boolean staticAllocation = false;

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

    public boolean isStaticAllocation() {
        return staticAllocation;
    }

    public void setStaticAllocation(boolean staticAllocation) {
        this.staticAllocation = staticAllocation;
    }
}
