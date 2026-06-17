# Save Rosters 400 Error - Comprehensive Debugging Report

## Executive Summary

I've implemented comprehensive debugging enhancements to identify the root cause of the "Failed to save rosters (Status: 400)" error. The code now provides **specific error messages** instead of generic failures.

**Build Status**: ✅ **SUCCESSFUL** (Both frontend and backend)

---

## 🎯 Root Cause Analysis

The 400 error indicates **data validation failure** on the backend. The most likely causes are:

1. **Missing Field**: One of these is not being sent:
   - `month`, `year`, `shiftMode` (primitives that default to 0?)
   - `roster` (empty or null)
   - `weekendOnCall` (empty or null)
   - `pagerDuty` (empty or null)

2. **Invalid Value**: One of these is out of range:
   - Month: 0 or 13+ (should be 1-12)
   - Year: Wrong value (should be 2020-2099)
   - ShiftMode: 2, 6, etc. (should be 3, 4, or 5)

3. **Deserialization Issue**: JSON structure doesn't match DTO expectations

---

## 🔧 Changes Made

### Frontend: NMonthRosterGeneration.js
**Location**: `roster-frontendd/roster-frontend/src/`

#### What Changed:
1. Enhanced `handleSave()` with detailed logging
2. Logs full payload structure before sending
3. Captures and displays actual backend error message
4. Shows parsed response data for debugging

#### Key Improvements:
```javascript
// NEW: Detailed payload logging
console.log("🔍 Payload Structure:");
generatedMonths.forEach((month, idx) => {
  console.log(`Month ${idx}:`, {
    month: month.month,
    year: month.year,
    shiftMode: month.shiftMode,
    hasRoster: !!month.roster,
    rosterDays: month.roster ? month.roster.length : 0,
    hasWeekendOnCall: !!month.weekendOnCall,
    hasPagerDuty: !!month.pagerDuty,
    hasPublicHolidays: !!month.publicHolidays
  });
});

// NEW: Capture full response and error message
const responseText = await response.text();
const errorMsg = data.message || data.error || responseText;

// NEW: Display specific error
setError(errorMsg);  // Shows actual backend error, not generic message
```

**Impact**: Users now see the ACTUAL problem (e.g., "Roster data is missing for month 1" instead of generic "Failed to save rosters")

---

### Backend: Model Changes
**Location**: `roster-backendd/roster-backend/src/main/java/com/example/roster/model/`

#### 1. GeneratedNMonthData.java

**Changed from Primitive to Boxed Types**:
```java
// BEFORE (problematic):
private int month;
private int year;
private int shiftMode;

// AFTER (fixed):
private Integer month;
private Integer year;
private Integer shiftMode;
```

**Why This Matters**:
- Primitive `int` defaults to `0` during JSON deserialization if missing
- Boxed `Integer` allows `null` to represent missing values
- `0` value for month would fail validation (`month < 1`)
- This helps distinguish between "not sent" vs "sent as 0"

---

### Backend: Controller Changes
**Location**: `NMonthRosterController.java` - `/save-generated` endpoint

#### Added Comprehensive Validation:
```java
// Check for null critical fields
if (month.getMonth() == null) {
    return "Month value is missing for roster at index 0.";
}
if (month.getYear() == null) {
    return "Year value is missing for roster at index 1.";
}
if (month.getShiftMode() == null) {
    return "Shift mode value is missing for roster at index 2.";
}

// Check for invalid ranges
if (month.getMonth() < 1 || month.getMonth() > 12) {
    return "Invalid month value: " + month.getMonth();
}

// Check for missing data objects
if (month.getRoster() == null || month.getRoster().isEmpty()) {
    return "Roster data is missing for month " + i;
}
if (month.getWeekendOnCall() == null || month.getWeekendOnCall().isEmpty()) {
    return "Weekend On-Call data is missing for month " + i;
}
if (month.getPagerDuty() == null || month.getPagerDuty().isEmpty()) {
    return "Pager Duty data is missing for month " + i;
}
```

#### Detailed Logging:
```java
System.out.println("🔍 [SAVE-GENERATED] Validating roster data...");
for (int i = 0; i <generatedMonths.size(); i++) {
    System.out.println("   Month[" + i + "]: Month=" + month.getMonth() + 
                      ", Year=" + year + 
                      ", Roster=" + (roster != null ? roster.size() + " days" : "NULL"));
}
```

**Impact**: Backend now responds with SPECIFIC error messages instead of generic 500 error

---

### Backend: Service Changes
**Location**: `NMonthRosterService.java` - `saveGeneratedRostersForNMonths()` method

#### Added Data Conversion Logging:
```java
System.out.println("[SERVICE] Converting month data for " + monthData.getMonth());
int month = monthData.getMonth() != null ? monthData.getMonth() : 0;
System.out.println("   Converted values: month=" + month + ", year=" + year);
```

#### Added Persistence Logging:
```java
System.out.println("   Created RosterFullData with:");
System.out.println("      Roster days: " + monthData.getRoster().size());
System.out.println("      WeekendOnCall: YES");
System.out.println("      PagerDuty entries: " + monthData.getPagerDuty().size());
System.out.println("   Serialized JSON length: " + json.length() + " chars");
System.out.println("   Saving to database...");
```

**Impact**: Detailed trace of exactly what's happening during save operation

---

## 🧪 Testing Procedure

### Step 1: Deploy Updated Code
```bash
# Frontend
cd roster-frontendd/roster-frontend
npm run build

# Backend  
cd roster-backendd/roster-backend
./gradlew build
```

✅ **Build Status**: Both successful

### Step 2: Generate N-Month Rosters
1. Navigate to "Generate Roster for N Months"
2. Fill in form:
   - Start Month: 7 (July)
   - Start Year: 2026
   - Number of Months: 3
   - Shift Mode: 4-Shift
   - Teams: DB Team, INFRA Team
   - Pager Managers: manager1, manager2, manager3
3. Click "Generate Roster for N Months"
4. Wait for generation complete

### Step 3: Enable Browser Logging
1. Open browser DevTools (F12)
2. Go to **Console** tab
3. Keep console visible

### Step 4: Review Generated Data
1. See the 3 months displayed (July, August, September)
2. Review each month

### Step 5: Click "Save Rosters"
**IMPORTANT**: Watch the console output

You should see logs like:
```
💾 Sending save request for 3 months
📦 Roster data being sent: [Object, Object, Object]

🔍 Payload Structure:
  Month 0: Month=7, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=31, hasWeekendOnCall=true, hasPagerDuty=true, hasPublicHolidays=true
  Month 1: Month=8, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=31, hasWeekendOnCall=true, hasPagerDuty=true, hasPublicHolidays=true
  Month 2: Month=9, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=30, hasWeekendOnCall=true, hasPagerDuty=true, hasPublicHolidays=true

📡 Response Status: 400
📥 Raw Response: {"success":false,"message":"Roster data is missing for month 1..."}
```

### Step 6: Identify the Error

In the console output, look for the **actual error message**:

**Example Outputs**:

```
❌ Error: "Month value is missing for roster at index 0."
→ Month field not sent or null
```

```
❌ Error: "Invalid month value: 0. Must be between 1 and 12."
→ Month received as 0 (probably primitive default)
```

```
❌ Error: "Roster data is missing or empty for month 1 (7/2026)."
→ Roster array empty or null
```

```
❌ Error: "Weekend On-Call data is missing for month 2 (8/2026)."
→ weekendOnCall object empty or null
```

```
❌ Error: "Pager Duty data is missing for month 3 (9/2026)."
→ pagerDuty array empty or null
```

---

## 🔍 Expected Console Output Sequence

When you click "Save Rosters", you should see this sequence:

```
[1] 💾 Sending save request for 3 months
[2] 📦 Roster data being sent: [...]
[3] 🔍 Payload Structure:
    Month 0: ...
    Month 1: ...
    Month 2: ...
[4] 📡 Response Status: 400 (or 201 if success)
[5] 📥 Raw Response: {"success":false,"message":"<ACTUAL ERROR>"}
[6] 📥 Parsed Response Data: {success: false, message: "<ACTUAL ERROR>"}
[7] ❌ Save Error: Error: <ACTUAL ERROR>
```

**The key is in [5] and [6]** - that's where the actual problem will be revealed.

---

## 🛠️ Backend Console Output

**Server logs will show**:

```
💾 [SAVE-GENERATED] Received save request
   Months count: 3
   User Email: user@example.com

🔍 [SAVE-GENERATED] Validating roster data...
   Month[0]: Month=7, Year=2026, ShiftMode=4, Roster=31 days, WeekendOnCall=YES, PagerDuty=31, PublicHolidays=0

❌ [SAVE-GENERATED] Roster data is missing for month 1 (7/2026)
   <-- THIS LINE shows the exact problem
```

---

## 🎯 What To Look For

### Scenario 1: Null/Missing Values
```
Error: "Month value is missing for roster at index 0."
```
**Action**: Frontend didn't include month field
**Check**: `generatedMonths[0].month` should not be null

### Scenario 2: Wrong Data Type
```
Error: "Roster data is missing or empty for month 1..."
```
**Action**: Roster array is null or empty
**Check**: ` generatedMonths[0].roster` should be array with 31 elements

### Scenario 3: Invalid Range
```
Error: "Invalid shift mode: 2. Must be 3, 4, or 5."
```
**Action**: ShiftMode value is wrong
**Check**: `generatedMonths[0].shiftMode` should be 3, 4, or 5

### Scenario 4: Success (201 Created)
```
Response Status: 201
{
  "success": true,
  "message": "Successfully saved rosters for 3 months.",
  "savedRosterIds": [101, 102, 103],
  "monthsGenerated": 3
}
```
**Action**: SUCCESS! Rosters saved
**Check**: Should auto-redirect to History in 2 seconds

---

## 📊 Validation Rules

Each month MUST have:
| Field | Type | Null? | Value Range |
|-------|------|-------|------------|
| month | Integer | NO | 1-12 |
| year | Integer | NO | 2020-2099 |
| shiftMode | Integer | NO | 3, 4, 5 |
| roster | List | NO | ≥1 day |
| weekendOnCall | Map | NO | not empty |
| pagerDuty | List | NO | ≥1 entry |
| publicHolidays | List | YES | can be empty |

---

## 🚀 Once You See The Error

**Report the following**:
1. **Exact Error Message** from browser console (Step [5])
2. **Payload Structure** from console logs (Step [3])
3. **Which month fails** (Month[0], Month[1], etc.)
4. **Which field is invalid** (month/year/shiftMode/roster/weekendOnCall/pagerDuty)

**Example Report**:
> "When I click Save Rosters, the console shows:
> 
> Error: 'Roster data is missing for month 1 (8/2026).'
> 
> But looking at the Payload Structure, Month 1 shows 'hasRoster=true, rosterDays=31'.
> 
> The problem might be in how we're sending the roster data..."

---

## 🔧 Build Commands

```bash
# Frontend
cd "C:\Users\karthikesan.e\Work-folder\New Roster\roster-frontendd\roster-frontend"
npm run build

# Backend
cd "C:\Users\karthikesan.e\Work-folder\New Roster\roster-backendd\roster-backend"
.\gradlew.bat build

# Both successful ✅
```

---

## 📋 Summary

| Component | Change | Impact |
|-----------|--------|--------|
| Frontend | Enhanced logging | Shows exact error message in UI |
| Frontend | Payload structure logging | Helps verify data being sent |
| Backend DTO | int → Integer | Allows null for missing values |
| Backend Controller | Comprehensive validation | Specific error for each issue |
| Backend Service | Detailed logging | Traces data through persistence |

---

## ✅ Deployment Checklist

- [x] Frontend builds successfully
- [x] Backend compiles successfully
- [x] No new errors introduced
- [x] Enhanced logging implemented
- [x] Specific error messages enabled
- [x] Ready for testing

---

## 🎊 Next Steps

1. **Deploy the updated code**
2. **Test Save Rosters** with browser console open
3. **Copy the exact error message** from console
4. **Report back** with the specific error
5. **Apply targeted fix** once we know the exact problem

---

**Status**: ✅ **DEBUGGING ENHANCEMENTS COMPLETE**
**Ready**: ✅ **YES**
**Next**: 🔍 **RUN TESTS AND CAPTURE ERROR MESSAGE**

