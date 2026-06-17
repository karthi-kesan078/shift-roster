package com.example.roster.model;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DayRoster {

    private String day;
    private int date;
    private List<Shift> shifts;

    public DayRoster() {
    }

    public DayRoster(String day,int date, List<Shift> shifts) {
        this.day = day;
        this.date=date;
        this.shifts = shifts;

    }

    public String getDay() {
        return day;
    }
public int getDate(){
        return date;
}
    public void setDay(String day){
        this.day=day;
    }

    public void setDate(int date){
        this.date=date;
    }

    public void setShifts(List<Shift> shifts) {
        this.shifts = shifts;
    }

    public List<Shift> getShifts() {
        return shifts;
    }
}
