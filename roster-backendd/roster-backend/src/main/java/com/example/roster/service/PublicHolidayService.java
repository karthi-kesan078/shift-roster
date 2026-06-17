package com.example.roster.service;

import com.example.roster.model.*;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

@Service
public class PublicHolidayService {

    public Map<String, Object> generateHoliday(
        List<DayRoster> roster,
        int date) {

        Map<String, Object> result = new LinkedHashMap<>();

        DayRoster targetDay = roster.stream()
            .filter(d -> d.getDate() == date)
            .findFirst()
            .orElse(null);

        if (targetDay == null) {
            result.put("error", "Date not found");
            return result;
        }

        Random random = new Random();

        List<String> infra = new ArrayList<>();
        List<String> db = new ArrayList<>();
        List<String> app = new ArrayList<>();

        // Collect employees
        for (Shift shift : targetDay.getShifts()) {
            for (Employee e : shift.getAssigned()) {

                if (e.getName().contains("OFF")) continue;

                if (e.getPrimaryRole().equalsIgnoreCase("INFRA")) {
                    infra.add(e.getName());
                } else if (e.getPrimaryRole().equalsIgnoreCase("DB")) {
                    db.add(e.getName());
                } else {
                    app.add(e.getName());
                }
            }
        }

        String infraEmp = infra.isEmpty() ? "-" : infra.get(random.nextInt(infra.size()));
        String dbEmp = db.isEmpty() ? "-" : db.get(random.nextInt(db.size()));

        // Timing based selection
        Map<String, String> appSelection = new LinkedHashMap<>();

        appSelection.put("6AM-3PM", pickByShift(targetDay, "6", app));
        appSelection.put("2PM-11PM", pickByShift(targetDay, "2", app));
        appSelection.put("10PM-7AM", pickByShift(targetDay, "10", app));

        result.put("date", date);
        result.put("infra", infraEmp);
        result.put("db", dbEmp);
        result.put("app", appSelection);

        return result;
    }

    private String pickByShift(DayRoster day, String key, List<String> appPool) {

        List<String> candidates = new ArrayList<>();

        for (Shift shift : day.getShifts()) {
            if (shift.getName().contains(key)) {

                for (Employee e : shift.getAssigned()) {
                    if (!e.getName().contains("OFF") &&
                        (e.getPrimaryRole().equalsIgnoreCase("APPLICATION")
                            || e.getPrimaryRole().equalsIgnoreCase("EDI"))) {

                        candidates.add(e.getName());
                    }
                }
            }
        }

        if (candidates.isEmpty()) return "-";

        return candidates.get(new Random().nextInt(candidates.size()));
    }
}
