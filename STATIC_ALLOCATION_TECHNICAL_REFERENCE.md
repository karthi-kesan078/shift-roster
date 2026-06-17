# Static Allocation Mode - Technical Reference

## Architecture Overview

```
┌──────────────────────────────────────────────────────────────┐
│                      Frontend (React)                         │
├──────────────────────┬──────────────────┬────────────────────┤
│      App.js          │ NMonthRoster...js│   Other Components │
│  [checkbox] ─────────┼─────────────────→│   (no changes)     │
│  staticAllocation    └──────────────────┴────────────────────┘
│         │
│         ↓
│    HTTP POST with
│    staticAllocation flag
│
└──────────────────────────────────────────────────────────────┘
│                         API Layer                             │
├──────────────────────┬──────────────────┬────────────────────┤
│  RosterController    │ NMonthRoster...  │   Other Endpoints  │
│  /roster/generate    │ /generate-n-mo.. │   (no changes)     │
│         ↓            │         ↓        │                    │
│    RosterRequest     │  NMonthRoster... │                    │
│         │            │  Request         │                    │
│         └────────────┴──────────────────┘                    │
│                      ↓
└──────────────────────────────────────────────────────────────┘
│                    Service Layer                              │
├──────────────────────────────────────────────────────────────┤
│                  RosterService                                │
│  generateRoster(month, year, mode, staticFlag)                │
│         ↓                                                      │
│    if (staticFlag && mode == 3)                               │
│         ├─→ generateRoster3 (staticFlag=true)                 │
│         │         ↓                                            │
│         │    allocateEmployees3Static (NEW!)                  │
│         │         ↓                                            │
│         │    StaticAllocationService (NEW!)                   │
│         │         └─→ prepareEmployeeGroups()                 │
│         │         └─→ getStaticRotationMap()                   │
│         │         └─→ getStaticTargetShift()                   │
│         │         ↓                                            │
│         │    assignGroupToShift (NEW!)                        │
│         │         ↓                                            │
│         └─→ applyWeekendLogic3 (existing)                      │
│    else                                                       │
│         ├─→ generateRoster3 (staticFlag=false)                │
│         │   OR generateRoster4/5                              │
│         │         ↓                                            │
│         │    allocateEmployees3 (existing)                    │
│         │         ↓                                            │
│         └─→ applyWeekendLogic3 (existing)                      │
│             OR generateMonthlyRoster (existing)               │
└──────────────────────────────────────────────────────────────┘
│                 Persistence Layer                             │
├──────────────────────────────────────────────────────────────┤
│              EmployeeRepository (unchanged)                   │
│              RosterStorage (unchanged)                        │
└──────────────────────────────────────────────────────────────┘
```

---

## Code Organization

### Files Structure
```
roster-backend/
├── src/main/java/com/example/roster/
│   ├── model/
│   │   ├── RosterRequest.java (MODIFIED)
│   │   ├── NMonthRosterRequest.java (MODIFIED)
│   │   ├── Employee.java (unchanged)
│   │   ├── Shift.java (unchanged)
│   │   └── DayRoster.java (unchanged)
│   ├── service/
│   │   ├── RosterService.java (MODIFIED)
│   │   ├── StaticAllocationService.java (NEW!)
│   │   ├── NMonthRosterService.java (MODIFIED)
│   │   └── EmployeeRepository (unchanged)
│   └── controller/
│       ├── RosterController.java (MODIFIED)
│       └── NMonthRosterController.java (unchanged)

roster-frontend/
├── src/
│   ├── App.js (MODIFIED)
│   ├── NMonthRosterGeneration.js (MODIFIED)
│   ├── RosterView.js (unchanged)
│   ├── Management.js (unchanged)
│   └── ... (other components unchanged)
```

---

## Class Diagrams

### StaticAllocationService
```
┌─────────────────────────────────────────────┐
│  StaticAllocationService                    │
├─────────────────────────────────────────────┤
│ - Random random                             │
├─────────────────────────────────────────────┤
│ + prepareEmployeeGroups() : Map<Int, List> │
│ + getStaticRotationMap() : Map<Int, Int>   │
│ + getStaticTargetShift(shift) : int        │
└─────────────────────────────────────────────┘
```

### Modified RosterService Methods
```
RosterService
├── generateRoster(int, int, int, boolean) ← OVERLOADED
│   └── calls generateRoster3(int, int, boolean)
├── generateRoster(int, int, int) ← BACKWARD COMPAT
│   └── calls generateRoster(int, int, int, false)
├── generateRoster3(int, int, boolean) ← OVERLOADED
│   ├── if (staticAllocation)
│   │   └── allocateEmployees3Static()
│   └── else
│       └── allocateEmployees3()
├── generateRoster3(int, int) ← BACKWARD COMPAT
│   └── calls generateRoster3(int, int, false)
├── allocateEmployees3Static() ← NEW METHOD
│   ├── Calls StaticAllocationService.prepareEmployeeGroups()
│   └── Calls assignGroupToShift() for each group
└── assignGroupToShift() ← NEW METHOD
    └── Updates shift and history for each employee
```

---

## Data Flow Examples

### Example 1: Single Month Static Allocation

```
User Input:
  ├─ Month: 7 (July)
  ├─ Year: 2026
  ├─ Shift Mode: 3
  └─ Static Allocation: true
         ↓
   RosterController.generateRoster()
         ↓
   RosterService.generateRoster(7, 2026, 3, true)
         ↓
   RosterService.generateRoster3(7, 2026, true)
         ↓
   1. Load all employees from DB
   2. Create 3 empty shifts
   3. Adjust requirements based on employee count
   4. Call allocateEmployees3Static()
         ├─ Create StaticAllocationService
         ├─ Call prepareEmployeeGroups(employees)
         │  ├─ For each employee:
         │  │  ├─ If lastShift > 2: random to 0/1/2
         │  │  └─ Add to groupsByShift[shift]
         │  └─ Return Map<Int, List<Employee>>
         ├─ Call assignGroupToShift() 3 times:
         │  ├─ assignGroupToShift(group[1], shift0, 0)
         │  ├─ assignGroupToShift(group[2], shift1, 1)
         │  └─ assignGroupToShift(group[0], shift2, 2)
         └─ Return
   5. Call generateMonthlyRoster3() (same as always)
         ├─ Call applyWeekendLogic3()
         │  ├─ Select LOW skill employees for weekend work
         │  ├─ Generate day rosters for each day
         │  └─ Return List<DayRoster>
   6. Return final roster
         ↓
   RosterStorage.setRoster(roster)
         ↓
   Return to Frontend
         ↓
   Display roster for review/editing
```

### Example 2: N-Month Static Allocation

```
User Input:
  ├─ Start Month: 7 (July), Year: 2026
  ├─ Num Months: 3
  ├─ Shift Mode: 3
  └─ Static Allocation: true
         ↓
   NMonthRosterController.generateRostersOnly()
         ↓
   NMonthRosterService.generateRostersOnlyForNMonths()
         ↓
   Load all employees → empStateMap
         ↓
   For month = 1 to 3:
     ├─ (Month 1: July)
     │  ├─ Use empStateMap with initial lastShift values
     │  ├─ Update DB with empStateMap values
     │  ├─ Call RosterService.generateRoster(7, 2026, 3, true)
     │  │  └─ [Same as Example 1 above]
     │  ├─ Extract final shifts from generated roster
     │  ├─ Update empStateMap.lastShift = generated final shift
     │  └─ Update empStateMap.prevLastShift = old lastShift
     │
     ├─ (Month 2: August)
     │  ├─ Use empStateMap with July's final shifts
     │  ├─ Update DB with empStateMap values
     │  ├─ Call RosterService.generateRoster(8, 2026, 3, true)
     │  │  └─ [Static allocation uses July's final shifts]
     │  ├─ Extract final shifts from generated roster
     │  ├─ Update empStateMap.lastShift = generated final shift
     │  └─ Update empStateMap.prevLastShift = July final shift
     │
     └─ (Month 3: September) - [same pattern]
         ↓
   Restore original DB employee history
         ↓
   Return List<GeneratedNMonthData> with all 3 months
         ↓
   Display for review
         ↓
   When user clicks "Save Rosters":
     ├─ Update all 3 months in DB
     └─ Update employee final shift history
```

---

## Method Signatures

### StaticAllocationService.java

```java
// Prepares employee groups with randomization for shifts > 2
public Map<Integer, List<Employee>> prepareEmployeeGroups(
    List<Employee> employees
)
// Returns: Map<Int, List<Employee>>
//   - Key: 0, 1, or 2 (normalized shift)
//   - Value: List of employees in that shift (after randomization)

// Returns the rotation mapping
public Map<Integer, Integer> getStaticRotationMap()
// Returns: Map<Int, Int>
//   - 0 → 2
//   - 1 → 0
//   - 2 → 1

// Gets the target shift for a single employee
public int getStaticTargetShift(int currentShift)
// Returns: 0, 1, or 2 (the rotated shift)
```

### RosterService.java (Modified)

```java
// Main entry point with static allocation support
public List<DayRoster> generateRoster(
    int month, 
    int year, 
    int shiftMode, 
    boolean staticAllocation
)

// Backward compatible (calls above with false)
public List<DayRoster> generateRoster(
    int month, 
    int year, 
    int shiftMode
)

// 3-Shift generation with static allocation support
public List<DayRoster> generateRoster3(
    int month, 
    int year, 
    boolean staticAllocation
)

// Backward compatible
public List<DayRoster> generateRoster3(
    int month, 
    int year
)

// Private: Implements Static Allocation logic
private void allocateEmployees3Static(
    List<Employee> employees, 
    List<Shift> shifts
)

// Private: Assigns an employee group to a shift
private void assignGroupToShift(
    List<Employee> employees, 
    Shift targetShift, 
    int targetShiftIndex
)
```

---

## Key Implementation Details

### 1. Shift Localization

**Backend View:** Shifts are 0, 1, 2 internally
**User View:** Shifts are 1, 2, 3 in UI

The mapping is handled by RosterView and other UI components (not affected by Static Allocation).

### 2. Shift > 2 Handling

```java
// In StaticAllocationService.prepareEmployeeGroups():
if (lastShift > 2) {
    normalizedShift = random.nextInt(3);  // 0, 1, or 2
} else {
    normalizedShift = Math.max(0, lastShift);  // Keep as-is
}
```

### 3. Group Rotation Mapping

```java
// Rotation happens in allocateEmployees3Static():
// Group from shift 1 (indices [1]) → Shift 0 (shifts.get(0))
assignGroupToShift(groupsByShift.get(1), shifts.get(0), 0);

// Group from shift 2 (indices [2]) → Shift 1 (shifts.get(1))
assignGroupToShift(groupsByShift.get(2), shifts.get(1), 1);

// Group from shift 0 (indices [0]) → Shift 2 (shifts.get(2))
assignGroupToShift(groupsByShift.get(0), shifts.get(2), 2);
```

### 4. History Tracking

```java
// In assignGroupToShift():
for (Employee emp : employees) {
    targetShift.getAssigned().add(emp);
    
    // Update history for next month's generation
    emp.setPrevLastShift(emp.getLastShift());
    emp.setLastShift(targetShiftIndex);
}
```

---

## Extension Points

### To Add Static Allocation for 4-Shift Mode

1. **Create** `generateRoster4(int month, int year, boolean staticAllocation)`
2. **Create** `allocateEmployees4Static()` method
3. **Update** `generateRoster()` to check for 4-shift mode:
   ```java
   } else if(shiftMode == 4) {
       return generateRoster4(month, year, staticAllocation);
   ```
4. **Update** StaticAllocationService rotation map for 4 shifts:
   ```java
   // Example: 0→1, 1→2, 2→3, 3→0
   rotationMap.put(0, 1);
   rotationMap.put(1, 2);
   rotationMap.put(2, 3);
   rotationMap.put(3, 0);
   ```

### To Add Different Rotation Pattern

**Option 1: Modify StaticAllocationService**
```java
public Map<Integer, Integer> getStaticRotationMap(int shiftMode) {
    if (shiftMode == 3) {
        // Current: 0→2, 1→0, 2→1
        ...
    } else if (shiftMode == 4) {
        // New pattern for 4 shifts
        ...
    }
}
```

**Option 2: Create Separate Service for Each Pattern**
```java
StaticAllocationService3Shift
StaticAllocationService4Shift
StaticAllocationServiceCustom
```

### To Customize Randomization

**In StaticAllocationService.prepareEmployeeGroups():**
```java
// Change from uniform random to weighted distribution
if (lastShift > 2) {
    // Example: Prefer shift 0 (40%), then 1 (35%), then 2 (25%)
    double rand = Math.random();
    if (rand < 0.4) normalizedShift = 0;
    else if (rand < 0.75) normalizedShift = 1;
    else normalizedShift = 2;
}
```

---

## Testing Checklist

### Unit Testing Candidates
- [ ] `StaticAllocationService.prepareEmployeeGroups()` - Verify grouping logic
- [ ] `StaticAllocationService.getStaticRotationMap()` - Verify rotation map
- [ ] `RosterService.generateRoster3(true)` - Verify static allocation flow
- [ ] `assignGroupToShift()` - Verify history tracking updates

### Integration Testing Candidates
- [ ] Full single-month generation with staticAllocation=true
- [ ] Full N-month generation with carry-forward
- [ ] Shift > 2 normalization and rotation
- [ ] Backward compatibility with staticAllocation=false
- [ ] 4-Shift and 5-Shift modes unaffected

### End-to-End Testing Candidates
- [ ] UI checkbox visibility and functionality
- [ ] API request includes staticAllocation field
- [ ] Generated rosters display correctly
- [ ] Save functionality works
- [ ] N-month tabs show different rotations

---

## Performance Considerations

### Time Complexity
- **prepareEmployeeGroups()**: O(n) where n = number of employees
- **assignGroupToShift()**: O(m) where m = employees in group
- **Total Static Allocation**: O(n) for all group assignments
- **Comparison**: Same as standard allocation O(n)

### Space Complexity
- **groupsByShift map**: O(n) for storing all employees
- **Temporary lists**: O(n) for processing
- **Comparison**: Same as standard allocation O(n)

### Optimization Tips
1. If dealing with 10,000+ employees, consider batch processing
2. Current Random() is fine for roster size (typically < 500 employees)
3. Database queries are the bottleneck, not allocation logic

---

## Debugging

### Enable Debug Logging

Add to StaticAllocationService:
```java
// System.out.println already included
System.out.println("🎯 STATIC ALLOCATION MODE - 3 Shift");
System.out.println("   📌 Employee " + emp.getName() + 
                   ": Shift " + lastShift + " → Shift " + normalizedShift);
```

### View in Browser Console
```javascript
// F12 → Console tab
// Filter: "STATIC ALLOCATION"
// Shows rotation details for debugging
```

### Check Employee History
```sql
SELECT id, name, lastShift, prevLastShift 
FROM employee 
WHERE id = ?;
```

---

## Versioning

**Feature Version:** 1.0
**Release Date:** June 12, 2026
**Status:** Production Ready

### Future Enhancements
- [ ] 4-Shift Static Allocation support
- [ ] 5-Shift Static Allocation support
- [ ] Custom rotation patterns
- [ ] Weighted randomization options
- [ ] Rotation history audit trail
- [ ] Configurable rotation direction (clockwise/counter-clockwise)

---

## Related Documentation

- `STATIC_ALLOCATION_IMPLEMENTATION.md` - Complete implementation details
- `STATIC_ALLOCATION_QUICK_START.md` - User guide for testing
- Code comments in source files - Inline documentation

---

## Backward Compatibility Matrix

| Method | Before | After | Breaking? |
|--------|--------|-------|-----------|
| RosterService.generateRoster(int, int, int) | Exists | Still works | No |
| RosterRequest | No staticAllocation | Has field | No - default false |
| allocateEmployees3() | Used | Still used when flag=false | No |
| allocateEmployees3Static() | Doesn't exist | New method | No - new feature |

All existing code continues to work. Static Allocation is purely additive.

---

## Emergency Rollback

If issues arise:

1. **Immediate**: Keep static allocation OFF (unchecked)
2. **Short-term**: Remove StaticAllocationService.java
3. **Short-term**: Revert RosterService.java changes
4. **Verification**: Standard allocation works as before
5. **Root cause**: Debug specific issue

No database changes required - fully reversible.

