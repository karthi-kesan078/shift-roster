package com.example.roster.service;

import com.example.roster.model.Employee;
import com.example.roster.model.RosterHistory;
import com.example.roster.model.ShiftTransition;

import com.example.roster.repository.EmployeeRepository;
import com.example.roster.repository.RosterHistoryRepository;
import com.example.roster.repository.ShiftTransitionRepository;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;

import java.util.*;

@Service
public class ShiftTransitionService {

    private final ShiftTransitionRepository transitionRepo;

    private final EmployeeRepository employeeRepo;

    private final RosterHistoryRepository rosterRepo;

    public ShiftTransitionService(
        ShiftTransitionRepository transitionRepo,
        EmployeeRepository employeeRepo,
        RosterHistoryRepository rosterRepo
    ) {

        this.transitionRepo = transitionRepo;
        this.employeeRepo = employeeRepo;
        this.rosterRepo = rosterRepo;
    }

    public void generate(Long rosterId)
        throws Exception {

        transitionRepo.deleteByRosterId(rosterId);

        RosterHistory roster =
            rosterRepo.findById(rosterId)
                .orElseThrow();

        ObjectMapper mapper =
            new ObjectMapper();

        JsonNode root =
            mapper.readTree(
                roster.getFullDataJson()
            );

        JsonNode rosterArray =
            root.get("roster");

        List<Employee> employees =
            employeeRepo.findAll();

        String currentMonthName =
            Month.of(
                roster.getMonth()
            ).name();

        YearMonth currentYM =
            YearMonth.of(
                roster.getYear(),
                roster.getMonth()
            );

        YearMonth previousYM =
            currentYM.minusMonths(1);

        for (Employee emp : employees) {

            if (
                emp.getOff1() == null
                    ||
                    emp.getOff2() == null
            ) {

                continue;
            }

            // ===== PREVIOUS OFF =====
            String previousOff =
                emp.getOff1()
                    + "/"
                    + emp.getOff2();

            // ===== DETECT CURRENT OFFS =====
            Map<String, Integer>
                offFrequency =
                new HashMap<>();

            for (JsonNode day : rosterArray) {

                String dayName =
                    day.get("day")
                        .asText();

                JsonNode shifts =
                    day.get("shifts");

                boolean offFound = false;

                for (JsonNode shift : shifts) {

                    JsonNode assigned =
                        shift.get("assigned");

                    for (JsonNode a : assigned) {

                        String raw =
                            a.get("name")
                                .asText();

                        String clean =
                            raw.replace(
                                " (OFF)",
                                ""
                            );

                        if (
                            clean.equalsIgnoreCase(
                                emp.getName()
                            )
                                &&
                                raw.contains("OFF")
                        ) {

                            offFound = true;
                        }
                    }
                }

                if (offFound) {

                    offFrequency.put(
                        dayName,

                        offFrequency.getOrDefault(
                            dayName,
                            0
                        ) + 1
                    );
                }
            }

            if (offFrequency.size() < 2) {

                continue;
            }

            // ===== SORT MOST COMMON OFF DAYS =====
            List<Map.Entry<String, Integer>>
                sorted =
                new ArrayList<>(
                    offFrequency.entrySet()
                );

            sorted.sort(
                (a, b) ->
                    b.getValue()
                        - a.getValue()
            );

            String currentOff1 =
                sorted.get(0).getKey();

            String currentOff2 =
                sorted.get(1).getKey();

            String currentOff =
                currentOff1
                    + "/"
                    + currentOff2;

            // ===== SAME PATTERN =====
            if (
                previousOff.equalsIgnoreCase(
                    currentOff
                )
            ) {

                continue;
            }

            // ===== SAFE TRANSITION DATE =====

            int transitionDate =
                findSafeTransitionDate(

                    emp.getOff2(),

                    roster.getMonth(),

                    roster.getYear()
                );

            // ===== SAVE TRANSITION =====
            ShiftTransition t =
                new ShiftTransition();

            t.setRosterId(rosterId);

            t.setEmployeeName(
                emp.getName()
            );

            t.setPreviousOff(
                previousOff
            );

            t.setCurrentOff(
                currentOff
            );

            t.setTransitionStart(
                "Starts "
                    + currentMonthName
                    + " from "
                    + transitionDate
                    + " "
                    + currentMonthName
            );

            transitionRepo.save(t);
        }
    }
    private int findSafeTransitionDate(

        String previousOff2,

        int month,

        int year
    ) {

        LocalDate date =
            LocalDate.of(
                year,
                month,
                1
            );

        for (int i = 0; i < 10; i++) {

            if (

                date.getDayOfWeek()
                    .name()
                    .equalsIgnoreCase(
                        previousOff2
                    )
            ) {

                return date.plusDays(1)
                    .getDayOfMonth();
            }

            date = date.plusDays(1);
        }

        return 1;
    }
}
