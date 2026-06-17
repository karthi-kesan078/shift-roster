# Save Rosters 400 Error - Debugging Guide

## Status Update

I have **enhanced the error handling and logging** in both frontend and backend to identify the root cause of the 400 error.

---

## 🔍 Changes Made

### Frontend Enhancements (NMonthRosterGeneration.js)

**Added Detailed Logging**:
```javascript
// Before sending request, logs:
- Number of months
- Complete JSON payload structure
- Month/year/shiftMode for each month
- Roster days count
- Weekend On-Call presence
- Pager Duty entries count
- Public Holidays count

// After receiving response:
- Raw response text
- Parsed response data
- Exposure of actual error message
```

**New Error Display**:
Instead of generic "Failed to save rosters (Status: 400)", now shows:
- Actual error message from backend (e.g., "Month day missing" or "Roster data is null")
- Full response details in browser console

---

### Backend Enhancements

#### 1. GeneratedNMonthData (Data Model)
**Changed from primitive `int` to boxed `Integer`**:
```java
// BEFORE (problematic):
private int month;      // Can't represent missing = -1 or 0?
private int year;
private int shiftMode;

// AFTER (fixed):
private Integer month;  // Can be null, auto-unbox to int when needed
private Integer year;
private Integer shiftMode;
```

**Why This Fix Matters**:
- Primitive `int` defaults to `0`, which might pass JSON deserialization
- When `0` is received and validated, it fails range checks (`month < 1`)
- Boxed `Integer` allows `null` and makes missing values explicit
- Auto-unboxing ensures compatibility with `RosterHistory` (which uses primitive int)

#### 2. NMonthRosterController (API Endpoint)

**Added Comprehensive Validation Logging**:
```java
System.out.println("[SAVE-GENERATED] Validating roster data...");
for (int i = 0; i < generatedMonths.size(); i++) {
    System.out.println("   Month[" + i + "]: Month=" + month.getMonth() + 
                      ", Year=" + year + ", ShiftMode=" + shiftMode +
                      ", Roster=" + days + ", WeekendOnCall=" + ... );
}
```

**Added Specific Null Checks**:
```java
if (month.getMonth() == null) {
    return "Month value is missing for roster at index " + i;
}
if (month.getYear() == null) {
    return "Year value is missing for roster at index " + i;
}
if (month.getShiftMode() == null) {
    return "Shift mode value is missing for roster at index " + i;
}
if (month.getRoster() == null || month.getRoster().isEmpty()) {
    return "Roster data is missing or empty for month " + (i+1);
}
if (month.getWeekendOnCall() == null || month.getWeekendOnCall().isEmpty()) {
    return "Weekend On-Call data is missing for month " + (i+1);
}
if (month.getPagerDuty() == null || month.getPagerDuty().isEmpty()) {
    return "Pager Duty data is missing for month " + (i+1);
}
```

**Changed Error Response Status**:
```java
// BEFORE: Returns 500 (Internal Server Error)
return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(...)

// AFTER: Returns 400 (Bad Request) with detailed message
return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(...)
```

#### 3. NMonthRosterService (Business Logic)

**Added Data Conversion Logging**:
```java
System.out.println("[SERVICE] Converting month data for " + monthData.getMonth());
int month = monthData.getMonth() != null ? monthData.getMonth() : 0;
int year = monthData.getYear() != null ? monthData.getYear() : 0;
int shiftMode = monthData.getShiftMode() != null ? monthData.getShiftMode() : 0;
System.out.println("   Converted values: month=" + month + ", year=" + year + "...");
```

---

## 🧪 How to Test & Debug

### Step 1: Enable Browser Console Logging

1. Open browser DevTools (F12)
2. Go to Console tab
3. Generate N-Month rosters
4. Perform any edits
5. Click "Save Rosters"
6. **Check console OUTPUT before the error**

You should see logs like:
```
💾 Sending save request for 3 months
🔍 Payload Structure:
  Month 0: Month=7, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=31, hasWeekendOnCall=true, hasPagerDuty=true, hasPublicHolidays=true
  Month 1: Month=8, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=31, hasWeekendOnCall=true, hasPagerDuty=true, hasPublicHolidays=true
  Month 2: Month=9, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=30, hasWeekendOnCall=true, hasPagerDuty=true, hasPublicHolidays=true
```

### Step 2: Copy the Full Payload

From the console, find line:
```
📦 Roster data being sent:
```

Copy the JSON and paste it into a JSON validator to check structure

### Step 3: Check Backend Logs

When the error occurs, the backend will log detailed information:
```
💾 [SAVE-GENERATED] Received save request
   Months count: 3
   User Email: user@example.com

🔍 [SAVE-GENERATED] Validating roster data...
   Month[0]: Month=7, Year=2026, ShiftMode=4, Roster=31 days, WeekendOnCall=YES, PagerDuty=31, PublicHolidays=...

❌ [SAVE-GENERATED] Invalid month: 0        <-- THIS LINE shows the actual error
```

### Step 4: Identify Root Cause

Match the error to one of these categories:

**Null/Missing Values**:
```
Month value is missing for roster at index 0
Year value is missing for roster at index 1
Shift mode value is missing for roster at index 2
```
→ **Cause**: Frontend didn't include these fields

**Invalid Ranges**:
```
Invalid month value: 0. Must be between 1 and 12.
Invalid year value: 1999. Must be between 2020 and 2099.
Invalid shift mode: 2. Must be 3, 4, or 5.
```
→ **Cause**: Frontend sent out-of-range values (possibly defaults or wrong data)

**Missing Data Objects**:
```
Roster data is missing or empty for month 1 (7/2026).
Weekend On-Call data is missing for month 2 (8/2026).
Pager Duty data is missing for month 3 (9/2026).
```
→ **Cause**: Frontend didn't include these objects in the save request

---

## 🔧 Common Issues & Fixes

### Issue 1: "Roster data is missing or empty"

**Problem**: Frontend isn't including roster in save request

**Fix**:
```javascript
// Check in frontend console:
console.log("Sending rosters:", generatedMonths);
generatedMonths.forEach((m, i) => {
  console.log(`Month ${i}: has roster? ${!!m.roster}`);
  console.log(`Month ${i}: roster days? ${m.roster ? m.roster.length : 0}`);
});

// Ensure roster is being set properly during generation
// Check Update monthly data when edits made
```

### Issue 2: "Month value is missing or null"

**Problem**: Frontend is sending month as undefined or not mapping properly

**Fix**:
```javascript
// Frontend should verify:
generatedMonths.forEach((m, i) => {
  if (m.month === undefined)  console.log("Month is undefined in", i);
  if (m.year === undefined)   console.log("Year is undefined in", i);
  if (m.shiftMode === undefined) console.log("ShiftMode is undefined in", i);
});
```

### Issue 3: "Weekend On-Call data is missing"

**Problem**: Generated monthly data doesn't include weekendOnCall

**Fix**:
```javascript
// Frontend verification:
generatedMonths.forEach((m, i) => {
  if (!m.weekendOnCall) {
    console.log("Missing weekendOnCall in month", i);
  }
});
```

### Issue 4: "Pager Duty data is missing"

**Problem**: Backend receives empty or null pagerDuty

**Fix**:
```javascript
// Verify pager duty during generation and save
generatedMonths.forEach((m, i) => {
  if (!m.pagerDuty || m.pagerDuty.length === 0) {
    console.log("Missing or empty pagerDuty in month", i);
  }
});
```

---

## 📋 Validation Requirements

Each month in the save request **MUST contain**:

| Field | Type | Required | Range/Rules |
|-------|------|----------|------------|
| month | Integer | YES | 1-12 |
| year | Integer | YES | 2020-2099 |
| shiftMode | Integer | YES | 3, 4, or 5 |
| roster | List<DayRoster> | YES | Minimum 1 day |
| weekendOnCall | Map<String, Object> | YES | Must not be empty |
| pagerDuty | List<Map> | YES | Minimum 1 entry |
| publicHolidays | List<Map> | NO | Can be empty list |

---

## 🎯 Testing Checklist

- [ ] **Log Check**: Open browser console before clicking Save
  - [ ] See `💾 Sending save request` message
  - [ ] See `🔍 Payload Structure` with all 3 months
  - [ ] All months have `hasRoster=true`, `hasWeekendOnCall=true`, `hasPagerDuty=true`

- [ ] **Payload Check**: Copy JSON from console
  - [ ] Contains 3 month objects
  - [ ] Each has: month, year, shiftMode, roster, weekendOnCall, pagerDuty
  - [ ] No null fields (except publicHolidays can be empty)

- [ ] **Backend Check**: Watch backend logs after clicking Save
  - [ ] See `💾 [SAVE-GENERATED] Received save request`
  - [ ] See `🔍 [SAVE-GENERATED] Validating roster data...`
  - [ ] See validation details for each month
  - [ ] Should see `✅ [SAVE-GENERATED] All validation checks passed!`

- [ ] **Success**: After fix
  - [ ] No 400 error
  - [ ] See `✅ Successfully saved...` message
  - [ ] Rosters appear in History
  - [ ] Can click on each roster to view

---

## 🔎 Advanced Debugging

### Check Exact API Call

In browser DevTools → Network tab:
1. Filter by "save-generated"
2. Click on the POST request
3. **Request tab**:
   - Check Headers: `Content-Type: application/json`
   - Check Payload: Should be array of 3+ month objects
4. **Response tab**:
   - If 400: Shows exact error message now (with our fix)
   - If 200: Should show savedRosterIds array

### Frontend Console Commands

```javascript
// Check generated months structure
generatedMonths.forEach((m, i) => {
  console.group(`Month ${i}: ${m.month}/${m.year}`);
  console.log('  month:', m.month);
  console.log('  year:', m.year);
  console.log('  shiftMode:', m.shiftMode);
  console.log('  roster:', m.roster ? m.roster.length + ' days' : 'NULL');
  console.log('  weekendOnCall keys:', m.weekendOnCall ? Object.keys(m.weekendOnCall) : 'NULL');
  console.log('  pagerDuty:', m.pagerDuty ? m.pagerDuty.length + ' entries' : 'NULL');
  console.log('  publicHolidays:', m.publicHolidays ? m.publicHolidays.length : 'NULL');
  console.groupEnd();
});
```

---

## 📝 After Fix Verification

Once you apply these changes and test, please report:

1. **Browser Console Output** (before error)
   - Copy full "Payload Structure" logs
   
2. **Backend Logs** (when error occurs)
   - Copy from "🔍 [SAVE-GENERATED] Validating" section
   - Copy the exact error line

3. **Error Message Shown** (in UI)
   - What does the error message say now?
   - Is it more specific than "Failed to save rosters (Status: 400)"?

4. **All Tests Passed?**
   - [ ] Frontend builds
   - [ ] Backend compiles
   - [ ] Can generate N rosters
   - [ ] Edit works
   - [ ] Save button returns specific error message
   - [ ] Logs show validation details

---

## 💡 Root Cause Hypothesis

**Most Likely Issue**:

The frontend `generatedMonths` state is missing or has null values for one of the required fields. This is likely because:

1. **During generation**: One of the data objects isn't being created properly
2. **During editing**: Manual edits aren't updating the state correctly
3. **During state update**: `updateMonthData()` isn't properly merging the data

**The Fix**:

- Use `Integer` (boxed) instead of `int` (primitive) to make null values explicit during deserialization
- Add validation at both frontend AND backend to catch issues
- Expose exact error message so we know which field/month failed

---

## 🚀 Next Steps

1. **Deploy Changes**:
   ```bash
   npm run build (frontend)
   ./gradlew build (backend)
   ```

2. **Test Save Rosters**:
   - Generate 3 months
   - Click "Save Rosters"
   - **Check browser console** for detailed logs
   - **Check backend logs** for validation details
   - Note exact error message

3. **Report Results**:
   - What error message appears now?
   - Which field/month is causing the issue?
   - Is the data missing or invalid?

Once we see the actual error, the fix will be straightforward!

---

**Current Status**: ✅ Enhanced logging ready to identify the issue
**Next Step**: Deploy changes and test with detailed logging enabled
**Expected Outcome**: Specific error message revealing root cause

