package com.example.roster.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GeneratedNMonthData {

    private Integer month;           // Required: 1-12
    private Integer year;            // Required: 2020-2099
    private Integer shiftMode;       // Required: 3-5
    private List<DayRoster> roster;  // Required: at least 1 day
    private Map<String, Object> weekendOnCall;        // Required
    private List<Map<String, Object>> pagerDuty;      // Required: at least 1 entry
    private List<Map<String, Object>> publicHolidays; // Optional: can be empty

    // ===== CONSTRUCTORS =====
    public GeneratedNMonthData() {
    }

    public GeneratedNMonthData(
            Integer month,
            Integer year,
            Integer shiftMode,
            List<DayRoster> roster,
            Map<String, Object> weekendOnCall,
            List<Map<String, Object>> pagerDuty,
            List<Map<String, Object>> publicHolidays
    ) {
        this.month = month;
        this.year = year;
        this.shiftMode = shiftMode;
        this.roster = roster;
        this.weekendOnCall = weekendOnCall;
        this.pagerDuty = pagerDuty;
        this.publicHolidays = publicHolidays;
    }

    // ===== GETTERS & SETTERS =====
    public Integer getMonth() {
        return month;
    }

    public void setMonth(Integer month) {
        this.month = month;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public Integer getShiftMode() {
        return shiftMode;
    }

    public void setShiftMode(Integer shiftMode) {
        this.shiftMode = shiftMode;
    }

    public List<DayRoster> getRoster() {
        return roster;
    }

    public void setRoster(List<DayRoster> roster) {
        this.roster = roster;
    }

    public Map<String, Object> getWeekendOnCall() {
        return weekendOnCall;
    }

    public void setWeekendOnCall(Map<String, Object> weekendOnCall) {
        this.weekendOnCall = weekendOnCall;
    }

    public List<Map<String, Object>> getPagerDuty() {
        return pagerDuty;
    }

    public void setPagerDuty(List<Map<String, Object>> pagerDuty) {
        this.pagerDuty = pagerDuty;
    }

    public List<Map<String, Object>> getPublicHolidays() {
        return publicHolidays;
    }

    public void setPublicHolidays(List<Map<String, Object>> publicHolidays) {
        this.publicHolidays = publicHolidays;
    }
}

