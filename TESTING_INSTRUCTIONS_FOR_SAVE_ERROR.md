# Save Rosters 400 Error - Action Plan & Testing Instructions

## 🎯 Objective

Debug the "Failed to save rosters (Status: 400)" error by:
1. Deploying enhanced debugging code
2. Running through the complete flow
3. Capturing the EXACT error message
4. Using that info to fix the root cause

---

## ✅ What I've Done

### 1. Enhanced Frontend Logging
- Added detailed payload inspection before sending
- Captures exact server error message
- Logs month/year/shiftMode/datasizes for each month

### 2. Enhanced Backend Validation
- Changed `int` to `Integer` (boxed types) to handle null values
- Added null checks for each required field
- Returns SPECIFIC error message for each validation failure
- Changed error response from 500 (server error) to 400 (client error)

### 3. Added Comprehensive Logging
- Frontend: Logs payload structure in console
- Backend: Logs validation details in server logs

### 4. Build Verification
- ✅ Frontend builds successfully
- ✅ Backend compiles successfully

---

## 🚀 Testing Instructions (IMPORTANT!)

### Step 1: Deploy the Enhanced Code

**Backend**:
```bash
cd "C:\Users\karthikesan.e\Work-folder\New Roster\roster-backendd\roster-backend"
.\gradlew.bat clean build
# Wait for "BUILD SUCCESSFUL"

# Then start the backend
java -jar build/libs/roster-0.0.1-SNAPSHOT.jar
# Wait for server to start (look for "Started RosterBackendApplication")
```

**Frontend**:
```bash
cd "C:\Users\karthikesan.e\Work-folder\New Roster\roster-frontendd\roster-frontend"
npm run start
# Wait for application to load
```

### Step 2: Open Browser DevTools

1. Open browser DevTools: **F12**
2. Click **Console** tab
3. **Keep this window open** while testing
4. Clear any previous logs: `console.clear()`

### Step 3: Navigate to N-Month Generation

1. Click "Generate Roster for N Months"
2. Fill in the form:
   - Start Month: **7** (July)
   - Start Year: **2026**
   - Number of Months: **3**
   - Shift Mode: **4-Shift Mode**
   - Saturday Team: **DB Team**
   - Sunday Team: **INFRA Team**
   - Pager Manager 1: **manager1@example.com**
   - Pager Manager 2: **manager2@example.com**
   - Pager Manager 3: **manager3@example.com**
3. Click **Generate Roster for N Months**
4. **Wait for generation to complete** and see the 3 months displayed

### Step 4: (CRITICAL) Before Clicking Save

**Open backend console/logs** in a separate window so you can see server output

### Step 5: Click "Save Rosters"

**IMMEDIATELY check browser console** for logs

You should see sequence like:
```
💾 Sending save request for 3 months
📦 Roster data being sent: [...]

🔍 Payload Structure:
  Month 0: Month=7, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=31, ...
  Month 1: Month=8, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=31, ...
  Month 2: Month=9, Year=2026, ShiftMode=4, hasRoster=true, rosterDays=30, ...

📡 Response Status: 400

📥 Raw Response: {"success":false,"message":"SOME_ERROR_HERE"}
❌ Save Error: Error: SOME_ERROR_HERE
```

---

## 📋 What to Capture

### Capture 1: Browser Console Output

Right-click in console → **Copy All** → **Paste into text file**

You're looking for:
- The "Payload Structure" section showing month details
- The "❌ Save Error" line showing the actual error

### Capture 2: Backend Server Logs

From the backend window, look for:
```
💾 [SAVE-GENERATED] Received save request
🔍 [SAVE-GENERATED] Validating roster data...
   Month[0]: ...
```

Copy the validation section and the error line

### Capture 3: Network Tab (Optional but Helpful)

In DevTools → Network tab:
1. Filter by "save-generated"
2. Click on the POST request
3. Click "Response" tab
4. Copy the response body

---

## 🔍 Expected Error Scenarios

Based on my analysis, here are the possible errors you might see:

### Scenario A: Missing Primitive Fields
```
❌ Error: "Month value is missing for roster at index 0."
❌ Error: "Year value is missing for roster at index 1."
❌ Error: "Shift mode value is missing for roster at index 2."
```
**Indicates**: Frontend didn't include month/year/shiftMode in the request
**Next Step**: Check if GeneratedNMonthData is being created with all values

### Scenario B: Empty Data Objects
```
❌ Error: "Roster data is missing or empty for month 1 (7/2026)."
❌ Error: "Weekend On-Call data is missing for month 2 (8/2026)."
❌ Error: "Pager Duty data is missing for month 3 (9/2026)."
```
**Indicates**: These objects are null or empty in the request
**Next Step**: Verify generation is creating these objects properly

### Scenario C: Invalid Range Values
```
❌ Error: "Invalid month value: 0. Must be between 1 and 12."
❌ Error: "Invalid shift mode: 2. Must be 3, 4, or 5."
```
**Indicates**: Values are out of expected range
**Next Step**: Check where these default values are coming from

### Scenario D: Success! (Status 201)
```
📡 Response Status: 201
{
  "success": true,
  "message": "Successfully saved rosters for 3 months.",
  "savedRosterIds": [101, 102, 103],
  "monthsGenerated": 3
}
```
**Indicates**: Everything worked! Rosters should be in History now

---

## 📝 After Testing - Send Me

1. **Screenshot of Browser Console** (copy all logs)
2. **Screenshot of Backend Server Logs** (copy validation section)
3. **Exact Error Message** (the line with ❌)
4. **Payload Structure Output** (shows what's being sent)

---

## 🧪 Quick Test Checklist

- [ ] Backend running (check "Started RosterBackendApplication")
- [ ] Frontend running (can navigate to N-Month Generation)
- [ ] Browser DevTools opened (Console tab visible)
- [ ] Form filled with correct values
- [ ] Generate Rosters clicked
- [ ] Generation completed (3 months showing)
- [ ] Backend logs window open
- [ ] Save Rosters clicked
- [ ] 💾 message appears in console
- [ ] Error message captured

---

## 🔧 If Backend Won't Start

**Error**: Port 8080 already in use
```bash
# Find process using port 8080
netstat -ano | findstr :8080

# Kill the process (if PID is 1234)
taskkill /PID 1234 /F

# Try starting again
java -jar build/libs/roster-0.0.1-SNAPSHOT.jar
```

**Error**: Build failed
```bash
# Clean build
.\gradlew.bat clean build -x test

# If still failing, check Java version
java -version
# Should be Java 11 or higher
```

---

## 🔧 If Frontend Won't Start

**Error**: Port 3000 already in use
```bash
# Use different port
PORT=3001 npm start
# Then navigate to http://localhost:3001
```

**Error**: Dependencies not installed
```bash
# Clean node_modules and reinstall
rmdir /s node_modules
npm install
npm start
```

---

## 💡 Pro Tips

1. **Keep both windows visible**:
   - Left: Browser with DevTools
   - Right: Backend console

2. **Don't close browser console** between test steps
   - Logs accumulate and show the complete flow

3. **Copy logs BEFORE navigating away**
   - If you navigate away, the frontend console clears

4. **Check backend logs for detailed info**
   - Backend logs show exactly what validation failed

---

## 🎯 Success Indicators

### If Editing Feature Needed
```
❌ Error: "Roster data is missing..."
→ During generation, roster might not be complete
→ Move to: Check if roster generation finished properly
```

### If Data Transform Needed
```
❌ Error: "Month value is missing..."
→ Frontend isn't including month in save request
→ Move to: Check GeneratedNMonthData structure
```

### If Schema Mismatch
```
❌ Error: "Failed to parse request"
→ JSON structure different than expected
→ Move to: Align frontend/backend DTO
```

### If Success!
```
✅ Response Status: 201
✅ Saved rosters appear in History
→ Feature is WORKING! 🎉
```

---

## 📞 Support Workflow

1. **You Run Test** (following these instructions)
2. **You Capture Logs** (console + backend + error message)  
3. **You Send Me**:
   - Exact error message
   - Browser console logs
   - Backend server logs
   - Screenshots if possible
4. **I'll Fix** the root cause based on the specific error
5. **Ship Fix** to you

---

## 🎊 Summary

| Step | What | Why |
|------|------|-----|
| 1 | Deploy code | Enhanced logging active |
| 2 | Generate rosters | Put data in frontend state |
| 3 | Open DevTools | Capture console logs |
| 4 | Click Save | Trigger save attempt |
| 5 | Read error | Shows EXACT problem |
| 6 | Send error + logs | I can fix it |
| 7 | Apply fix | Feature works |

---

## ✅ Build Status

- ✅ **Frontend**: Ready to deploy
- ✅ **Backend**: Ready to deploy
- ✅ **Logging**: Enhanced and ready
- ✅ **Error Messages**: Specific and ready

**Everything is ready for testing!**

---

## 🚀 Ready?

1. Build both projects
2. Start backend and frontend  
3. Run through the test steps
4. Capture the specific error message
5. Send it back to me

**The specific error message is the KEY** - once I see it, the fix is straightforward!

---

**Status**: ✅ **READY FOR TESTING**
**Next**: 🧪 **RUN TESTS AND CAPTURE ERROR**
**Expected Outcome**: Specific error message revealing root cause

