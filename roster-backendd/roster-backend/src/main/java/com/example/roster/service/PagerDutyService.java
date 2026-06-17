package com.example.roster.service;

import com.example.roster.model.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PagerDutyService {

    public List<Map<String, Object>> generatePagerDuty(
        List<DayRoster> roster,
        Map<String, List<String>> managerMap) {

        List<Map<String, Object>> result = new ArrayList<>();
        Random random = new Random();
        Map<Integer, Map<String, Integer>> weeklyPrimaryCount = new HashMap<>();
        Map<Integer, Map<String, Integer>> weeklySecondaryCount = new HashMap<>();

        for (DayRoster day : roster) {

            int weekNumber = ((day.getDate() - 1) / 7) + 1;

            weeklyPrimaryCount.putIfAbsent(weekNumber, new HashMap<>());
            weeklySecondaryCount.putIfAbsent(weekNumber, new HashMap<>());

            Map<String, Object> dayMap = new LinkedHashMap<>();
            dayMap.put("date", day.getDate());
            dayMap.put("day", day.getDay());

            boolean isWeekend =
                day.getDay().equalsIgnoreCase("SATURDAY") ||
                    day.getDay().equalsIgnoreCase("SUNDAY");

            List<String> slots = isWeekend
                ? List.of("6-2", "2-10", "10-6")
                : List.of("6-2", "2-6", "6-10", "10-6");

            Set<String> usedToday = new HashSet<>();
            Map<String, Map<String, Object>> slotData = new LinkedHashMap<>();

            for (String slot : slots) {

                List<String> candidates = new ArrayList<>();

                for (Shift shift : day.getShifts()) {
                    for (Employee e : shift.getAssigned()) {

                        if (e.getName().contains("OFF")) continue;

                        // ===== TIME MATCHING =====
                        if (isEligible(shift.getName(), slot)) {

                            String name = e.getName();

                            // avoid duplicate in same day except night
                            if (!slot.equals("10-6") && usedToday.contains(name)) continue;

                            candidates.add(name);
                        }
                    }
                }

                // fallback safety
                if (candidates.isEmpty()) {
                    for (Shift shift : day.getShifts()) {
                        for (Employee e : shift.getAssigned()) {
                            if (!e.getName().contains("OFF")) {
                                candidates.add(e.getName());
                            }
                        }
                    }
                }

                Collections.shuffle(candidates);

                List<String> selected = new ArrayList<>();

                Map<String, Integer> primaryMap =
                    weeklyPrimaryCount.get(weekNumber);

                Map<String, Integer> secondaryMap =
                    weeklySecondaryCount.get(weekNumber);

// ===== PRIMARY SELECTION =====
                String primaryEmp = null;

                for (String emp : candidates) {

                    int count = primaryMap.getOrDefault(emp, 0);

                    if (count == 0) {
                        primaryEmp = emp;
                        break;
                    }
                }

// fallback random
                if (primaryEmp == null && !candidates.isEmpty()) {
                    primaryEmp = candidates.get(0);
                }

                if (primaryEmp != null) {

                    selected.add(primaryEmp);

                    primaryMap.put(
                        primaryEmp,
                        primaryMap.getOrDefault(primaryEmp, 0) + 1
                    );

                    if (!slot.equals("10-6")) {
                        usedToday.add(primaryEmp);
                    }
                }

// ===== SECONDARY SELECTION =====
                String secondaryEmp = null;

                for (String emp : candidates) {

                    if (emp.equals(primaryEmp)) continue;

                    int count = secondaryMap.getOrDefault(emp, 0);

                    if (count == 0) {
                        secondaryEmp = emp;
                        break;
                    }
                }

// fallback random
                if (secondaryEmp == null) {

                    for (String emp : candidates) {

                        if (!emp.equals(primaryEmp)) {
                            secondaryEmp = emp;
                            break;
                        }
                    }
                }

                if (secondaryEmp != null) {

                    selected.add(secondaryEmp);

                    secondaryMap.put(
                        secondaryEmp,
                        secondaryMap.getOrDefault(secondaryEmp, 0) + 1
                    );

                    if (!slot.equals("10-6")) {
                        usedToday.add(secondaryEmp);
                    }
                }

                // managers
                List<String> managers = managerMap.getOrDefault(slot, List.of("", "", "", ""));

                Map<String, Object> slotMap = new LinkedHashMap<>();
                slotMap.put("employees", selected);
                slotMap.put("managers", managers);

                slotData.put(slot, slotMap);
            }

            dayMap.put("slots", slotData);
            result.add(dayMap);
        }

        return result;
    }

    // ===== TIME MATCH LOGIC =====
    private boolean isEligible(String shiftName, String slot) {

        // Extract shift times
        String[] parts = shiftName.split("-");
        if (parts.length != 2) return false;

        int shiftStart = parseTime(parts[0]);
        int shiftEnd = parseTime(parts[1]);

        // Handle overnight shift
        if (shiftEnd < shiftStart) {
            shiftEnd += 24;
        }

        // Slot times
        int slotStart = 0, slotEnd = 0;

        switch (slot) {
            case "6-2":
                slotStart = 6; slotEnd = 14;
                break;
            case "2-6":
                slotStart = 14; slotEnd = 18;
                break;
            case "6-10":
                slotStart = 18; slotEnd = 22;
                break;
            case "10-6":
                slotStart = 22; slotEnd = 30; // overnight
                break;
            case "2-10":
                slotStart = 14; slotEnd = 22;
                break;
        }

        // Adjust shift for overnight comparison
        if (shiftStart > shiftEnd) {
            shiftEnd += 24;
        }


        return shiftStart <= slotStart && shiftEnd >= slotEnd;
    }
    private int parseTime(String time) {
        time = time.toLowerCase().replace(" ", "");

        int hour = Integer.parseInt(time.replaceAll("[^0-9]", ""));

        if (time.contains("pm") && hour != 12) hour += 12;
        if (time.contains("am") && hour == 12) hour = 0;

        return hour;
    }
}
