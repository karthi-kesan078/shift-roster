package com.example.roster.service;

import com.example.roster.model.*;
import com.example.roster.repository.LeaveRequestRepository;
import com.example.roster.repository.ManagementDataRepository;
import com.example.roster.repository.RosterHistoryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ManagementAutoFillService {

    private final RosterHistoryRepository rosterRepo;
    private final ManagementDataRepository managementRepo;
    private final LeaveRequestRepository leaveRepo;
    public ManagementAutoFillService(
        RosterHistoryRepository rosterRepo,
        ManagementDataRepository managementRepo,
        LeaveRequestRepository leaveRepo
    ) {
        this.rosterRepo = rosterRepo;
        this.managementRepo = managementRepo;
        this.leaveRepo = leaveRepo;
    }

    public void generate(Long rosterId) throws Exception {

        RosterHistory history =
            rosterRepo.findById(rosterId).orElseThrow();

        ObjectMapper mapper = new ObjectMapper();

        RosterFullData data = mapper.readValue(
            history.getFullDataJson(),
            RosterFullData.class
        );
        generateHalf(rosterId, "FIRST", data);
        generateHalf(rosterId, "SECOND", data);
    }

    private void generateHalf(
        Long rosterId,
        String half,
        RosterFullData data
    ) {

        managementRepo.deleteByRosterIdAndHalf(
            rosterId,
            half
        );

        Map<String, ManagementData> map =
            new LinkedHashMap<>();
        // ===== SHIFT DAYS =====
        for (DayRoster day : data.getRoster()) {

            boolean include =
                half.equals("FIRST")
                    ? day.getDate() <= 16
                    : day.getDate() > 16;

            if (!include) continue;

            if (day.getShifts() == null) continue;

            for (Shift shift : day.getShifts()) {

                if (shift.getAssigned() == null) continue;

                for (Employee emp : shift.getAssigned()) {

                    if (emp.getName().contains("OFF")) {
                        continue;
                    }

                    String name = emp.getName();

                    map.putIfAbsent(name, create(name));

                    ManagementData m = map.get(name);
                    m.setShift(shift.getName());
                    m.setShiftDays(m.getShiftDays() + 1);
                }
            }
        }

        // ===== ON CALL DAYS =====
        // ===== ON CALL DAYS =====
        if (data.getWeekendOnCall() != null) {

            processOnCall(
                map,
                data.getWeekendOnCall()
                    .get("saturdayEmployees"),
                half
            );

            processOnCall(
                map,
                data.getWeekendOnCall()
                    .get("sundayEmployees"),
                half
            );
        }
        // ===== HOLIDAY DAYS =====
        // ===== HOLIDAY DAYS =====
        if (data.getPublicHolidays() != null) {

            for (Map<String, Object> h :
                data.getPublicHolidays()) {

                Object dateObj = h.get("date");

                if (dateObj == null) continue;

                int holidayDate;

                try {

                    holidayDate =
                        Integer.parseInt(
                            dateObj.toString()
                        );

                } catch (Exception e) {

                    continue;
                }

                boolean include =
                    half.equals("FIRST")
                        ? holidayDate <= 16
                        : holidayDate > 16;

                if (!include) continue;
                Object infra = h.get("infra");
                Object db = h.get("db");

                addHoliday(map, infra);
                addHoliday(map, db);

// APP SHIFT EMPLOYEES
                Object appObj = h.get("app");

                if (appObj instanceof Map<?, ?> appMap) {

                    addHoliday(
                        map,
                        appMap.get("6AM-3PM")
                    );

                    addHoliday(
                        map,
                        appMap.get("2PM-11PM")
                    );

                    addHoliday(
                        map,
                        appMap.get("10PM-7AM")
                    );
                }
            }
        }
        // ===== LEAVE DEDUCTION =====
        List<LeaveRequest> leaves =
            leaveRepo.findByRosterId(rosterId);

        for (LeaveRequest leave : leaves) {

            // ONLY APPROVED
            if (!"APPROVED".equalsIgnoreCase(
                leave.getStatus())) {
                continue;
            }

            if (leave.getLeaveDate() == null) {
                continue;
            }

            String[] parts =
                leave.getLeaveDate().split("-");

            if (parts.length < 3) continue;

            int leaveDate =
                Integer.parseInt(parts[2]);

            boolean belongsToHalf =
                half.equals("FIRST")
                    ? leaveDate <= 16
                    : leaveDate > 16;

            // WRONG HALF
            if (!belongsToHalf) continue;

            String employeeName =
                leave.getEmployeeName();

            if (!map.containsKey(employeeName)) {
                continue;
            }

            ManagementData m =
                map.get(employeeName);

            int current =
                m.getShiftDays();

            if (current > 0) {

                m.setShiftDays(current - 1);

                System.out.println(
                    "LEAVE DEDUCTED FOR: "
                        + employeeName
                        + " HALF: "
                        + half
                );
            }
        }
        // ===== SAVE =====
        for (ManagementData m : map.values()) {

            m.setRosterId(rosterId);
            m.setHalf(half);
          //  m.setAutoGenerated(true);

            managementRepo.save(m);
        }
    }
    private void addHoliday(
        Map<String, ManagementData> map,
        Object obj
    ) {

        if (obj == null) return;

        String name = obj.toString();

        if (
            name.isBlank()
                || name.equals("-")
                || name.equalsIgnoreCase("OFF")
        ) {
            return;
        }

        map.putIfAbsent(name, create(name));

        ManagementData m = map.get(name);

        m.setHolidayDays(
            m.getHolidayDays() + 1
        );
    }

    private void processOnCall(
        Map<String, ManagementData> map,
        Object obj,
        String half
    ) {

        if (!(obj instanceof List<?> list)) {
            return;
        }

        int count = 0;

        for (Object o : list) {

            if (o == null) continue;

            String name = o.toString();

            if (
                name == null
                    || name.trim().isBlank()
                    || name.trim().equals("-")
                    || name.trim().equalsIgnoreCase("No Employee")
                    || name.trim().equalsIgnoreCase("NoEmployee")
            ) {
                continue;
            }

            map.putIfAbsent(name, create(name));

            ManagementData m =
                map.get(name);

            // FIRST HALF
            if (count < 2) {

                if (half.equals("FIRST")) {

                    m.setOnCallDays(
                        m.getOnCallDays() + 1
                    );
                }
            }

            // SECOND HALF
            else {

                if (half.equals("SECOND")) {

                    m.setOnCallDays(
                        m.getOnCallDays() + 1
                    );
                }
            }

            count++;
        }
    }

    private ManagementData create(String name) {

        ManagementData m = new ManagementData();

        m.setEmployeeName(name);

        m.setShiftDays(0);
        m.setOnCallDays(0);
        m.setHolidayDays(0);

        m.setShiftAllowance(0);
        m.setOnCallAllowance(0);
        m.setHolidayAllowance(0);

        m.setExtraHours(0);
        m.setExtraHourAllowance(0);

        return m;
    }
}
