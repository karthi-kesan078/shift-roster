package com.example.roster.controller;

import com.example.roster.model.DayRoster;
import com.example.roster.model.OnCallRequest;
import com.example.roster.model.RosterRequest;
import com.example.roster.service.PagerDutyService;
import com.example.roster.service.PublicHolidayService;
import com.example.roster.service.RosterService;
import com.example.roster.service.WeekendonCallService;
import com.example.roster.storage.RosterStorage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/roster")
@CrossOrigin(origins = "*")
public class RosterController {

    private final RosterService rosterService;

    private final WeekendonCallService weekendOnCallService;

    @Autowired
    public RosterController(RosterService rosterService,
        WeekendonCallService weekendOnCallService) {
        this.rosterService = rosterService;
        this.weekendOnCallService = weekendOnCallService;
    }

    // ===== GENERATE ROSTER =====
    @PostMapping("/generate")
    public List<DayRoster> generateRoster(@RequestBody RosterRequest request) {

        List<DayRoster> roster = rosterService.generateRoster(
            request.getMonth(),
            request.getYear(),
            request.getShiftMode(),
            request.isStaticAllocation()
        );

        RosterStorage.setRoster(roster);

        return roster;
    }

    // ===== GENERATE WEEKEND ON-CALL =====
    @PostMapping("/generate-oncall")
    public Map<String, Object> generateOnCall(@RequestBody OnCallRequest request) {

        List<DayRoster> roster = RosterStorage.getRoster();

        if (roster == null) {
            throw new RuntimeException("Generate roster first!");
        }

        return weekendOnCallService.generateOnCall(
            roster,
            request.getSaturdayTeam(),
            request.getSundayTeam()
        );
    }

    @Autowired
    private PagerDutyService pagerDutyService;

    @PostMapping("/generate-pager-duty")
    public List<Map<String, Object>> generatePagerDuty(
        @RequestBody Map<String, Object> request) {

        List<DayRoster> roster = RosterStorage.getRoster();

        if (roster == null) {
            throw new RuntimeException("Generate roster first!");
        }

        Map<String, List<String>> managerMap =
            (Map<String, List<String>>) request.get("managers");

        return pagerDutyService.generatePagerDuty(roster, managerMap);
    }

    @Autowired
    private PublicHolidayService publicHolidayService;

    @PostMapping("/generate-holiday")
    public Map<String, Object> generateHoliday(@RequestBody Map<String, Integer> request) {

        List<DayRoster> roster = RosterStorage.getRoster();

        if (roster == null) {
            throw new RuntimeException("Generate roster first!");
        }

        int date = request.get("date");

        return publicHolidayService.generateHoliday(roster, date);
    }

    // ===== FIX 1: UPDATE CURRENT ROSTER WITH MANUAL EDITS =====
    @PutMapping("/update-current-roster")
    public Map<String, Object> updateCurrentRoster(@RequestBody List<DayRoster> editedRoster) {

        Map<String, Object> response = new LinkedHashMap<>();

        if (editedRoster == null || editedRoster.isEmpty()) {
            response.put("success", false);
            response.put("message", "Roster cannot be empty");
            return response;
        }

        // Update in-memory storage with manually edited roster
        RosterStorage.setRoster(editedRoster);

        response.put("success", true);
        response.put("message", "Roster updated successfully with " + editedRoster.size() + " days");
        response.put("totalDays", editedRoster.size());

        System.out.println("✅ Roster updated from frontend manual edits");

        return response;
    }

}
