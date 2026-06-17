# INVESTIGATION REPORT - Employee Previous Month Shift Source

## Executive Summary

✅ **INVESTIGATION COMPLETE**

The previous month's employee shift information is stored in the **Employee table** using the field **`lastShift`**.

This field is the **single source of truth** used throughout the codebase for roster generation and should be used as the basis for Static Allocation.

---

## Investigation Findings

### 1. Entity Definition

**Table Name:** `employees`
**File Location:** `C:\Users\karthikesan.e\Work-folder\New Roster\roster-backendd\roster-backend\src\main\java\com\example\roster\model\Employee.java`

**Relevant Fields:**

```java
private int lastShift;        // Line 26 - Current/most recent shift (previous month)
private int prevLastShift;    // Line 28 - Shift before that (two months ago)
```

**Field Types:** Both are `int` (integer)

**Getters/Setters:** Lines 180-184
```java
public int getLastShift() { return lastShift; }
public void setLastShift(int lastShift) { this.lastShift = lastShift; }

public int getPrevLastShift() { return prevLastShift; }
public void setPrevLastShift(int prevLastShift) { this.prevLastShift = prevLastShift; }
```

### 2. What Each Field Represents

| Field | Represents | Data Type | Example | Purpose |
|-------|-----------|-----------|---------|---------|
| `lastShift` | **Previous month's shift** | int (0-4) | 1 | Used for allocation logic, represents employee's last assignment |
| `prevLastShift` | **Two months ago shift** | int (0-4) | 0 | Used to detect if employee was repeated on same shift |
| `off1` | **Current month off day 1** | String | "MONDAY" | Temporary, updated during current roster generation |
| `off2` | **Current month off day 2** | String | "WEDNESDAY" | Temporary, updated during current roster generation |
| `previousOff1` | **Previous month off day 1** | String | "TUESDAY" | Retained for history, set before new generation |
| `previousOff2` | **Previous month off day 2** | String | "THURSDAY" | Retained for history, set before new generation |

---

## Data Flow Through the System

### Single-Month Roste Generation (`RosterService.generateRoster3/4`)

**Timeline:**

```
1. User clicks "Generate Roster" with Static Allocation ON
   ↓
2. RosterService.generateRoster(month, year, shiftMode, staticAllocation=true)
   ↓
3. Load all employees from database:
   Employee.lastShift = [Read from DB] ← Source of previous month shift
   ↓
4. If (staticAllocation == true):
   allocateEmployees3Static() or allocateEmployees4Static()
     - Read: emp.getLastShift()
     - Apply mapping: lastShift → newShift
     - Assign employee to newShift
   ↓
5. applyWeekendLogic3/4() stores previous state (lines 1457-1472):
   emp.setPreviousOff1(emp.getOff1())
   emp.setPreviousOff2(emp.getOff2())
   employeeRepository.saveAll()  // Save to DB
   ↓
6. Generate roster with daily assignments
   ↓
7. Return roster to frontend
```

### N-Month Roster Generation (`NMonthRosterService.generateRostersOnlyForNMonths`)

**Timeline:**

```
1. User clicks "Generate N Months" with months = 3, static Allocation ON
   ↓
   MONTH 1:
   ────────
2. Load employees from DB:
   emp1.lastShift = 0 (from database)
   emp2.lastShift = 1 (from database)
   ↓
3. Temporarily update DB with current state (Line 124-126):
   dbEmp.setLastShift(emp.getLastShift())
   employeeRepository.save(dbEmp)
   ↓
4. Call RosterService.generateRoster(Month1, year, shiftMode, true)
   - Reads lastShift = 0, 1 (just updated)
   - Applies static allocation
   - Final assignments stored
   ↓
5. Extract final shifts from generated roster (Line 168):
   emp1 → final shift = 3
   emp2 → final shift = 0
   ↓
6. Update in-memory state (Line 270-271):
   employeeStateMap.setPrevLastShift(0)  // Previous
   employeeStateMap.setLastShift(3)       // New
   ↓
7. Restore original DB state (Line 159-161):
   dbEmp.setLastShift(0)  // Back to original
   employeeRepository.save(dbEmp)
   ↓
   MONTH 2:
   ────────
8. Temporarily update DB with NEW state from Month 1:
   dbEmp.setLastShift(3)  // From Month 1 final
   employeeRepository.save(dbEmp)
   ↓
9. Call RosterService.generateRoster(Month2, year, shiftMode, true)
   - Reads lastShift = 3 (from Month 1)
   - Applies static allocation: 3 → 2
   - Final assignments stored
   ↓
10. Extract final shifts: emp1 → 2
   ↓
11. Update in-memory state:
    setPrevLastShift(3)  // From Month 1
    setLastShift(2)      // New for Month 2
    ↓
12. Restore original DB state
    ↓
    MONTH 3:
    ────────
13. Temporarily update DB with Month 2 state:
    dbEmp.setLastShift(2)
    ↓
14. Call RosterService.generateRoster(Month3, year, shiftMode, true)
    - Reads lastShift = 2 (from Month 2)
    - Applies static allocation: 2 → 1
    ↓
15. All 3 months generated with proper history carry-forward
```

---

## Service Methods That Use Shift History

### 1. RosterService - Allocation Logic

**File:** `RosterService.java`

**Methods:**
- `preferredShift()` (Line 59)
  - Uses `lastShift` and `prevLastShift` to determine preferred next shift
  
- `preferredShiftFor3()` (Line 122)
  - For 3-Shift mode
  - Reads: `(lastShift >= totalShifts) ? 2 : lastShift`
  
- `preferredShiftFor4()` (Line 94)
  - For 4-Shift mode
  - Reads: `(lastShift == 4) ? 3 : lastShift`

- `allocateEmployees3()` (Line ~1700)
  - Uses `lastShift` from employee
  - Standard allocation logic

- `allocateEmployees3Static()` (Line 2144)
  - **Uses `lastShift` as the basis for static allocation**
  - Map: lastShift → newShift
  - Source: `int currentShift = emp.getLastShift();`

- `allocateEmployees4Static()` (Line 2191)
  - **Uses `lastShift` as the basis for static allocation**
  - Map: lastShift → newShift
  - Special handling: if (lastShift == 5) treat as 3
  - Source: `int currentShift = emp.getLastShift();`

### 2. NMonthRosterService - History Management

**File:** `NMonthRosterService.java`

**Critical Methods:**

- `generateRostersOnlyForNMonths()` (Line 51)
  - **Lines 70-89:** Load employee state from DB
    ```java
    Employee empCopy = new Employee(..., emp.getLastShift(), emp.getPrevLastShift(), ...);
    ```
  - **Lines 124-126:** Update DB for current month generation
    ```java
    dbEmp.setLastShift(emp.getLastShift());
    employeeRepository.save(dbEmp);
    ```
  - **Lines 159-161:** Restore original DB state
    ```java
    dbEmp.setLastShift(entry.getValue()[0]);
    employeeRepository.save(dbEmp);
    ```

- `updateEmployeeShiftHistoryInMemory()` (Line 261)
  - Updates in-memory state between months
  - **Lines 270-271:**
    ```java
    emp.setPrevLastShift(emp.getLastShift());  // Shift → previous
    emp.setLastShift(finalShift);               // New shift → current
    ```

- `extractFinalShiftPerEmployee()` (Line 356)
  - Extracts final shift assignments from generated roster
  - Used for next month's input

---

## Database Storage

**Database Table:** `employees`

**Query to see shift history:**
```sql
SELECT 
  id,
  name,
  last_shift,        -- Employee's previous month shift (BASIS FOR STATIC ALLOCATION)
  prev_last_shift,   -- Two months ago shift
  off1,              -- Current month off1
  off2,              -- Current month off2
  previous_off1,     -- Previous month off1
  previous_off2      -- Previous month off2
FROM employees
ORDER BY name;
```

**Example Data:**
```
| ID | Name     | last_shift | prev_last_shift | off1      | off2      | previous_off1 | previous_off2 |
|----|----------|------------|-----------------|-----------|-----------|---------------|---------------|
| 1  | Employee A | 1        | 0              | TUESDAY   | WEDNESDAY | MONDAY        | FRIDAY        |
| 2  | Employee B | 3        | 2              | SATURDAY  | SUNDAY    | THURSDAY      | FRIDAY        |
```

---

## Where Static Allocation MUST Read From

### Source of Truth: `Employee.lastShift`

**Why this field?**

1. **Already in use:** Every existing allocation method reads this field
2. **Automatic carry-forward:** N-month generation automatically updates this between months
3. **Persistent:** Saved to database and retrieved on next generation
4. **Reliable:** Used by preferredShift() methods for existing allocation logic
5. **Consistent:** Same value used for all allocation decisions

### Usage Pattern in Static Allocation

```java
// Static Allocation for 4-Shift Mode
for (Employee emp : employees) {
    int currentShift = emp.getLastShift();  // ← READ FROM HERE
    
    if (currentShift == 5) currentShift = 3;
    
    int newShift = shiftMapping.get(currentShift);
    
    shifts.get(newShift).getAssigned().add(emp);
    emp.setLastShift(newShift);
}
```

---

## Verification Checklist

- [x] **Identified Field:** `lastShift` in Employee table
- [x] **Confirmed Data Type:** int (0-4, or 5 for special cases)
- [x] **Verified Location:** Employee.java lines 26, 180-181
- [x] **Confirmed Usage:** Used by preferredShift() methods
- [x] **Traced Flow:** RosterService → N-Month logic → database
- [x] **Verified Persistence:** Saved via employeeRepository.save()
- [x] **Confirmed Carry-Forward:** Automatic in NMonthRosterService
- [x] **Identified as Source:** Single source of truth for allocation

---

## Recommendation for Static Allocation Implementation

### Use This Source:
```
Employee.lastShift
```

### Read It Like This:
```java
int previousMonthShift = emp.getLastShift();
```

### Apply Mapping Like This:
```java
// For 3-Shift Mode
Map<Integer, Integer> mapping3 = {0→2, 1→0, 2→1};
int newShift = mapping3.get(previousMonthShift);

// For 4-Shift Mode
Map<Integer, Integer> mapping4 = {0→3, 1→0, 2→1, 3→2};
int newShift = mapping4.get(previousMonthShift);
```

### Update History Like This:
```java
emp.setPrevLastShift(emp.getLastShift());  // Save current as "previous"
emp.setLastShift(newShift);                 // Set new as "current"
```

---

## Summary

| Item | Answer |
|------|--------|
| **Which table?** | `employees` |
| **Which field?** | `lastShift` |
| **Data type?** | `int` (0-4, or 5) |
| **What does it represent?** | Employee's previous/last assigned shift |
| **Where is it used?** | preferredShift() methods, allocation logic |
| **How is it maintained?** | Updated after each month's generation |
| **Is it persistent?** | Yes, saved to database |
| **Does it carry forward?** | Yes, automatic in N-month generation |
| **Is it the source of truth?** | Yes, single source used consistently |
| **Should Static Allocation use it?** | **YES - CONFIRMED** |

---

**✅ INVESTIGATION COMPLETE - READY FOR STATIC ALLOCATION IMPLEMENTATION**

The Static Allocation feature should use `Employee.lastShift` as its basis for determining which shift to rotate an employee to.

