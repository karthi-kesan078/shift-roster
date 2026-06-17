package com.example.roster.service;

import com.example.roster.model.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class WeekendonCallService {

    public Map<String, Object> generateOnCall(
        List<DayRoster> roster,
        String saturdayTeam,
        String sundayTeam) {

        Map<String, Object> result = new LinkedHashMap<>();

        List<Integer> weekendDates = new ArrayList<>();
        List<String> saturdayEmployees = new ArrayList<>();
        List<String> sundayEmployees = new ArrayList<>();

        // ========== STEP 1: Extract all Saturday and Sunday dates ==========
        List<Integer> saturdayDates = new ArrayList<>();
        List<Integer> sundayDates = new ArrayList<>();

        for (DayRoster day : roster) {
            if (day.getDay().equalsIgnoreCase("SATURDAY")) {
                saturdayDates.add(day.getDate());
            } else if (day.getDay().equalsIgnoreCase("SUNDAY")) {
                sundayDates.add(day.getDate());
            }
        }

        // ========== STEP 2: Create weekend pairs (Saturday, Sunday) ==========
        Collections.sort(saturdayDates);
        Collections.sort(sundayDates);

        Set<Integer> sundayLookup = new HashSet<>(sundayDates);
        Set<Integer> usedSundays = new HashSet<>();
        List<int[]> weekendPairs = new ArrayList<>();

        // Pair each Saturday with next-day Sunday
        for (Integer satDate : saturdayDates) {
            Integer matchedSunday = null;
            int expectedSunday = satDate + 1;

            if (sundayLookup.contains(expectedSunday) &&
                !usedSundays.contains(expectedSunday)) {
                matchedSunday = expectedSunday;
            } else {
                // Find next available Sunday
                for (Integer sunDate : sundayDates) {
                    if (sunDate > satDate && !usedSundays.contains(sunDate)) {
                        matchedSunday = sunDate;
                        break;
                    }
                }
            }

            if (matchedSunday == null) {
                matchedSunday = satDate + 1;
            }

            usedSundays.add(matchedSunday);
            weekendPairs.add(new int[] { satDate, matchedSunday });
        }

        // Handle boundary Sundays without matching Saturday
        for (Integer sunDate : sundayDates) {
            if (!usedSundays.contains(sunDate)) {
                weekendPairs.add(new int[] { sunDate - 1, sunDate });
            }
        }

        // Sort pairs by date
        weekendPairs.sort(
            Comparator.comparingInt((int[] pair) -> pair[0])
                .thenComparingInt(pair -> pair[1])
        );

        // ========== STEP 3: Build eligible employee pools ==========
        // Collect all OFF employees for saturdayTeam across ALL Saturdays
        LinkedHashSet<String> saturdayTeamPool = new LinkedHashSet<>();
        for (int[] pair : weekendPairs) {
            int satDate = pair[0];
            for (DayRoster day : roster) {
                if (day.getDate() == satDate && day.getDay().equalsIgnoreCase("SATURDAY")) {
                    for (Shift shift : day.getShifts()) {
                        for (Employee e : shift.getAssigned()) {
                            if (e.getPrimaryRole().equalsIgnoreCase(saturdayTeam)
                                && e.getName().contains("OFF")) {
                                String empName = e.getName().replace(" (OFF)", "");
                                saturdayTeamPool.add(empName);
                            }
                        }
                    }
                }
            }
        }

        // Collect all OFF employees for sundayTeam across ALL Sundays
        LinkedHashSet<String> sundayTeamPool = new LinkedHashSet<>();
        for (int[] pair : weekendPairs) {
            int sunDate = pair[1];
            for (DayRoster day : roster) {
                if (day.getDate() == sunDate && day.getDay().equalsIgnoreCase("SUNDAY")) {
                    for (Shift shift : day.getShifts()) {
                        for (Employee e : shift.getAssigned()) {
                            if (e.getPrimaryRole().equalsIgnoreCase(sundayTeam)
                                && e.getName().contains("OFF")) {
                                String empName = e.getName().replace(" (OFF)", "");
                                sundayTeamPool.add(empName);
                            }
                        }
                    }
                }
            }
        }

        // Convert to lists for rotation
        List<String> saturdayRotationList = new ArrayList<>(saturdayTeamPool);
        List<String> sundayRotationList = new ArrayList<>(sundayTeamPool);

        // ========== STEP 4: Round-robin allocation ==========
        int saturdayIndex = 0;
        int sundayIndex = 0;

        for (int[] pair : weekendPairs) {
            int satDate = pair[0];
            int sunDate = pair[1];

            weekendDates.add(satDate);
            weekendDates.add(sunDate);

            // Rotate through Saturday team pool
            if (saturdayRotationList.isEmpty()) {
                saturdayEmployees.add("No Employee");
            } else {
                String satSelected = saturdayRotationList.get(saturdayIndex % saturdayRotationList.size());
                saturdayEmployees.add(satSelected);
                saturdayIndex++;
            }

            // Rotate through Sunday team pool
            if (sundayRotationList.isEmpty()) {
                sundayEmployees.add("No Employee");
            } else {
                String sunSelected;

                // If same team, offset by 1 to avoid duplicate on same weekend
                if (saturdayTeam.equalsIgnoreCase(sundayTeam)) {
                    sunSelected = sundayRotationList.get((saturdayIndex) % sundayRotationList.size());
                } else {
                    sunSelected = sundayRotationList.get(sundayIndex % sundayRotationList.size());
                    sundayIndex++;
                }

                sundayEmployees.add(sunSelected);
            }
        }


        result.put("dates", weekendDates);
        result.put("saturdayTeam", saturdayTeam);
        result.put("sundayTeam", sundayTeam);
        result.put("saturdayEmployees", saturdayEmployees);
        result.put("sundayEmployees", sundayEmployees);

        return result;
    }
}
