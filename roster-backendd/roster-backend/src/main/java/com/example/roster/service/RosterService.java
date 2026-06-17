package com.example.roster.service;

import com.example.roster.model.DayRoster;
import com.example.roster.model.Employee;
import com.example.roster.model.Shift;
import com.example.roster.repository.EmployeeRepository;
import com.example.roster.storage.RosterStorage;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.DayOfWeek;
import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RosterService {

    private final EmployeeRepository employeeRepository;

    public RosterService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    // Main Method to Generate Roster - with Static Allocation support
    public List<DayRoster> generateRoster(int month, int year, int shiftMode, boolean staticAllocation) {

        if (shiftMode == 5) {
            return generateRoster5(month, year);
        } else if(shiftMode == 4){
            return generateRoster4(month, year, staticAllocation);
        } else {
            return generateRoster3(month, year, staticAllocation);
        }
    }

    // Backward compatibility - default staticAllocation to false
    public List<DayRoster> generateRoster(int month, int year, int shiftMode) {
        return generateRoster(month, year, shiftMode, false);
    }

    public List<DayRoster> generateRoster5(int month, int year) {

        List<Employee> employees = employeeRepository.findAll();

        List<Shift> shifts = createShifts();

        adjustRequirementBasedOnEmployeeCount(employees, shifts);

        allocateEmployees5(employees, shifts);

        return generateMonthlyRoster(month, year, shifts);
    }

    private List<DayRoster> applyWeekendLogic(
        int month,
        int year,
        List<Shift> shifts
    ) {

        YearMonth yearMonth =
            YearMonth.of(year, month);

        Map<DayOfWeek, List<Integer>> dayMap =
            new LinkedHashMap<>();

        for (DayOfWeek day : DayOfWeek.values()) {

            dayMap.put(
                day,
                new ArrayList<>()
            );
        }

        for (int d = 1;
            d <= yearMonth.lengthOfMonth();
            d++) {

            LocalDate date =
                yearMonth.atDay(d);

            dayMap.get(
                date.getDayOfWeek()
            ).add(d);
        }

        Random random =
            new Random();

        // ===== SHIFT 2 WEEKEND OFF =====

        Set<Employee> weekendOff =
            new HashSet<>();

        for (Shift shift : shifts) {

            if (shift.getIndex() == 2) {

                weekendOff.addAll(
                    shift.getAssigned()
                );
            }
        }

        // ===== SELECT WEEKDAY OFF PEOPLE =====

        Set<Employee> infraWeekOff =
            new HashSet<>();

        Set<Employee> appWeekOff =
            new HashSet<>();

        for (Shift shift : shifts) {

            if (

                shift.getIndex() == 0

                    ||

                    shift.getIndex() == 1

                    ||

                    shift.getIndex() == 3

            ) {

                // ===== INFRA =====

                List<Employee> infraList =

                    shift.getAssigned()
                        .stream()
                        .filter(e ->

                            e.getPrimaryRole()
                                .equals("INFRA")

                                &&

                                e.getSkillLevel()
                                    .equalsIgnoreCase("LOW")
                        )
                        .toList();

                if (!infraList.isEmpty()) {

                    infraWeekOff.add(

                        infraList.get(
                            random.nextInt(
                                infraList.size()
                            )
                        )
                    );
                }

                // ===== APPLICATION =====

                List<Employee> appList =

                    shift.getAssigned()
                        .stream()
                        .filter(e ->

                            e.getPrimaryRole()
                                .equals("APPLICATION")

                                &&

                                e.getSkillLevel()
                                    .equalsIgnoreCase("LOW")
                        )
                        .toList();

                if (!appList.isEmpty()) {

                    appWeekOff.add(

                        appList.get(
                            random.nextInt(
                                appList.size()
                            )
                        )
                    );
                }
            }
        }

        List<DayRoster> result =
            new ArrayList<>();

        /*
         * STORE PREVIOUS OFFS
         * BEFORE NEW ASSIGNMENT
         */

        for (Shift shift : shifts) {

            for (Employee emp : shift.getAssigned()) {

                emp.setPreviousOff1(
                    emp.getOff1()
                );

                emp.setPreviousOff2(
                    emp.getOff2()
                );
            }

            employeeRepository.saveAll(
                shift.getAssigned()
            );
        }

        // ===== MAIN LOGIC =====

        for (
            Map.Entry<DayOfWeek, List<Integer>> entry
            : dayMap.entrySet()
        ) {

            DayOfWeek day =
                entry.getKey();

            List<Integer> dates =
                entry.getValue();

            for (Integer date : dates) {

                DayRoster dayRoster =

                    new DayRoster(
                        day.toString(),
                        date,
                        new ArrayList<>()
                    );

                List<Shift> dayShifts =
                    new ArrayList<>();

                for (Shift shift : shifts) {

                    Shift newShift =

                        new Shift(
                            shift.getIndex(),
                            shift.getName()
                        );

                    for (Employee emp : shift.getAssigned()) {

                        boolean isWeekend =

                            day == DayOfWeek.SATURDAY

                                ||

                                day == DayOfWeek.SUNDAY;

                        boolean off = false;

                        // ===== INFRA =====

                        if (

                            (

                                day == DayOfWeek.TUESDAY

                                    ||

                                    day == DayOfWeek.WEDNESDAY

                            )

                                &&

                                infraWeekOff.contains(emp)

                        ) {

                            off = true;

                            emp.setOff1(
                                "TUESDAY"
                            );

                            emp.setOff2(
                                "WEDNESDAY"
                            );
                        }

                        // ===== APPLICATION =====

                        else if (

                            (

                                day == DayOfWeek.THURSDAY

                                    ||

                                    day == DayOfWeek.FRIDAY

                            )

                                &&

                                appWeekOff.contains(emp)

                        ) {

                            off = true;

                            emp.setOff1(
                                "THURSDAY"
                            );

                            emp.setOff2(
                                "FRIDAY"
                            );
                        }

                        // ===== WEEKEND =====

                        else if (isWeekend) {

                            // SHIFT 2 OFF

                            if (
                                weekendOff.contains(emp)
                            ) {

                                off = true;

                                emp.setOff1(
                                    "SATURDAY"
                                );

                                emp.setOff2(
                                    "SUNDAY"
                                );
                            }

                            // SELECTED WORK

                            else if (

                                infraWeekOff.contains(emp)

                                    ||

                                    appWeekOff.contains(emp)

                            ) {

                                off = false;
                            }

                            // OTHERS OFF

                            else {

                                off = true;

                                emp.setOff1(
                                    "SATURDAY"
                                );

                                emp.setOff2(
                                    "SUNDAY"
                                );
                            }
                        }

                        // ===== ASSIGN =====

                        if (off) {

                            Employee offEmp =
                                new Employee();

                            offEmp.setName(
                                emp.getName()
                                    + " (OFF)"
                            );

                            offEmp.setPrimaryRole(
                                emp.getPrimaryRole()
                            );

                            newShift.getAssigned()
                                .add(offEmp);

                        } else {

                            newShift.getAssigned()
                                .add(emp);
                        }
                    }

                    employeeRepository.saveAll(
                        shift.getAssigned()
                    );

                    dayShifts.add(newShift);
                }

                dayRoster.setShifts(
                    dayShifts
                );

                result.add(dayRoster);
            }
        }

        return result;
    }

    private List<DayRoster> generateMonthlyRoster(int month, int year, List<Shift> shifts) {

        return applyWeekendLogic(month, year, shifts);
    }


    // Create shifts
    private List<Shift> createShifts() {

        List<Shift> shifts = List.of(
                new Shift(0, "6AM - 3PM"),
                new Shift(1, "12PM - 9PM"),
                new Shift(2, "2PM - 11PM"),
                new Shift(3, "5PM - 2AM"),
                new Shift(4, "10PM - 7AM")
        );

        // Requirements
        shifts.get(0).getRequirement().put("INFRA", 2);
        shifts.get(0).getRequirement().put("APPLICATION", 2);

        shifts.get(2).getRequirement().put("INFRA", 1);
        shifts.get(2).getRequirement().put("APPLICATION", 1);

        shifts.get(3).getRequirement().put("INFRA", 2);
        shifts.get(3).getRequirement().put("APPLICATION", 2);

        shifts.get(4).getRequirement().put("INFRA", 2);
        shifts.get(4).getRequirement().put("APPLICATION", 2);


        return shifts;
    }

    private void adjustRequirementBasedOnEmployeeCount(
            List<Employee> employees,
            List<Shift> shifts
    ) {

        Map<String, Long> roleCount = employees.stream()
                .collect(Collectors.groupingBy(
                        Employee::getPrimaryRole,
                        Collectors.counting()
                ));

        Random random = new Random();

        Map<String, Integer> baseCount = Map.of(
                "INFRA", 7,
                "APPLICATION", 7
        );

        for (Map.Entry<String, Long> entry : roleCount.entrySet()) {

            String role = entry.getKey();
            int count = entry.getValue().intValue();

            int base = baseCount.getOrDefault(role, count);

            if (count > base) {

                int extra = count - base;

                for (int i = 0; i < extra; i++) {

                    List<Shift> validShifts = shifts.stream()
                            .filter(s -> s.getRequirement().containsKey(role))
                            .toList();

                    Shift randomShift =
                            validShifts.get(
                                    random.nextInt(validShifts.size())
                            );

                    randomShift.getRequirement().put(
                            role,
                            randomShift.getRequirement().get(role) + 1
                    );
                }
            }
        }
    }

    // Allocation Logic (We'll build here step-by-step)
    private void allocateEmployees5(List<Employee> employees, List<Shift> shifts) {

        Set<Employee> used = new HashSet<>();

        // ===== SHIFT 1 SPECIAL RULE =====

        Shift shift1 = shifts.get(1);

        List<Employee> shift1Candidates = employees.stream()
                .filter(e -> e.getSkillLevel().equalsIgnoreCase("HIGH"))
                .toList();

        Employee first = null;
        Employee second = null;

// First HIGH
        for (Employee e : shift1Candidates) {
            if (!used.contains(e)) {
                first = e;
                break;
            }
        }

// Second HIGH different role
        for (Employee e : shift1Candidates) {
            if (!used.contains(e) &&
                    first != null &&
                    !e.getPrimaryRole().equals(first.getPrimaryRole())) {

                second = e;
                break;
            }
        }

// Assign
        if (first != null) {
            shift1.getAssigned().add(first);
            used.add(first);
        }

        if (second != null) {
            shift1.getAssigned().add(second);
            used.add(second);
        }

        // ===== DB LOGIC =====

        List<Employee> dbEmployees = employees.stream()
                .filter(e -> e.getPrimaryRole().equalsIgnoreCase("DB"))
                .toList();

        int dbCount = dbEmployees.size();

// Helper function
        Function<Integer, Employee> pickDB = (targetShift) -> {
            for (Employee e : dbEmployees) {
                if (!used.contains(e) && e.getLastShift() != targetShift) {
                    return e;
                }
            }
            return null;
        };

        boolean dbInShift1 = shift1.getAssigned().stream()
                .anyMatch(e -> e.getPrimaryRole().equalsIgnoreCase("DB"));

        if (dbCount == 4) {

            int[] baseShifts = {0, 3, 4};

            for (int s : baseShifts) {
                Employee e = pickDB.apply(s);
                if (e != null) {
                    shifts.get(s).getAssigned().add(e);
                    used.add(e);
                }
            }

            Employee dbEmp = pickDB.apply(2);
            if (dbEmp != null) {
                shifts.get(2).getAssigned().add(dbEmp);
                used.add(dbEmp);
            }
        } else if (dbCount == 5) {

            if (dbInShift1) {

                for (int s = 0; s < 5; s++) {
                    Employee e = pickDB.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }

            } else {

                // Shift 0 → 2 DB
                for (int i = 0; i < 2; i++) {
                    Employee e = pickDB.apply(0);
                    if (e != null) {
                        shifts.get(0).getAssigned().add(e);
                        used.add(e);
                    }
                }

                // Shift 2,3,4
                for (int s : new int[]{2, 3, 4}) {
                    Employee e = pickDB.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }
            }
        } else if (dbCount == 6) {

            if (dbInShift1) {

                // Shift 0 → 2
                for (int i = 0; i < 2; i++) {
                    Employee e = pickDB.apply(0);
                    if (e != null) {
                        shifts.get(0).getAssigned().add(e);
                        used.add(e);
                    }
                }

                for (int s : new int[]{2, 3, 4}) {
                    Employee e = pickDB.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }

            } else {

                // Shift 0 & 2 → 2 each
                for (int s : new int[]{0, 2}) {
                    for (int i = 0; i < 2; i++) {
                        Employee e = pickDB.apply(s);
                        if (e != null) {
                            shifts.get(s).getAssigned().add(e);
                            used.add(e);
                        }
                    }
                }

                // Shift 3 & 4
                for (int s : new int[]{3, 4}) {
                    Employee e = pickDB.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }
            }
        } else {

            // General Requirement Logic
            shifts.get(0).getRequirement().put("DB", 2);
            shifts.get(2).getRequirement().put("DB", 1);
            shifts.get(3).getRequirement().put("DB", 2);
            shifts.get(4).getRequirement().put("DB", 2);

        }

        // ===== EDI LOGIC =====

        List<Employee> ediEmployees = employees.stream()
                .filter(e -> e.getPrimaryRole().equalsIgnoreCase("EDI"))
                .toList();

        int ediCount = ediEmployees.size();

// helper
        Function<Integer, Employee> pickEDI = (targetShift) -> {
            for (Employee e : ediEmployees) {
                if (!used.contains(e) && e.getLastShift() != targetShift) {
                    return e;
                }
            }
            return null;
        };

        boolean ediInShift1 = shift1.getAssigned().stream()
                .anyMatch(e -> e.getPrimaryRole().equalsIgnoreCase("EDI"));

        if (ediCount == 3) {

            for (int s : new int[]{0, 3, 2}) {
                Employee e = pickEDI.apply(s);
                if (e != null) {
                    shifts.get(s).getAssigned().add(e);
                    used.add(e);
                }
            }
        } else if (ediCount == 4) {

            int[] baseShifts = {0, 3, 4};

            for (int s : baseShifts) {
                Employee e = pickEDI.apply(s);
                if (e != null) {
                    shifts.get(s).getAssigned().add(e);
                    used.add(e);
                }
            }

            Employee e = pickEDI.apply(2);
            if (e != null) {
                shifts.get(2).getAssigned().add(e);
                used.add(e);
            }
        } else if (ediCount == 5) {

            if (ediInShift1) {

                for (int s = 0; s < 5; s++) {
                    Employee e = pickEDI.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }

            } else {

                for (int i = 0; i < 2; i++) {
                    Employee e = pickEDI.apply(0);
                    if (e != null) {
                        shifts.get(0).getAssigned().add(e);
                        used.add(e);
                    }
                }

                for (int s : new int[]{2, 3, 4}) {
                    Employee e = pickEDI.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }
            }
        } else if (ediCount == 6) {

            if (ediInShift1) {

                for (int i = 0; i < 2; i++) {
                    Employee e = pickEDI.apply(0);
                    if (e != null) {
                        shifts.get(0).getAssigned().add(e);
                        used.add(e);
                    }
                }

                for (int s : new int[]{2, 3, 4}) {
                    Employee e = pickEDI.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }

            } else {

                for (int s : new int[]{0, 2}) {
                    for (int i = 0; i < 2; i++) {
                        Employee e = pickEDI.apply(s);
                        if (e != null) {
                            shifts.get(s).getAssigned().add(e);
                            used.add(e);
                        }
                    }
                }

                for (int s : new int[]{3, 4}) {
                    Employee e = pickEDI.apply(s);
                    if (e != null) {
                        shifts.get(s).getAssigned().add(e);
                        used.add(e);
                    }
                }
            }
        } else {

            shifts.get(0).getRequirement().put("EDI", 2);
            shifts.get(2).getRequirement().put("EDI", 1);
            shifts.get(3).getRequirement().put("EDI", 2);
            shifts.get(4).getRequirement().put("EDI", 2);

        }

        // ===== SORT BY PREFERRED SHIFT =====

        employees.sort(Comparator.comparingInt(Employee::preferredShift));

        // ===== REMAINING ROLE ALLOCATION =====

        for (Shift shift : shifts) {

            // Skip shift 1 (already handled)
            if (shift.getIndex() == 1) continue;

            for (Map.Entry<String, Integer> req : shift.getRequirement().entrySet()) {

                String role = req.getKey();
                int needed = req.getValue();

                // ===== First Pass → Preferred shift + Primary role =====

                for (Employee e : employees) {

                    if (needed == 0) break;

                    if (!used.contains(e)
                            && e.getPrimaryRole().equalsIgnoreCase(role)
                            && e.preferredShift() == shift.getIndex()
                            && !role.equalsIgnoreCase("DB")
                            && !role.equalsIgnoreCase("EDI")) {

                        shift.getAssigned().add(e);
                        used.add(e);
                        needed--;
                    }
                }

                // ===== Second Pass → Primary role =====

                for (Employee e : employees) {

                    if (needed == 0) break;

                    if (!used.contains(e)
                            && e.getPrimaryRole().equalsIgnoreCase(role)
                            && !role.equalsIgnoreCase("DB")
                            && !role.equalsIgnoreCase("EDI")) {

                        shift.getAssigned().add(e);
                        used.add(e);
                        needed--;
                    }
                }

                // ===== Third Pass → Secondary role =====

                for (Employee e : employees) {

                    if (needed == 0) break;

                    if (!used.contains(e)
                            && e.canHandle(role)
                            && e.preferredShift() == shift.getIndex()) {

                        shift.getAssigned().add(e);
                        used.add(e);
                        needed--;
                    }
                }

                // ===== Fourth Pass → HIGH skill fallback =====

                for (Employee e : employees) {

                    if (needed == 0) break;

                    if (!used.contains(e)
                            && e.getSkillLevel().equalsIgnoreCase("HIGH")) {

                        shift.getAssigned().add(e);
                        used.add(e);
                        needed--;
                    }
                }
                for (Employee e : employees) {

                    if (!used.contains(e)) {

                        List<Shift> availableShifts = shifts.stream()
                                .filter(s -> {

                                    long count = s.getAssigned().stream()
                                            .filter(emp -> emp.getPrimaryRole().equals(e.getPrimaryRole()))
                                            .count();

                                    int reqqq = s.getRequirement()
                                            .getOrDefault(e.getPrimaryRole(), 0);

                                    return count < reqqq;
                                })
                                .toList();

                        if (!availableShifts.isEmpty()) {

                            // OPTIONAL: better than random → pick least filled
                            Shift s = availableShifts.stream()
                                    .min(Comparator.comparingInt(x -> x.getAssigned().size()))
                                    .get();

                            s.getAssigned().add(e);
                            used.add(e);
                        }
                    }
                }
            }
        }


    }


    public List<DayRoster> generateRoster4(int month, int year, boolean staticAllocation) {

        List<Employee> employees = employeeRepository.findAll();

        List<Shift> shifts = createShifts4();

        adjustRequirementFor4Shift(employees, shifts);

        if (staticAllocation) {
            // Apply Static Allocation for 4-Shift Mode
            allocateEmployees4Static(employees, shifts);
        } else {
            // Use standard allocation logic
            allocateEmployeesFor4Shift(employees, shifts);
        }

        return generateMonthlyRoster4(month, year, shifts);
    }

    // Backward compatibility - default staticAllocation to false
    public List<DayRoster> generateRoster4(int month, int year) {
        return generateRoster4(month, year, false);
    }
    private List<DayRoster> generateMonthlyRoster4(int month, int year, List<Shift> shifts) {

        return applyWeekendLogic4(month, year, shifts);
    }


    private List<Shift> createShifts4() {

        List<Shift> shifts = List.of(
                new Shift(0, "6AM - 3PM"),
                new Shift(1, "2PM - 11PM"),
                new Shift(2, "5PM - 2AM"),
                new Shift(3, "10PM - 7AM")
        );

        // Shift 0
        shifts.get(0).getRequirement().put("INFRA", 2);
        shifts.get(0).getRequirement().put("APPLICATION", 2);
        shifts.get(0).getRequirement().put("DB", 1);

        // Shift 1
        shifts.get(1).getRequirement().put("INFRA", 2);
        shifts.get(1).getRequirement().put("APPLICATION", 2);
        shifts.get(1).getRequirement().put("DB", 1);

        // Shift 2
        shifts.get(2).getRequirement().put("INFRA", 1);
        shifts.get(2).getRequirement().put("APPLICATION", 1);
        shifts.get(2).getRequirement().put("DB", 1);

        // Shift 3
        shifts.get(3).getRequirement().put("INFRA", 2);
        shifts.get(3).getRequirement().put("APPLICATION", 2);
        shifts.get(3).getRequirement().put("DB", 1);

        return shifts;
    }
    private void adjustRequirementFor4Shift(
            List<Employee> employees,
            List<Shift> shifts
    ) {

        Map<String, Long> roleCount = employees.stream()
                .collect(Collectors.groupingBy(
                        Employee::getPrimaryRole,
                        Collectors.counting()
                ));

        Random random = new Random();

        Map<String, Integer> baseCount = Map.of(
                "INFRA", 7,
                "APPLICATION", 7,
                "DB", 4,
                "EDI", 3
        );

        for (Map.Entry<String, Long> entry : roleCount.entrySet()) {

            String role = entry.getKey();
            int count = entry.getValue().intValue();

            int base = baseCount.getOrDefault(role, count);

            if (count > base) {

                int extra = count - base;

                for (int i = 0; i < extra; i++) {

                    List<Shift> validShifts = shifts.stream()
                            .filter(s -> s.getRequirement().containsKey(role))
                            .toList();

                    if (validShifts.isEmpty()) continue;

                    Shift randomShift = validShifts.get(
                            random.nextInt(validShifts.size())
                    );

                    randomShift.getRequirement().put(
                            role,
                            randomShift.getRequirement().get(role) + 1
                    );
                }
            }
        }
    }

    private void allocateEmployeesFor4Shift(List<Employee> employees, List<Shift> shifts) {

        Set<Employee> used = new HashSet<>();
        Random random = new Random();

        // Anti-clockwise order
        List<Shift> reversed = new ArrayList<>(shifts);
        Collections.reverse(reversed);

        // Normalize shift index (handle 4 → 3)
        Function<Integer, Integer> normalize = s -> (s == 4 ? 3 : s);

        // ===== GROUP BY ROLE =====
        List<Employee> infra = new ArrayList<>(employees.stream()
                .filter(e -> e.getPrimaryRole().equalsIgnoreCase("INFRA"))
                .toList());

        List<Employee> app = new ArrayList<>(employees.stream()
                .filter(e -> e.getPrimaryRole().equalsIgnoreCase("APPLICATION"))
                .toList());

        List<Employee> db = new ArrayList<>(employees.stream()
                .filter(e -> e.getPrimaryRole().equalsIgnoreCase("DB"))
                .toList());

        List<Employee> edi = new ArrayList<>(employees.stream()
                .filter(e -> e.getPrimaryRole().equalsIgnoreCase("EDI"))
                .toList());

        // Shuffle for fairness
        Collections.shuffle(infra);
        Collections.shuffle(app);
        Collections.shuffle(db);
        Collections.shuffle(edi);

        // ===== HELPER =====
        BiPredicate<Employee, Integer> validEmployee = (e, shiftIndex) -> {

            int prev = normalize.apply(e.getPrevLastShift());
            int last = normalize.apply(e.getLastShift());

            // avoid same as last shift
            if (last == shiftIndex) return false;

            // avoid repeating same shift too much
            if (e.getShiftCount() >= 3 && last == shiftIndex) return false;

            return true;
        };

        // ===== EDI =====
        int ediCount = edi.size();

        if (ediCount >= 4) {
            for (int i = 0; i < shifts.size(); i++) {
                Shift s = shifts.get(i);
                Employee e = edi.get(i);
                s.getAssigned().add(e);
                used.add(e);
            }

            for (int i = 4; i < ediCount; i++) {
                Shift s = shifts.get(random.nextInt(shifts.size()));
                s.getRequirement().put("EDI", s.getRequirement().getOrDefault("EDI", 1) + 1);
                s.getAssigned().add(edi.get(i));
                used.add(edi.get(i));
            }
        } else {
            for (int i = 0; i < ediCount; i++) {
                shifts.get(i).getAssigned().add(edi.get(i));
                used.add(edi.get(i));
            }
        }

        // ===== DB =====
        int dbCount = db.size();

        if (dbCount >= 4) {
            for (int i = 0; i < shifts.size(); i++) {
                shifts.get(i).getAssigned().add(db.get(i));
                used.add(db.get(i));
            }

            for (int i = 4; i < dbCount; i++) {
                Shift s = shifts.get(random.nextInt(shifts.size()));
                s.getRequirement().put("DB", s.getRequirement().getOrDefault("DB", 1) + 1);
                s.getAssigned().add(db.get(i));
                used.add(db.get(i));
            }
        } else {
            for (int i = 0; i < dbCount; i++) {
                shifts.get(i).getAssigned().add(db.get(i));
                used.add(db.get(i));
            }
        }

        // ===== INFRA & APPLICATION =====
        Map<Integer, Integer> req = Map.of(
                0, 2,
                1, 1,
                2, 2,
                3, 2
        );

        // INFRA
        int idx = 0;
        for (Shift shift : reversed) {

            int needed = req.getOrDefault(shift.getIndex(), 0);

            for (Employee e : infra) {

                if (needed == 0) break;
                if (used.contains(e)) continue;

                int preferred = e.preferredShiftFor4();
                if (!validEmployee.test(e, shift.getIndex())) continue;

                if (shift.getIndex() == preferred) {

                    long currentCount = shift.getAssigned().stream()
                            .filter(x -> x.getPrimaryRole().equals(e.getPrimaryRole()))
                            .count();

                    int required = shift.getRequirement()
                            .getOrDefault(e.getPrimaryRole(), 0);

                    if (currentCount < required) {
                        shift.getAssigned().add(e);
                        used.add(e);
                        needed--;
                    }
                }
            }
        }

        // APPLICATION
        for (Shift shift : reversed) {

            int needed = req.getOrDefault(shift.getIndex(), 0);

            for (Employee e : app) {

                if (needed == 0) break;
                if (used.contains(e)) continue;

                int preferreda = e.preferredShiftFor4();
                if (!validEmployee.test(e, shift.getIndex())) continue;

                if (shift.getIndex() == preferreda) {
                    // HIGH PRIORITY
                    shift.getAssigned().add(e);
                    used.add(e);
                    needed--;
                }
            }
        }

        // ===== EXTRA INFRA =====
        for (Employee e : infra) {
            if (!used.contains(e)) {

                List<Shift> availableShifts = shifts.stream()
                        .filter(s -> {
                            long count = s.getAssigned().stream()
                                    .filter(emp -> emp.getPrimaryRole().equals("INFRA"))
                                    .count();

                            int requi = s.getRequirement()
                                    .getOrDefault("INFRA", 0);

                            return count < requi;
                        })
                        .toList();

                if (!availableShifts.isEmpty()) {

                    Shift s = availableShifts.get(random.nextInt(availableShifts.size()));
                    s.getAssigned().add(e);
                    used.add(e);

                } else {
                    // OPTIONAL: if all shifts are full → THEN increase requirement
                    Shift s = shifts.get(random.nextInt(shifts.size()));

                    s.getRequirement().put(
                            "INFRA",
                            s.getRequirement().getOrDefault("INFRA", 0) + 1
                    );

                    s.getAssigned().add(e);
                    used.add(e);
                }
            }
        }


// ===== EXTRA APPLICATION =====
        for (Employee e : app) {
            if (!used.contains(e)) {

                List<Shift> availableShifts = shifts.stream()
                        .filter(s -> {
                            long count = s.getAssigned().stream()
                                    .filter(emp -> emp.getPrimaryRole().equals("APPLICATION"))
                                    .count();

                            int requ = s.getRequirement()
                                    .getOrDefault("APPLICATION", 0);

                            return count < requ;
                        })
                        .toList();

                if (!availableShifts.isEmpty()) {

                    Shift s = availableShifts.get(random.nextInt(availableShifts.size()));
                    s.getAssigned().add(e);
                    used.add(e);

                } else {
                    // OPTIONAL fallback
                    Shift s = shifts.get(random.nextInt(shifts.size()));

                    s.getRequirement().put(
                            "APPLICATION",
                            s.getRequirement().getOrDefault("APPLICATION", 0) + 1
                    );

                    s.getAssigned().add(e);
                    used.add(e);
                }
            }
        }

        // ===== CONTROLLED FALLBACK =====
        for (Employee e : employees) {

            if (!used.contains(e)) {

                List<Shift> availableShifts = shifts.stream()
                        .filter(s -> {

                            long count = s.getAssigned().stream()
                                    .filter(emp -> emp.getPrimaryRole().equals(e.getPrimaryRole()))
                                    .count();

                            int require = s.getRequirement()
                                    .getOrDefault(e.getPrimaryRole(), 0);

                            return count < require;
                        })
                        .toList();

                if (!availableShifts.isEmpty()) {

                    Shift s = availableShifts.get(random.nextInt(availableShifts.size()));
                    s.getAssigned().add(e);
                    used.add(e);
                }
            }
        }
    }

    private List<DayRoster> applyWeekendLogic4(
        int month,
        int year,
        List<Shift> shifts
    ) {

        YearMonth yearMonth =
            YearMonth.of(year, month);

        Map<DayOfWeek, List<Integer>> dayMap =
            new LinkedHashMap<>();

        for (DayOfWeek day : DayOfWeek.values()) {

            dayMap.put(
                day,
                new ArrayList<>()
            );
        }

        for (int d = 1;
            d <= yearMonth.lengthOfMonth();
            d++) {

            LocalDate date =
                yearMonth.atDay(d);

            dayMap.get(
                date.getDayOfWeek()
            ).add(d);
        }

        Random random =
            new Random();

        // ===== SHIFT 2 WEEKEND OFF =====

        Set<Employee> weekendOff =
            new HashSet<>();

        for (Shift shift : shifts) {

            if (shift.getIndex() == 2) {

                weekendOff.addAll(
                    shift.getAssigned()
                );
            }
        }

        // ===== SELECT WEEKDAY OFF PEOPLE =====
        // Check: Only select employees who did NOT work weekends in previous month
        // (previousOff1 == "SATURDAY" AND previousOff2 == "SUNDAY" means they didn't work weekends)

        Set<Employee> infraWeekOff =
            new HashSet<>();

        Set<Employee> appWeekOff =
            new HashSet<>();

        for (Shift shift : shifts) {

            if (

                shift.getIndex() == 0

                    ||

                    shift.getIndex() == 1

                    ||

                    shift.getIndex() == 3

            ) {

                // ===== INFRA =====

                List<Employee> infraList =

                    shift.getAssigned()
                        .stream()
                        .filter(e ->

                            e.getPrimaryRole()
                                .equals("INFRA")

                                &&

                                e.getSkillLevel()
                                    .equalsIgnoreCase("LOW")
                                    
                                &&
                                
                                // Check: Did NOT work weekends last month
                                "SATURDAY".equals(e.getPreviousOff1())
                                    &&
                                "SUNDAY".equals(e.getPreviousOff2())

                        )
                        .toList();

                if (!infraList.isEmpty()) {

                    infraWeekOff.add(

                        infraList.get(
                            random.nextInt(
                                infraList.size()
                            )
                        )
                    );
                }

                // ===== APPLICATION =====

                List<Employee> appList =

                    shift.getAssigned()
                        .stream()
                        .filter(e ->

                            e.getPrimaryRole()
                                .equals("APPLICATION")

                                &&

                                e.getSkillLevel()
                                    .equalsIgnoreCase("LOW")
                                    
                                &&
                                
                                // Check: Did NOT work weekends last month
                                "SATURDAY".equals(e.getPreviousOff1())
                                    &&
                                "SUNDAY".equals(e.getPreviousOff2())

                        )
                        .toList();

                if (!appList.isEmpty()) {

                    appWeekOff.add(

                        appList.get(
                            random.nextInt(
                                appList.size()
                            )
                        )
                    );
                }
            }
        }

        List<DayRoster> result =
            new ArrayList<>();

        /*
         * STORE PREVIOUS OFFS
         * BEFORE NEW ASSIGNMENT
         */

        for (Shift shift : shifts) {

            for (Employee emp : shift.getAssigned()) {

                emp.setPreviousOff1(
                    emp.getOff1()
                );

                emp.setPreviousOff2(
                    emp.getOff2()
                );
            }

            employeeRepository.saveAll(
                shift.getAssigned()
            );
        }

        // ===== MAIN LOGIC =====

        for (
            Map.Entry<DayOfWeek, List<Integer>> entry
            : dayMap.entrySet()
        ) {

            DayOfWeek day =
                entry.getKey();

            List<Integer> dates =
                entry.getValue();

            for (Integer date : dates) {

                DayRoster dayRoster =

                    new DayRoster(
                        day.toString(),
                        date,
                        new ArrayList<>()
                    );

                List<Shift> dayShifts =
                    new ArrayList<>();

                for (Shift shift : shifts) {

                    Shift newShift =

                        new Shift(
                            shift.getIndex(),
                            shift.getName()
                        );

                    for (Employee emp : shift.getAssigned()) {

                        boolean isWeekend =

                            day == DayOfWeek.SATURDAY

                                ||

                                day == DayOfWeek.SUNDAY;

                        boolean off = false;

                        // ===== INFRA =====

                        if (

                            (

                                day == DayOfWeek.TUESDAY

                                    ||

                                    day == DayOfWeek.WEDNESDAY

                            )

                                &&

                                infraWeekOff.contains(emp)

                        ) {

                            off = true;

                            emp.setOff1(
                                "TUESDAY"
                            );

                            emp.setOff2(
                                "WEDNESDAY"
                            );
                        }

                        // ===== APPLICATION =====

                        else if (

                            (

                                day == DayOfWeek.THURSDAY

                                    ||

                                    day == DayOfWeek.FRIDAY

                            )

                                &&

                                appWeekOff.contains(emp)

                        ) {

                            off = true;

                            emp.setOff1(
                                "THURSDAY"
                            );

                            emp.setOff2(
                                "FRIDAY"
                            );
                        }

                        // ===== WEEKEND =====

                        else if (isWeekend) {

                            // SHIFT 2 OFF

                            if (
                                weekendOff.contains(emp)
                            ) {

                                off = true;

                                emp.setOff1(
                                    "SATURDAY"
                                );

                                emp.setOff2(
                                    "SUNDAY"
                                );
                            }

                            // SELECTED WORK

                            else if (

                                infraWeekOff.contains(emp)

                                    ||

                                    appWeekOff.contains(emp)

                            ) {

                                off = false;
                            }

                            // OTHERS OFF

                            else {

                                off = true;

                                emp.setOff1(
                                    "SATURDAY"
                                );

                                emp.setOff2(
                                    "SUNDAY"
                                );
                            }
                        }

                        // ===== ASSIGN =====

                        if (off) {

                            Employee offEmp =
                                new Employee();

                            offEmp.setName(
                                emp.getName()
                                    + " (OFF)"
                            );

                            offEmp.setPrimaryRole(
                                emp.getPrimaryRole()
                            );

                            newShift.getAssigned()
                                .add(offEmp);

                        } else {

                            newShift.getAssigned()
                                .add(emp);
                        }
                    }

                    employeeRepository.saveAll(
                        shift.getAssigned()
                    );

                    dayShifts.add(newShift);
                }

                dayRoster.setShifts(
                    dayShifts
                );

                result.add(dayRoster);
            }
        }

        return result;
    }

    public List<DayRoster> generateRoster3(int month, int year, boolean staticAllocation) {

        List<Employee> employees = employeeRepository.findAll();

        List<Shift> shifts = createShifts3();

        adjustRequirementBasedOnEmployeeCount3(employees, shifts);

        if (staticAllocation) {
            // Apply Static Allocation for 3-Shift Mode
            allocateEmployees3Static(employees, shifts);
        } else {
            // Use standard allocation logic
            allocateEmployees3(employees, shifts);
        }

        return generateMonthlyRoster3(month, year, shifts);
    }

    // Backward compatibility - default staticAllocation to false
    public List<DayRoster> generateRoster3(int month, int year) {
        return generateRoster3(month, year, false);
    }



    private List<Shift> createShifts3() {

        List<Shift> shifts = List.of(
            new Shift(0, "6AM - 3PM"),
            new Shift(1, "2PM - 11PM"),
            new Shift(2, "10PM - 7AM")
        );

        // Shift 0 (Morning)
        shifts.get(0).getRequirement().put("INFRA", 3);
        shifts.get(0).getRequirement().put("APPLICATION", 2);
        shifts.get(0).getRequirement().put("DB", 1);
        shifts.get(0).getRequirement().put("EDI", 1);

        // Shift 1 (Afternoon)
        shifts.get(1).getRequirement().put("INFRA", 2);
        shifts.get(1).getRequirement().put("APPLICATION", 3);
        shifts.get(1).getRequirement().put("DB", 1);
        shifts.get(0).getRequirement().put("EDI", 1);

        // Shift 2 (Night)
        shifts.get(2).getRequirement().put("INFRA", 2);
        shifts.get(2).getRequirement().put("APPLICATION", 2);
        shifts.get(2).getRequirement().put("DB", 2);
        shifts.get(0).getRequirement().put("EDI", 1);

        return shifts;
    }
    private void adjustRequirementBasedOnEmployeeCount3(
        List<Employee> employees,
        List<Shift> shifts
    ) {

        Map<String, Long> roleCount = employees.stream()
            .collect(Collectors.groupingBy(
                Employee::getPrimaryRole,
                Collectors.counting()
            ));

        Random random = new Random();

        Map<String, Integer> baseCount = Map.of(
            "INFRA", 7,
            "APPLICATION", 7,
            "DB", 4,
            "EDI", 3   // Slightly reduced since only 3 shifts
        );

        for (Map.Entry<String, Long> entry : roleCount.entrySet()) {

            String role = entry.getKey();
            int count = entry.getValue().intValue();

            int base = baseCount.getOrDefault(role, count);

            if (count > base) {

                int extra = count - base;

                for (int i = 0; i < extra; i++) {

                    List<Shift> validShifts = shifts.stream()
                        .filter(s -> s.getRequirement().containsKey(role))
                        .toList();

                    if (validShifts.isEmpty()) continue;

                    Shift randomShift = validShifts.get(
                        random.nextInt(validShifts.size())
                    );

                    randomShift.getRequirement().put(
                        role,
                        randomShift.getRequirement().get(role) + 1
                    );
                }
            }
        }
    }

    private void allocateEmployees3(List<Employee> employees, List<Shift> shifts) {

        Set<Employee> used = new HashSet<>();
        Random random = new Random();

        // Reverse order (anti-clockwise)
        List<Shift> reversed = new ArrayList<>(shifts);
        Collections.reverse(reversed);

        // ===== GROUP BY ROLE =====
        List<Employee> infra = new ArrayList<>(employees.stream()
            .filter(e -> e.getPrimaryRole().equalsIgnoreCase("INFRA"))
            .toList());

        List<Employee> app = new ArrayList<>(employees.stream()
            .filter(e -> e.getPrimaryRole().equalsIgnoreCase("APPLICATION"))
            .toList());

        List<Employee> db = new ArrayList<>(employees.stream()
            .filter(e -> e.getPrimaryRole().equalsIgnoreCase("DB"))
            .toList());

        List<Employee> edi = new ArrayList<>(employees.stream()
            .filter(e -> e.getPrimaryRole().equalsIgnoreCase("EDI"))
            .toList());

        Collections.shuffle(infra);
        Collections.shuffle(app);
        Collections.shuffle(db);
        Collections.shuffle(edi);

        // ===== VALIDATION =====
        BiPredicate<Employee, Integer> validEmployee = (e, shiftIndex) -> {

            int last = e.getLastShift();
            int prev = e.getPrevLastShift();

            if (last == shiftIndex) return false;
            if (e.getShiftCount() >= 3 && last == shiftIndex) return false;

            return true;
        };

        // =========================================================
        // ====================== EDI ===============================
        // =========================================================

        int ediCount = edi.size();

        if (ediCount == 3) {

            for (Employee e : edi) {
                int preferred = e.preferredShiftFor3();
                shifts.get(preferred).getAssigned().add(e);
                used.add(e);
            }

            // Secondary role support
            for (Employee e : employees) {
                if (!used.contains(e) && e.getSecondaryRoles().contains("EDI")) {

                    for (Shift s : shifts) {
                        long count = s.getAssigned().stream()
                            .filter(emp -> emp.getPrimaryRole().equalsIgnoreCase("EDI"))
                            .count();

                        int required = s.getRequirement().getOrDefault("EDI", 0);

                        if (count < required) {
                            s.getAssigned().add(e);
                            used.add(e);
                            break;
                        }
                    }
                }
            }

        } else if (ediCount > 3) {

            for (Employee e : edi) {

                int preferred = e.preferredShiftFor3();
                Shift shift = shifts.get(preferred);

                long count = shift.getAssigned().stream()
                    .filter(emp -> emp.getPrimaryRole().equalsIgnoreCase("EDI"))
                    .count();

                int required = shift.getRequirement().getOrDefault("EDI", 0);

                if (count < required) {
                    shift.getAssigned().add(e);
                    used.add(e);
                }
            }

            // Fill remaining requirement
            for (Shift shift : shifts) {

                int required = shift.getRequirement().getOrDefault("EDI", 0);

                while (shift.getAssigned().stream()
                    .filter(emp -> emp.getPrimaryRole().equalsIgnoreCase("EDI"))
                    .count() < required) {

                    Optional<Employee> candidate = edi.stream()
                        .filter(e -> !used.contains(e))
                        .findAny();

                    if (candidate.isPresent()) {
                        shift.getAssigned().add(candidate.get());
                        used.add(candidate.get());
                    } else break;
                }
            }

            // Secondary role
            for (Employee e : employees) {
                if (!used.contains(e) && e.getSecondaryRoles().contains("EDI")) {

                    for (Shift s : shifts) {
                        long count = s.getAssigned().stream()
                            .filter(emp -> emp.getPrimaryRole().equalsIgnoreCase("EDI"))
                            .count();

                        int required = s.getRequirement().getOrDefault("EDI", 0);

                        if (count < required) {
                            s.getAssigned().add(e);
                            used.add(e);
                            break;
                        }
                    }
                }
            }
        }

        // Random + fallback for EDI
        for (Employee e : edi) {
            if (!used.contains(e)) {
                Shift s = shifts.get(random.nextInt(shifts.size()));
                s.getAssigned().add(e);
                used.add(e);
            }
        }

        // =========================================================
        // ================= DB / INFRA / APP =======================
        // =========================================================

        Map<Integer, Integer> req = Map.of(
            0, 2,
            1, 2,
            2, 2
        );

        // ===== DB =====
        // ===== DB =====
        for (Employee e : db) {

            if (used.contains(e)) continue;

            int preferred = e.preferredShiftFor3();

            List<Shift> ordered = new ArrayList<>(shifts);

// Sort by least filled FIRST (important)
            ordered.sort(Comparator.comparingInt(s ->
                (int) s.getAssigned().stream()
                    .filter(emp -> emp.getPrimaryRole().equals(e.getPrimaryRole()))
                    .count()
            ));

// Then slightly bias preferred shift
            ordered.sort((a, b) -> {
                if (a.getIndex() == preferred) return -1;
                if (b.getIndex() == preferred) return 1;
                return 0;
            });

            for (Shift shift : ordered) {

                if (!validEmployee.test(e, shift.getIndex())) continue;

                long count = shift.getAssigned().stream()
                    .filter(emp -> emp.getPrimaryRole().equals("DB"))
                    .count();

                int required = shift.getRequirement().getOrDefault("DB", 0);

                if (count < required) {
                    shift.getAssigned().add(e);
                    used.add(e);
                    break;
                }
            }
        }

        // ===== INFRA =====
        for (Employee e : infra) {

            if (used.contains(e)) continue;

            int preferred = e.preferredShiftFor3();

            List<Shift> ordered = new ArrayList<>(shifts);

// Sort by least filled FIRST (important)
            ordered.sort(Comparator.comparingInt(s ->
                (int) s.getAssigned().stream()
                    .filter(emp -> emp.getPrimaryRole().equals(e.getPrimaryRole()))
                    .count()
            ));

// Then slightly bias preferred shift
            ordered.sort((a, b) -> {
                if (a.getIndex() == preferred) return -1;
                if (b.getIndex() == preferred) return 1;
                return 0;
            });
            for (Shift shift : ordered) {

                if (!validEmployee.test(e, shift.getIndex())) continue;

                long count = shift.getAssigned().stream()
                    .filter(emp -> emp.getPrimaryRole().equals("INFRA"))
                    .count();

                int required = shift.getRequirement().getOrDefault("INFRA", 0);

                if (count < required) {
                    shift.getAssigned().add(e);
                    used.add(e);
                    break;
                }
            }
        }
        // ===== APPLICATION =====
        // ===== APPLICATION =====
        for (Employee e : app) {

            if (used.contains(e)) continue;

            int preferred = e.preferredShiftFor3();

            List<Shift> ordered = List.of(
                shifts.get(preferred),
                shifts.get((preferred + 1) % 3),
                shifts.get((preferred + 2) % 3)
            );

            for (Shift shift : ordered) {

                if (!validEmployee.test(e, shift.getIndex())) continue;

                long count = shift.getAssigned().stream()
                    .filter(emp -> emp.getPrimaryRole().equals("APPLICATION"))
                    .count();

                int required = shift.getRequirement().getOrDefault("APPLICATION", 0);

                if (count < required) {
                    shift.getAssigned().add(e);
                    used.add(e);
                    break;
                }
            }
        }
        // =========================================================
        // ================= EXTRA ALLOCATION =======================
        // =========================================================

        List<List<Employee>> roleGroups = List.of(db, infra, app);
        List<String> roles = List.of("DB", "INFRA", "APPLICATION");

        for (int r = 0; r < roleGroups.size(); r++) {

            List<Employee> group = roleGroups.get(r);
            String role = roles.get(r);

            for (Employee e : group) {

                if (!used.contains(e)) {

                    List<Shift> available = shifts.stream()
                        .filter(s -> {
                            long count = s.getAssigned().stream()
                                .filter(emp -> emp.getPrimaryRole().equals(role))
                                .count();

                            int required = s.getRequirement().getOrDefault(role, 0);

                            return count < required;
                        })
                        .toList();

                    if (!available.isEmpty()) {

                        Shift s = available.get(random.nextInt(available.size()));
                        s.getAssigned().add(e);
                        used.add(e);

                    } else {

                        Shift s = shifts.get(random.nextInt(shifts.size()));

                        s.getRequirement().put(
                            role,
                            s.getRequirement().getOrDefault(role, 0) + 1
                        );

                        s.getAssigned().add(e);
                        used.add(e);
                    }
                }
            }
        }

        // =========================================================
        // ================= FINAL FALLBACK =========================
        // =========================================================

        for (Employee e : employees) {

            if (!used.contains(e)) {

                List<Shift> available = shifts.stream()
                    .filter(s -> {

                        long count = s.getAssigned().stream()
                            .filter(emp -> emp.getPrimaryRole().equals(e.getPrimaryRole()))
                            .count();

                        int required = s.getRequirement()
                            .getOrDefault(e.getPrimaryRole(), 0);

                        return count < required;
                    })
                    .toList();

                if (!available.isEmpty()) {

                    Shift s = available.get(random.nextInt(available.size()));
                    s.getAssigned().add(e);
                    used.add(e);
                }
            }
        }
    }

    /**
     * Static Allocation for 3-Shift Mode
     *
     * Simple shift mapping based on employee's lastShift:
     * Backend 0 → Backend 2
     * Backend 1 → Backend 0
     * Backend 2 → Backend 1
     */
    private void allocateEmployees3Static(List<Employee> employees, List<Shift> shifts) {

        System.out.println("🎯 STATIC ALLOCATION MODE - 3 Shift");

        // Mapping: lastShift → newShift (backend values)
        Map<Integer, Integer> shiftMapping = new HashMap<>();
        shiftMapping.put(0, 2);  // Shift 0 → Shift 2
        shiftMapping.put(1, 0);  // Shift 1 → Shift 0
        shiftMapping.put(2, 1);  // Shift 2 → Shift 1

        for (Employee emp : employees) {
            // Get employee's previous shift
            int currentShift = emp.getLastShift();

            // Normalize to 0-2 range (in case of invalid values)
            if (currentShift > 2) {
                currentShift = 2;
            }

            // Apply the shift mapping
            int newShift = shiftMapping.getOrDefault(currentShift, 0);

            // Assign employee to the new shift
            shifts.get(newShift).getAssigned().add(emp);

            // Update shift history for next generation
            emp.setPrevLastShift(emp.getLastShift());
            emp.setLastShift(newShift);

            System.out.println("   📌 " + emp.getName() + ": Shift " + currentShift + " → Shift " + newShift);
        }

        System.out.println("✅ Static Allocation complete - 3 Shift");
        System.out.println("   Shift 0: " + shifts.get(0).getAssigned().size() + " employees");
        System.out.println("   Shift 1: " + shifts.get(1).getAssigned().size() + " employees");
        System.out.println("   Shift 2: " + shifts.get(2).getAssigned().size() + " employees");
    }

    /**
     * Static Allocation for 4-Shift Mode
     *
     * Simple shift mapping based on employee's lastShift:
     * Backend 0 → Backend 3
     * Backend 1 → Backend 0
     * Backend 2 → Backend 1
     * Backend 3 → Backend 2
     */
    private void allocateEmployees4Static(List<Employee> employees, List<Shift> shifts) {

        System.out.println("🎯 STATIC ALLOCATION MODE - 4 Shift");

        // Mapping: lastShift → newShift (backend values)
        Map<Integer, Integer> shiftMapping = new HashMap<>();
        shiftMapping.put(0, 3);  // Shift 0 → Shift 3
        shiftMapping.put(1, 0);  // Shift 1 → Shift 0
        shiftMapping.put(2, 1);  // Shift 2 → Shift 1
        shiftMapping.put(3, 2);  // Shift 3 → Shift 2

        for (Employee emp : employees) {
            // Get employee's previous shift
            int currentShift = emp.getLastShift();

            // Handle shift 5 → treat as backend shift 3
            if (currentShift == 5) {
                currentShift = 3;
            }

            // Normalize to 0-3 range (in case of invalid values)
            if (currentShift > 3) {
                currentShift = 3;
            }

            // Apply the shift mapping
            int newShift = shiftMapping.getOrDefault(currentShift, 0);

            // Assign employee to the new shift
            shifts.get(newShift).getAssigned().add(emp);

            // Update shift history for next generation
            emp.setPrevLastShift(emp.getLastShift());
            emp.setLastShift(newShift);

            System.out.println("   📌 " + emp.getName() + ": Shift " + currentShift + " → Shift " + newShift);
        }

        System.out.println("✅ Static Allocation complete - 4 Shift");
        System.out.println("   Shift 0: " + shifts.get(0).getAssigned().size() + " employees");
        System.out.println("   Shift 1: " + shifts.get(1).getAssigned().size() + " employees");
        System.out.println("   Shift 2: " + shifts.get(2).getAssigned().size() + " employees");
        System.out.println("   Shift 3: " + shifts.get(3).getAssigned().size() + " employees");
    }


    private List<DayRoster> generateMonthlyRoster3(int month, int year, List<Shift> shifts) {

        return applyWeekendLogic3(month, year, shifts);
    }

    private List<DayRoster> applyWeekendLogic3(
        int month,
        int year,
        List<Shift> shifts
    ) {

        YearMonth yearMonth =
            YearMonth.of(year, month);

        Map<DayOfWeek, List<Integer>> dayMap =
            new LinkedHashMap<>();

        for (DayOfWeek day : DayOfWeek.values()) {

            dayMap.put(
                day,
                new ArrayList<>()
            );
        }

        for (int d = 1; d <= yearMonth.lengthOfMonth(); d++) {

            LocalDate date =
                yearMonth.atDay(d);

            dayMap.get(
                date.getDayOfWeek()
            ).add(d);
        }

        /*
         * STORE OLD OFFS
         * BEFORE NEW ROSTER GENERATION
         */

        for (Shift shift : shifts) {

            for (Employee emp : shift.getAssigned()) {

                emp.setPreviousOff1(
                    emp.getOff1()
                );

                emp.setPreviousOff2(
                    emp.getOff2()
                );
            }

            employeeRepository.saveAll(
                shift.getAssigned()
            );
        }

        // ================= PER SHIFT SELECTION =================

        Map<Integer, String[]> infraMap =
            new HashMap<>();

        Map<Integer, String[]> appMap =
            new HashMap<>();

        for (Shift shift : shifts) {

            List<Employee> infraList =
                shift.getAssigned()
                    .stream()
                    .filter(e ->

                        e.getPrimaryRole()
                            .equalsIgnoreCase("INFRA")

                            &&

                            e.getSkillLevel()
                                .equalsIgnoreCase("LOW")
                    )
                    .toList();

            List<Employee> appList =
                shift.getAssigned()
                    .stream()
                    .filter(e ->

                        e.getPrimaryRole()
                            .equalsIgnoreCase("APPLICATION")

                            &&

                            e.getSkillLevel()
                                .equalsIgnoreCase("LOW")
                    )
                    .toList();

            String infra1 =
                infraList.size() > 0
                    ? infraList.get(0).getName()
                    : null;

            String infra2 =
                infraList.size() > 1
                    ? infraList.get(1).getName()
                    : null;

            String app1 =
                appList.size() > 0
                    ? appList.get(0).getName()
                    : null;

            String app2 =
                appList.size() > 1
                    ? appList.get(1).getName()
                    : null;

            infraMap.put(
                shift.getIndex(),
                new String[]{
                    infra1,
                    infra2
                }
            );

            appMap.put(
                shift.getIndex(),
                new String[]{
                    app1,
                    app2
                }
            );
        }

        // ================= MAIN LOGIC =================

        List<DayRoster> result =
            new ArrayList<>();

        for (
            Map.Entry<DayOfWeek, List<Integer>> entry
            : dayMap.entrySet()
        ) {

            DayOfWeek day =
                entry.getKey();

            List<Integer> dates =
                entry.getValue();

            for (Integer date : dates) {

                DayRoster dayRoster =
                    new DayRoster(
                        day.toString(),
                        date,
                        new ArrayList<>()
                    );

                List<Shift> dayShifts =
                    new ArrayList<>();

                for (Shift shift : shifts) {

                    Shift newShift =
                        new Shift(
                            shift.getIndex(),
                            shift.getName()
                        );

                    String[] infra =
                        infraMap.get(
                            shift.getIndex()
                        );

                    String[] app =
                        appMap.get(
                            shift.getIndex()
                        );

                    String infra1 = infra[0];
                    String infra2 = infra[1];

                    String app1 = app[0];
                    String app2 = app[1];

                    for (Employee emp : shift.getAssigned()) {

                        String name =
                            emp.getName();

                        boolean off = false;

                        boolean isWeekend =

                            day == DayOfWeek.SATURDAY

                                ||

                                day == DayOfWeek.SUNDAY;

                        // ===== INFRA =====

                        if (

                            infra1 != null

                                &&

                                name.equals(infra1)

                                &&

                                (

                                    day == DayOfWeek.MONDAY

                                        ||

                                        day == DayOfWeek.TUESDAY
                                )
                        ) {

                            off = true;

                            emp.setOff1(
                                "MONDAY"
                            );

                            emp.setOff2(
                                "TUESDAY"
                            );
                        }

                        else if (

                            infra2 != null

                                &&

                                name.equals(infra2)

                                &&

                                (

                                    day == DayOfWeek.WEDNESDAY

                                        ||

                                        day == DayOfWeek.THURSDAY
                                )
                        ) {

                            off = true;

                            emp.setOff1(
                                "WEDNESDAY"
                            );

                            emp.setOff2(
                                "THURSDAY"
                            );
                        }

                        // ===== APPLICATION =====

                        else if (

                            app1 != null

                                &&

                                name.equals(app1)

                                &&

                                (

                                    day == DayOfWeek.TUESDAY

                                        ||

                                        day == DayOfWeek.WEDNESDAY
                                )
                        ) {

                            off = true;

                            emp.setOff1(
                                "TUESDAY"
                            );

                            emp.setOff2(
                                "WEDNESDAY"
                            );
                        }

                        else if (

                            app2 != null

                                &&

                                name.equals(app2)

                                &&

                                (

                                    day == DayOfWeek.THURSDAY

                                        ||

                                        day == DayOfWeek.FRIDAY
                                )
                        ) {

                            off = true;

                            emp.setOff1(
                                "THURSDAY"
                            );

                            emp.setOff2(
                                "FRIDAY"
                            );
                        }

                        // ===== WEEKEND =====

                        if (isWeekend) {

                            boolean isSelected =

                                (

                                    infra1 != null

                                        &&

                                        name.equals(infra1)

                                )

                                    ||

                                    (

                                        infra2 != null

                                            &&

                                            name.equals(infra2)

                                    )

                                    ||

                                    (

                                        app1 != null

                                            &&

                                            name.equals(app1)

                                    )

                                    ||

                                    (

                                        app2 != null

                                            &&

                                            name.equals(app2)

                                    );

                            if (isSelected) {

                                off = false;
                            }

                            else {

                                off = true;

                                emp.setOff1(
                                    "SATURDAY"
                                );

                                emp.setOff2(
                                    "SUNDAY"
                                );
                            }
                        }

                        // ===== ASSIGN =====

                        if (off) {

                            Employee offEmp =
                                new Employee();

                            offEmp.setName(
                                emp.getName()
                                    + " (OFF)"
                            );

                            offEmp.setPrimaryRole(
                                emp.getPrimaryRole()
                            );

                            newShift.getAssigned()
                                .add(offEmp);

                        } else {

                            newShift.getAssigned()
                                .add(emp);
                        }
                    }

                    employeeRepository.saveAll(
                        shift.getAssigned()
                    );

                    dayShifts.add(newShift);
                }

                dayRoster.setShifts(
                    dayShifts
                );

                result.add(dayRoster);
            }
        }

        RosterStorage.setRoster(result);

        return result;
    }

}

