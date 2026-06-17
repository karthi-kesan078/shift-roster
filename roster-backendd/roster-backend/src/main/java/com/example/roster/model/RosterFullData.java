package com.example.roster.model;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;


@JsonIgnoreProperties(ignoreUnknown = true)
public class RosterFullData {

    private List<DayRoster> roster;

    private Map<String, Object> weekendOnCall;

    private List<Map<String, Object>> pagerDuty;

    private List<Map<String, Object>> publicHolidays;

    private Map<String, Object> notes;

    // ===== GETTERS =====

    public List<DayRoster> getRoster() {
        return roster;
    }

    public Map<String, Object> getWeekendOnCall() {
        return weekendOnCall;
    }

    public List<Map<String, Object>> getPagerDuty() {
        return pagerDuty;
    }

    public List<Map<String, Object>> getPublicHolidays() {
        return publicHolidays;
    }

    public Map<String, Object> getNotes() {
        return notes;
    }

    // ===== SETTERS =====

    public void setRoster(List<DayRoster> roster) {
        this.roster = roster;
    }

    public void setWeekendOnCall(
        Map<String, Object> weekendOnCall
    ) {
        this.weekendOnCall = weekendOnCall;
    }

    public void setPagerDuty(
        List<Map<String, Object>> pagerDuty
    ) {
        this.pagerDuty = pagerDuty;
    }

    public void setPublicHolidays(
        List<Map<String, Object>> publicHolidays
    ) {
        this.publicHolidays = publicHolidays;
    }

    public void setNotes(Map<String, Object> notes) {
        this.notes = notes;
    }
}
