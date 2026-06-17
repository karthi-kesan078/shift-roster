# Weekend On-Call Fix - Testing Guide

## Testing Overview

This guide provides step-by-step instructions to verify the Weekend On-Call rotation fix works correctly across all scenarios.

---

## Pre-Testing Setup

### Build Verification

1. Clean and build the project:
```bash
cd C:\Users\karthikesan.e\Work-folder\New Roster\roster-backendd\roster-backend
.\gradlew clean build -x test
```

Expected Output: `BUILD SUCCESSFUL`

2. Start the backend server:
```bash
.\gradlew bootRun
```

Server should be running on: `http://localhost:8080`

3. Start the frontend (in separate terminal):
```bash
cd C:\Users\karthikesan.e\Work-folder\New Roster\roster-frontendd\roster-frontend
npm start
```

Frontend should be running on: `http://localhost:3000`

---

## Test Scenario 1: Different Teams (3-Shift Mode)

### Objective
Verify that Saturday and Sunday teams rotate independently with fair distribution.

### Setup
1. Navigate to: `http://localhost:3000`
2. Go to Roster Generation > Single Month
3. Select:
   - Month: June 2026
   - Year: 2026
   - Shift Mode: 3-Shift
   - Static Allocation: OFF

### Generate Roster
1. Click "Generate Roster"
2. Select Saturday Team: DB
3. Select Sunday Team: INFRA
4. Click "Generate Weekend On-Call"

### Expected Results

**Saturdays** (DB employees should rotate):
- Week 1 (June 1): DB1
- Week 2 (June 8): DB2
- Week 3 (June 15): DB3
- Week 4 (June 22): DB4 (or DB1 if only 4 eligible)
- Week 5 (June 29): DB1 (cycles back)

**Sundays** (INFRA employees should rotate independently):
- Week 1 (June 2): INF1
- Week 2 (June 9): INF2
- Week 3 (June 16): INF3
- Week 4 (June 23): INF4
- Week 5 (June 30): INF5 or INF1 (cycles)

### Verification
- [ ] DB employees cycle through all available employees
- [ ] INFRA employees cycle through all available employees
- [ ] Saturday and Sunday rotations are independent
- [ ] No employee repeated before all others assigned
- [ ] Rotation wraps around smoothly

---

## Test Scenario 2: Same Teams (3-Shift Mode)

### Objective
Verify that when Team A = Team B, same employee is not assigned to both roles on same weekend.

### Setup
1. Navigate to: `http://localhost:3000`
2. Go to Roster Generation > Single Month
3. Select:
   - Month: June 2026
   - Year: 2026
   - Shift Mode: 3-Shift
   - Static Allocation: OFF

### Generate Roster
1. Click "Generate Roster"
2. Select Saturday Team: DB
3. Select Sunday Team: DB (same as Saturday)
4. Click "Generate Weekend On-Call"

### Expected Results

**No Weekend** (Same employee assigned to both):
- Week 1: Saturday = DB1, Sunday = DB2 (different employees)
- Week 2: Saturday = DB3, Sunday = DB4
- Week 3: Saturday = DB1, Sunday = DB2 (cycle restarts, still different)

### Verification
- [ ] Saturday and Sunday always have different employees on same weekend
- [ ] Fair distribution across all employees
- [ ] No employee assigned to both roles same weekend
- [ ] Rotation pattern is predictable and repeats correctly

---

## Test Scenario 3: Static Allocation Mode (4-Shift)

### Objective
Verify Weekend On-Call works identically with Static Allocation enabled.

### Setup
1. Navigate to: `http://localhost:3000`
2. Go to Roster Generation > Single Month
3. Select:
   - Month: June 2026
   - Year: 2026
   - Shift Mode: 4-Shift
   - Static Allocation: ON (checked)

### Generate Roster
1. Click "Generate Roster"
2. Select Saturday Team: INFRA
3. Select Sunday Team: APPLICATION
4. Click "Generate Weekend On-Call"

### Expected Results

**Saturdays** (INFRA employees):
- All eligible INFRA employees assigned in rotation

**Sundays** (APPLICATION employees):
- All eligible APPLICATION employees assigned in rotation

### Verification
- [ ] Static allocation roster generated successfully
- [ ] Weekend On-Call assignment works with static roster
- [ ] Employees marked as OFF are correctly identified
- [ ] Rotation is fair and complete

---

## Test Scenario 4: N-Month Generation (Multiple Months)

### Objective
Verify Weekend On-Call works correctly for each month in N-month generation.

### Setup
1. Navigate to: `http://localhost:3000`
2. Go to Roster Generation > N-Month Roster
3. Select:
   - Start Month: June
   - Start Year: 2026
   - Number of Months: 3
   - Shift Mode: 3-Shift
   - Static Allocation: OFF

### Generate Rosters
1. Click "Generate Rosters"
2. Select Saturday Team: DB
3. Select Sunday Team: INFRA
4. Click "Generate Weekend On-Call" for each month

### Expected Results

**June 2026 Weekend On-Call**:
- Weeks: 1(1-2), 2(8-9), 3(15-16), 4(22-23), 5(29-30)
- Saturday rotates through DB employees
- Sunday rotates through INFRA employees

**July 2026 Weekend On-Call**:
- Weeks: 1(6-7), 2(13-14), 3(20-21), 4(27-28)
- Saturday rotates through DB employees (fresh rotation for July)
- Sunday rotates through INFRA employees (fresh rotation for July)

**August 2026 Weekend On-Call**:
- Weeks: 1(3-4), 2(10-11), 3(17-18), 4(24-25), 5(31-1)
- Saturday rotates through DB employees (fresh rotation for August)
- Sunday rotates through INFRA employees (fresh rotation for August)

### Verification
- [ ] All 3 months generated successfully
- [ ] Each month has independent rotation
- [ ] No cross-month employee carrying over
- [ ] All eligible employees per month assigned
- [ ] Fair distribution in each month

---

## Test Scenario 5: Low Employee Count

### Objective
Verify behavior when there are fewer eligible employees than weekends.

### Setup
1. Generate roster with few employees OFF
2. Select Weekend On-Call options
3. Expected: Employees cycle multiple times

### Example
- DB OFF employees: [DB1, DB2]
- Weekends: 5
- Expected Saturday: [DB1, DB2, DB1, DB2, DB1]

### Verification
- [ ] Rotation cycles correctly
- [ ] No gaps in assignments
- [ ] All weekends covered

---

## Test Scenario 6: Single Employee Rotation

### Objective
Verify behavior when only one employee is eligible for a team.

### Setup
1. Generate roster with single employee OFF
2. Select Weekend On-Call options
3. Expected: Same employee assigned all weekends

### Example
- INFRA OFF employees: [INF1]
- Weekends: 4
- Expected Saturday: [INF1, INF1, INF1, INF1]

### Verification
- [ ] Single employee assigned consistently
- [ ] No "No Employee" when employee available
- [ ] Rotation works with n=1

---

## Test Scenario 7: Boundary Sundays

### Objective
Verify correct handling of Sundays at month boundaries.

### Setup
1. Select month that starts on weekend (e.g., June starts on Saturday)
2. Generate roster
3. Apply Weekend On-Call

### Verification
- [ ] Boundary dates handled correctly
- [ ] Pairing logic works for edge dates
- [ ] No dates skipped or duplicated

---

## Test Scenario 8: Empty Eligible Pools

### Objective
Verify graceful handling when no employees are OFF for a team.

### Setup
1. Manually create scenario where team has no OFF employees
2. Apply Weekend On-Call

### Expected Results
- Saturday/Sunday Employees: ["No Employee", "No Employee", ...]

### Verification
- [ ] Returns "No Employee" gracefully
- [ ] No null pointer errors
- [ ] Allocation completes successfully

---

## Automated Verification Script

Create a test file to programmatically verify the logic:

```java
@Test
public void testDifferentTeamsRotation() {
    // Create mock roster
    List<DayRoster> roster = createMockRoster();
    
    // Generate on-call
    Map<String, Object> result = service.generateOnCall(roster, "DB", "INFRA");
    
    // Verify results
    List<String> satEmployees = (List<String>) result.get("saturdayEmployees");
    List<String> sunEmployees = (List<String>) result.get("sundayEmployees");
    
    // Check no repeated assignment before full cycle
    assertTrue(isValidRotation(satEmployees));
    assertTrue(isValidRotation(sunEmployees));
    
    // Check teams are different on same weekend
    for (int i = 0; i < satEmployees.size(); i += 2) {
        assertNotEquals(satEmployees.get(i), sunEmployees.get(i + 1));
    }
}

@Test
public void testSameTeamsNoDuplicates() {
    List<DayRoster> roster = createMockRoster();
    Map<String, Object> result = service.generateOnCall(roster, "DB", "DB");
    
    List<String> satEmployees = (List<String>) result.get("saturdayEmployees");
    List<String> sunEmployees = (List<String>) result.get("sundayEmployees");
    
    // Verify same weekend doesn't have same employee
    for (int i = 0; i < satEmployees.size(); i += 2) {
        assertNotEquals(satEmployees.get(i), sunEmployees.get(i + 1));
    }
}

private boolean isValidRotation(List<String> employees) {
    if (employees.size() < 2) return true;
    
    Set<String> seen = new HashSet<>();
    int assignmentsSinceNew = 0;
    
    for (String emp : employees) {
        if (emp.equals("No Employee")) continue;
        
        if (seen.contains(emp)) {
            // Employee repeated, check if all others were assigned at least once
            return assignmentsSinceNew >= seen.size();
        }
        
        seen.add(emp);
        assignmentsSinceNew = 0;
    }
    
    return true;
}
```

---

## Manual Testing Checklist

### Pre-Generation
- [ ] Backend server running on port 8080
- [ ] Frontend running on port 3000
- [ ] Database contains test employees
- [ ] Test employees have appropriate roles (DB, INFRA, APPLICATION, EDI)

### Single Month Generation
- [ ] Generate 3-shift roster successfully
- [ ] Generate 4-shift roster successfully
- [ ] Generate 5-shift roster successfully
- [ ] Generate with Static Allocation ON
- [ ] Generate with Static Allocation OFF

### Weekend On-Call Generation
- [ ] Select different teams (Saturday ≠ Sunday)
- [ ] Select same teams (Saturday = Sunday)
- [ ] Verify employees marked as OFF in roster
- [ ] Check allocation results display correctly

### Rotation Verification
- [ ] No employee repeated before full cycle (unless forced by count)
- [ ] Fair distribution across all weekends
- [ ] Independent rotation for each team
- [ ] Same-team scenario avoids duplicates same weekend

### N-Month Generation
- [ ] Select 2-month generation
- [ ] Select 3-month generation
- [ ] Select 12-month generation
- [ ] Verify each month has independent rotation
- [ ] Check history carry-forward still works

### Database
- [ ] RosterHistory stores correct allocation data
- [ ] WeekendonCallData table populated correctly
- [ ] Employee shift history updated after generation

---

## Troubleshooting

### Issue: "No Employee" appearing in results

**Possible Causes**:
1. No employees marked as OFF for that team on weekends
2. Team name doesn't match any employee's primary role

**Solution**:
1. Check generated shift roster - verify OFF markers present
2. Verify team names match employee primary roles exactly (case-sensitive)

### Issue: Same employee assigned multiple times consecutively

**Possible Causes**:
1. Only one eligible employee for that team
2. Pool too small for number of weekends

**Solution**:
1. This is expected if employee count < weekend count
2. Verify rotation cycles back correctly

### Issue: Same employee on both Saturday and Sunday same weekend

**Possible Causes**:
1. Only one eligible employee (both teams forced to use same)
2. Bug in same-team offset logic

**Solution**:
1. Check pool sizes in service logs
2. Verify offset logic: `(saturdayIndex) % sundayRotationList.size()`

---

## Performance Testing

### Test Large N-Month Generation

1. Generate 12 months (full year):
   ```
   Start Month: January
   Start Year: 2026
   Number of Months: 12
   ```

2. Measure performance:
   - Roster generation time (should be < 2 seconds per month)
   - On-call generation time (should be < 500ms per month)
   - Total time (should be < 30 seconds)

3. Verify memory usage:
   - No memory leaks
   - Proper cleanup between months
   - Database connections released

---

## Regression Testing

After fix deployment, verify these legacy features still work:

1. **Shift Transition Detection**: Still identifies off-day pattern changes
2. **Pager Duty Assignment**: Time-slot matching still works
3. **Management Auto-Fill**: Statistics still calculated correctly
4. **Public Holiday Processing**: Holiday roster still generated

---

## Acceptance Criteria

The Weekend On-Call fix is considered complete when:

✅ **Functional**:
- Fair round-robin rotation implemented
- No repeated assignments before cycle completion
- Independent team tracking
- Same-team duplicate avoidance

✅ **Compatible**:
- Works with 3-shift mode
- Works with 4-shift mode
- Works with 5-shift mode
- Works with static allocation ON and OFF
- Works with single-month and N-month generation

✅ **Reliable**:
- No null pointer exceptions
- Handles empty pools gracefully
- Processes boundary dates correctly
- Performance acceptable (< 1 second per month)

✅ **Maintainable**:
- Code is clean and simple
- Logic is easy to understand
- No randomization (deterministic)
- Well-documented

---

## Sign-Off

When all tests pass:
- [ ] Developer: Verified all test scenarios
- [ ] QA: Confirmed no regressions
- [ ] System: Tests automated and passing
- [ ] Deployment: Ready for production

**Date**: _______________
**Tested By**: _______________
**Approved By**: _______________

