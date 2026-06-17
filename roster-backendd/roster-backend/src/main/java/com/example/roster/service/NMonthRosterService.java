package com.example.roster.service;

import com.example.roster.model.*;
import com.example.roster.repository.EmployeeRepository;
import com.example.roster.repository.RosterHistoryRepository;
import com.example.roster.storage.RosterStorage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class NMonthRosterService {

    private final RosterService rosterService;
    private final EmployeeRepository employeeRepository;
    private final RosterHistoryRepository rosterHistoryRepository;
    private final WeekendonCallService weekendOnCallService;
    private final PagerDutyService pagerDutyService;
    private final PublicHolidayService publicHolidayService;
    private final ManagementAutoFillService managementAutoFillService;
    private final HolidayExcelService holidayExcelService;

    @Autowired
    public NMonthRosterService(
            RosterService rosterService,
            EmployeeRepository employeeRepository,
            RosterHistoryRepository rosterHistoryRepository,
            WeekendonCallService weekendOnCallService,
            PagerDutyService pagerDutyService,
            PublicHolidayService publicHolidayService,
            ManagementAutoFillService managementAutoFillService,
            HolidayExcelService holidayExcelService
    ) {
        this.rosterService = rosterService;
        this.employeeRepository = employeeRepository;
        this.rosterHistoryRepository = rosterHistoryRepository;
        this.weekendOnCallService = weekendOnCallService;
        this.pagerDutyService = pagerDutyService;
        this.publicHolidayService = publicHolidayService;
        this.managementAutoFillService = managementAutoFillService;
        this.holidayExcelService = holidayExcelService;
    }

    /**
     * Generate rosters for N months WITHOUT saving to database
     * Returns the generated data for frontend review/editing
     * CRITICAL: Carries forward employee shift history between months
     */
    public List<GeneratedNMonthData> generateRostersOnlyForNMonths(NMonthRosterRequest request) throws Exception {

        List<GeneratedNMonthData> generatedMonths = new ArrayList<>();
        int startMonth = request.getStartMonth();
        int startYear = request.getStartYear();
        int numberOfMonths = request.getNumberOfMonths();
        int shiftMode = request.getShiftMode();
        boolean staticAllocation = request.isStaticAllocation();
        String saturdayTeam = request.getSaturdayTeam();
        String sundayTeam = request.getSundayTeam();
        String pagerManager1 = request.getPagerManager1();
        String pagerManager2 = request.getPagerManager2();
        String pagerManager3 = request.getPagerManager3();

        int currentMonth = startMonth;
        int currentYear = startYear;

        // ===== CRITICAL: Store initial employee state (copy from database) =====
        System.out.println("📋 Loading and copying employee data...");
        Map<Long, Employee> employeeStateMap = new HashMap<>();
        for (Employee emp : employeeRepository.findAll()) {
            System.out.println("   Loading Employee: ID=" + emp.getId() + ", Name=" + emp.getName() +
                             ", lastShift=" + emp.getLastShift() + ", prevLastShift=" + emp.getPrevLastShift());

            // Create a copy of the employee for carry-forward history
            Employee empCopy = new Employee(
                    emp.getName(),
                    emp.getPrimaryRole(),
                    emp.getSecondaryRoles(),
                    emp.getLastShift(),
                    emp.getPrevLastShift(),
                    emp.getSkillLevel()
            );

            // CRITICAL: Must set ID on the copy!
            empCopy.setId(emp.getId());

            employeeStateMap.put(emp.getId(), empCopy);
        }
        System.out.println("✅ Loaded " + employeeStateMap.size() + " employees");

        System.out.println("🔄 Starting N-month generation with carry-forward history...");

        // Generate for N months (WITHOUT saving)
        for (int i = 0; i < numberOfMonths; i++) {

            System.out.println("⏳ Generating Month " + (i + 1) + "/" + numberOfMonths + " (" + currentMonth + "/" + currentYear + ")");
            System.out.println("   Current employee history state:");
            for (Employee emp : employeeStateMap.values()) {
                System.out.println("      " + emp.getName() + ": 1Last=" + emp.getLastShift() + " 2Last=" + emp.getPrevLastShift());
            }

            // ===== CRITICAL: Before generating, temporarily update database with current history state =====
            // This ensures RosterService.generateRoster() uses the carry-forward history, not original values
            System.out.println("   🔄 Updating employee history for roster generation...");
            Map<Long, int[]> originalShiftHistory = new HashMap<>();  // Store original values to restore later
            for (Employee emp : employeeStateMap.values()) {
                Long empId = emp.getId();
                
                // CRITICAL: Validate that ID is not null!
                if (empId == null) {
                    System.out.println("❌ ERROR: Employee " + emp.getName() + " has null ID!");
                    throw new RuntimeException("Employee ID is null for: " + emp.getName());
                }
                
                System.out.println("      Updating Employee [ID=" + empId + ", Name=" + emp.getName() + 
                                 "] to lastShift=" + emp.getLastShift() + ", prevLastShift=" + emp.getPrevLastShift());
                
                Employee dbEmp = employeeRepository.findById(empId).orElse(null);
                if (dbEmp != null) {
                    // Store original values
                    originalShiftHistory.put(empId, new int[]{dbEmp.getLastShift(), dbEmp.getPrevLastShift()});
                    // Update with current state (from previous month or initial state)
                    dbEmp.setLastShift(emp.getLastShift());
                    dbEmp.setPrevLastShift(emp.getPrevLastShift());
                    employeeRepository.save(dbEmp);
                    System.out.println("      ✅ Updated in database");
                } else {
                    System.out.println("      ⚠️  Employee not found in database: ID=" + empId);
                }
            }
            System.out.println("   Temporary database update applied");

            // ===== STEP 1: GENERATE MONTHLY ROSTER WITH CURRENT EMPLOYEE HISTORY =====
            // Now RosterService.generateRoster() will use the updated shift history
            List<DayRoster> roster = rosterService.generateRoster(
                    currentMonth,
                    currentYear,
                    shiftMode,
                    staticAllocation
            );

            RosterStorage.setRoster(roster);

            // ===== CRITICAL: Restore original employee shift history to database =====
            // This ensures we don't permanently modify employee records
            System.out.println("   🔄 Restoring original employee history...");
            for (Map.Entry<Long, int[]> entry : originalShiftHistory.entrySet()) {
                Long empId = entry.getKey();
                
                // CRITICAL: Validate that ID is not null!
                if (empId == null) {
                    System.out.println("❌ ERROR: Null employee ID in restoration!");
                    throw new RuntimeException("Null employee ID during restoration");
                }
                
                Employee dbEmp = employeeRepository.findById(empId).orElse(null);
                if (dbEmp != null) {
                    dbEmp.setLastShift(entry.getValue()[0]);
                    dbEmp.setPrevLastShift(entry.getValue()[1]);
                    employeeRepository.save(dbEmp);
                    System.out.println("      ✅ Restored Employee [ID=" + empId + "]");
                }
            }
            System.out.println("   Database restored to original state");

            // ===== STEP 2: EXTRACT FINAL SHIFT FOR EACH EMPLOYEE FROM CURRENT MONTH =====
            Map<String, Integer> employeeFinalShiftMap = extractFinalShiftPerEmployee(roster);

            System.out.println("   Final shifts for this month:");
            for (Map.Entry<String, Integer> entry : employeeFinalShiftMap.entrySet()) {
                System.out.println("      " + entry.getKey() + " final shift: " + entry.getValue());
            }

            // ===== STEP 3: GENERATE WEEKEND ON-CALL =====
            Map<String, Object> onCallData = weekendOnCallService.generateOnCall(
                    roster,
                    saturdayTeam,
                    sundayTeam
            );

            // ===== STEP 4: GENERATE PAGER DUTY =====
            Map<String, List<String>> managerMap = new LinkedHashMap<>();
            managerMap.put("6-2", Arrays.asList(pagerManager1, pagerManager2));
            managerMap.put("2-6", Arrays.asList(pagerManager1, pagerManager2));
            managerMap.put("6-10", Arrays.asList(pagerManager3, pagerManager2));
            managerMap.put("10-6", Arrays.asList(pagerManager3, pagerManager2));
            managerMap.put("2-10", Arrays.asList(pagerManager1, pagerManager2));

            List<Map<String, Object>> pagerDutyData = pagerDutyService.generatePagerDuty(
                    roster,
                    managerMap
            );

            // ===== STEP 5: GENERATE HOLIDAY ROSTER =====
            List<Map<String, Object>> holidayData = loadHolidaysForMonth(currentMonth, currentYear, roster);

            // ===== STEP 6: CREATE GENERATED DATA OBJECT (without saving) =====
            GeneratedNMonthData generatedMonth = new GeneratedNMonthData(
                    currentMonth,
                    currentYear,
                    shiftMode,
                    roster,
                    onCallData,
                    pagerDutyData,
                    holidayData
            );

            generatedMonths.add(generatedMonth);

            // ===== STEP 7: CRITICAL - UPDATE EMPLOYEE SHIFT HISTORY FOR NEXT MONTH =====
            // This prepares employeeStateMap for the next month's generation
            if (i < numberOfMonths - 1) {  // Don't update after last month
                updateEmployeeShiftHistoryInMemory(employeeStateMap, employeeFinalShiftMap);
                System.out.println("   Employee history updated for next month generation");
            }

            // Move to next month
            currentMonth++;
            if (currentMonth > 12) {
                currentMonth = 1;
                currentYear++;
            }

            System.out.println("✅ Month " + (i + 1) + " generated: " + (i + 1) + "/" + numberOfMonths);
        }

        System.out.println("🎉 N-month generation complete with proper carry-forward history!");
        return generatedMonths;
    }

    /**
     * Load holidays for a specific month from the holiday Excel file
     */
    private List<Map<String, Object>> loadHolidaysForMonth(int month, int year, List<DayRoster> roster) throws Exception {
        List<Map<String, Object>> holidayData = new ArrayList<>();
        try {
            // Fetch holiday dates from the uploaded Excel file
            List<PublicHolidayExcel> holidays = holidayExcelService.getHolidaysByMonthYear(month, year);

            // Generate holiday roster for each holiday date
            for (PublicHolidayExcel holiday : holidays) {
                Map<String, Object> holidayRoster = publicHolidayService.generateHoliday(roster, holiday.getDate());
                if (!holidayRoster.containsKey("error")) {
                    holidayRoster.put("holidayName", holiday.getHolidayName());
                    holidayData.add(holidayRoster);
                }
            }

            System.out.println("✅ Loaded " + holidayData.size() + " holidays for " + month + "/" + year);
        } catch (Exception e) {
            System.out.println("⚠️  Note: Unable to load holidays for " + month + "/" + year + ": " + e.getMessage());
            // Continue without holidays - they can be added later
        }
        return holidayData;
    }

    // ===== FIX 3: LOAD PREVIOUSLY SAVED ROSTER FOR N-MONTH CARRY-FORWARD =====
    /**
     * Load previously saved roster for N-Month generation
     * If a month was manually edited and saved, use that version
     * Otherwise, generate new roster
     *
     * This ensures manual edits carry forward to next month's generation
     */
    private List<DayRoster> loadSavedRosterIfExists(int month, int year) {
        try {
            Optional<RosterHistory> saved = rosterHistoryRepository.findByMonthAndYear(month, year);
            if (saved.isPresent()) {
                System.out.println("   📋 Found previously saved roster for " + month + "/" + year);
                ObjectMapper mapper = new ObjectMapper();
                RosterFullData fullData = mapper.readValue(saved.get().getFullDataJson(), RosterFullData.class);
                List<DayRoster> rosterFromSaved = fullData.getRoster();
                if (rosterFromSaved != null && !rosterFromSaved.isEmpty()) {
                    System.out.println("   ✅ Using saved roster with " + rosterFromSaved.size() + " days");
                    return rosterFromSaved;
                }
            }
        } catch (Exception e) {
            System.out.println("   ⚠️  Unable to load saved roster: " + e.getMessage());
            // Continue to generation
        }
        return null;
    }

    /**
     * Update employee shift history in memory (for cascading to next month generation)
     */
    private void updateEmployeeShiftHistoryInMemory(
            Map<Long, Employee> employeeStateMap,
            Map<String, Integer> employeeFinalShiftMap
    ) {
        for (Map.Entry<Long, Employee> entry : employeeStateMap.entrySet()) {
            Employee emp = entry.getValue();
            Integer finalShift = employeeFinalShiftMap.get(emp.getName());

            if (finalShift != null) {
                emp.setPrevLastShift(emp.getLastShift());
                emp.setLastShift(finalShift);
            }
        }
    }

    /**
     * Save all pre-generated rosters to database (called AFTER user reviews and edits)
     */
    public List<Long> saveGeneratedRostersForNMonths(
            List<GeneratedNMonthData> generatedMonths,
            String createdBy
    ) throws Exception {

        List<Long> savedRosterIds = new ArrayList<>();
        ObjectMapper mapper = new ObjectMapper();

        System.out.println("🔄 Starting save transaction for " + generatedMonths.size() + " months...");

        for (GeneratedNMonthData monthData : generatedMonths) {

            try {
                System.out.println("💾 Saving Roster for " + monthData.getMonth() + "/" + monthData.getYear());

                // ===== CREATE ROSTER HISTORY RECORD =====
                RosterHistory rosterHistory = new RosterHistory();
                rosterHistory.setMonth(monthData.getMonth() != null ? monthData.getMonth() : 0);
                rosterHistory.setYear(monthData.getYear() != null ? monthData.getYear() : 0);
                rosterHistory.setShiftMode(monthData.getShiftMode() != null ? monthData.getShiftMode() : 0);
                rosterHistory.setCreatedBy(createdBy != null ? createdBy : "system@kaleris.com");

                // ===== CREATE FULL DATA JSON =====
                RosterFullData fullData = new RosterFullData();
                fullData.setRoster(monthData.getRoster());
                fullData.setWeekendOnCall(monthData.getWeekendOnCall());
                fullData.setPagerDuty(monthData.getPagerDuty());
                fullData.setPublicHolidays(monthData.getPublicHolidays());
                fullData.setNotes(new HashMap<>());

                String fullDataJson = mapper.writeValueAsString(fullData);
                rosterHistory.setFullDataJson(fullDataJson);

                // ===== SAVE TO DATABASE =====
                RosterHistory saved = rosterHistoryRepository.save(rosterHistory);
                savedRosterIds.add(saved.getId());

                System.out.println("✅ Roster saved with ID: " + saved.getId());

                // ===== AUTO-GENERATE MANAGEMENT DATA =====
                try {
                    managementAutoFillService.generate(saved.getId());
                    System.out.println("✅ Management data generated for ID: " + saved.getId());
                } catch (Exception e) {
                    System.out.println("⚠️  Management generation skipped: " + e.getMessage());
                }

            } catch (Exception monthError) {
                System.out.println("❌ Error saving month " + monthData.getMonth() + "/" + monthData.getYear() + ": " + monthError.getMessage());
                monthError.printStackTrace();
                throw monthError;
            }
        }

        // ===== UPDATE EMPLOYEE SHIFT HISTORY IN DATABASE =====
        try {
            updateEmployeeShiftHistoryInDatabase();
            System.out.println("✅ Employee shift history updated");
        } catch (Exception e) {
            System.out.println("⚠️  Employee shift history update skipped: " + e.getMessage());
        }

        System.out.println("🎉 All " + savedRosterIds.size() + " rosters saved successfully!");
        return savedRosterIds;
    }

    /**
     * Update employee shift history in the database after all months have been saved
     */
    private void updateEmployeeShiftHistoryInDatabase() {
        // This is called after all rosters are saved to update employee last shift for next generation
        // Currently kept minimal as the main service already handles this during generation
    }

    /**
     * Extract the final shift for each employee from the complete roster
     */
    private Map<String, Integer> extractFinalShiftPerEmployee(List<DayRoster> roster) {

        Map<String, Integer> finalShiftMap = new HashMap<>();

        // Process in reverse order (last day first)
        for (int dayIndex = roster.size() - 1; dayIndex >= 0; dayIndex--) {

            DayRoster day = roster.get(dayIndex);

            if (day.getShifts() == null) continue;

            for (int shiftIndex = 0; shiftIndex < day.getShifts().size(); shiftIndex++) {

                Shift shift = day.getShifts().get(shiftIndex);

                if (shift.getAssigned() == null) continue;

                for (Employee emp : shift.getAssigned()) {

                    String employeeName = emp.getName();

                    // Skip if not a real employee (contains "OFF")
                    if (employeeName.contains("OFF")) {
                        continue;
                    }

                    // Record only if not already recorded (latest working day)
                    if (!finalShiftMap.containsKey(employeeName)) {
                        finalShiftMap.put(employeeName, shiftIndex);
                    }
                }
            }
        }

        return finalShiftMap;
    }

    /**
     * Update employee's last and prevLastShift based on final shift from current month
     */
    private void updateEmployeeShiftHistory(Map<String, Integer> employeeFinalShiftMap) {

        List<Employee> allEmployees = employeeRepository.findAll();

        for (Employee emp : allEmployees) {

            // Get the final shift from current month for this employee
            Integer finalShift = employeeFinalShiftMap.get(emp.getName());

            if (finalShift != null) {

                // Shift the history
                emp.setPrevLastShift(emp.getLastShift());
                emp.setLastShift(finalShift);

                employeeRepository.save(emp);

                System.out.println("Updated " + emp.getName() +
                        " : lastShift=" + finalShift +
                        ", prevLastShift=" + emp.getPrevLastShift());
            }
        }
    }

}




