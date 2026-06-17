# N-Month Roster Generation - Quick Start Testing Guide

## 🚀 Step-by-Step Testing

### Prerequisites
- Backend running on `http://10.43.4.222:8080`
- Frontend running on `http://10.43.4.222:5173`
- Database (roster.db) accessible
- Sample employees configured

---

## 🧪 Test Scenario 1: Basic Generation & Save

### Step 1: Navigate to N-Month Generation
```
1. Open main page
2. Click on "Generate Roster for N Months" button
3. Verify form loads with:
   - Start Month dropdown
   - Start Year input
   - Number of Months input
   - Shift Mode dropdown
   - Saturday Team input
   - Sunday Team input
   - 3 Pager Manager inputs
```

### Step 2: Fill Form
```
Values to enter:
- Start Month: July (7)
- Start Year: 2026
- Number of Months: 3
- Shift Mode: 4-Shift Mode
- Saturday Team: DB Team
- Sunday Team: INFRA Team
- Pager Manager 1: manager1@example.com
- Pager Manager 2: manager2@example.com
- Pager Manager 3: manager3@example.com
```

### Step 3: Generate Rosters
```
1. Click "Generate Roster for N Months" button
2. Wait for API response
3. Should see:
   ✅ Success message: "Generated rosters for 3 months"
   ✅ Months displayed: July 2026, August 2026, September 2026
   ✅ Active month selector showing July 2026
```

### Step 4: View Generated Data
```
1. Verify Roster table shows:
   - 4 shifts (Shift 1, 2, 3, 4)
   - 7 days (Monday to Sunday)
   - Employees assigned to shifts
   - Weekends highlighted in gray

2. Verify Weekend On-Call section shows:
   - Saturday Team with employees listed
   - Sunday Team with employees listed

3. Verify Pager Duty section shows:
   - Week numbers
   - Dates
   - Days
   - Slots with Primary/Secondary PD contacts

4. Verify Public Holidays section shows:
   - Holiday dates
   - INFRA, DB, and App shift coverage
```

### Step 5: Save Rosters
```
1. Click "Save Rosters" button
2. Wait for API response
3. Should see:
   ✅ Success message with saved roster IDs
   ✅ Auto-redirect to History after 2 seconds
   ✅ Three new rosters appear in History:
      - July 2026
      - August 2026
      - September 2026
```

---

## 🎯 Test Scenario 2: Drag-and-Drop Editing

### Step 1: Generate Rosters (same as above, steps 1-4)

### Step 2: Test Drag-and-Drop
```
1. Hover over an employee name (not OFF)
   → Cursor changes to "grab"
   → Tooltip shows "Drag to reassign"

2. Left-click and drag an employee name
   → Employee name highlights in yellow
   → Dragging in progress

3. Drag over another shift cell
   → Drop cursor indicates valid drop zone

4. Release mouse
   → Two employees should swap positions
   → Roster updates visually

Example Swap:
- Drag "Emp1" from Monday Shift 1 to Monday Shift 2
- And "Emp2" is in Monday Shift 2
- Result: Emp1 and Emp2 swap positions
```

### Step 3: Verify Edits Persist
```
1. Perform 2-3 drag operations
2. Navigate to another month (click August 2026 button)
3. Navigate back to July 2026
4. Verify edits are still visible
```

### Step 4: Save Modified Data
```
1. Click "Save Rosters"
2. Wait for save
3. Go to History
4. Open saved roster
5. Verify drag-and-drop changes are preserved
```

---

## ✏️ Test Scenario 3: Inline Editing

### Step 1: Generate Rosters (steps 1-4)

### Step 2: Edit Weekend On-Call
```
1. Scroll to Weekend On-Call section
2. Click on a Saturday employee cell
3. Edit the name
4. Click elsewhere to save
5. Verify change is saved in state
```

### Step 3: Edit Pager Duty
```
1. Scroll to Pager Duty section
2. Click on a Primary PD cell
3. Edit the manager name
4. Click elsewhere to save
5. Verify change is saved in state
```

### Step 4: Edit Public Holidays
```
1. Scroll to Public Holiday section
2. Click on an INFRA cell
3. Edit the name
4. Click elsewhere to save
5. Verify change is saved in state
```

### Step 5: Save All Changes
```
1. Click "Save Rosters"
2. Verify all edits are saved to database
3. Check History for saved rosters
```

---

## 🔄 Test Scenario 4: Multi-Month Workflow

### Step 1: Generate 2 Months
```
Form values:
- Start Month: May
- Start Year: 2026
- Number of Months: 2
- Other values as before

Generate: May 2026, June 2026
```

### Step 2: Edit Each Month Differently
```
Month 1 (May 2026):
- Drag 2 employees

Month 2 (June 2026):
- Edit 1 Weekend On-Call employee
- Edit 1 Pager Duty manager
```

### Step 3: Save and Verify
```
1. Click "Save Rosters"
2. Go to History
3. Click May 2026 → Verify drag edits present
4. Click June 2026 → Verify inline edits present
```

---

## 🚨 Test Scenario 5: Error Handling

### Test 5a: Missing Required Fields
```
1. Leave Saturday Team empty
2. Click "Generate Roster for N Months"
3. Verify error: "Saturday Team is required"

Repeat for:
- Sunday Team (empty)
- Pager Manager 1/2/3 (empty)
- Invalid start month (select 0 or 13)
- Invalid number of months (select 0 or 13)
```

### Test 5b: Network Error Simulation
```
1. Stop backend server
2. Fill form completely
3. Click "Generate Roster for N Months"
4. Should see error message (network error)

Note: This tests frontend error handling
```

### Test 5c: Save When No Rosters Generated
```
1. Click "Save Rosters" button without generating
2. Should see: Button disabled (greyed out)
```

---

## 📱 Test Scenario 6: Navigation & UI

### Step 1: Back to Form Button
```
1. Generate rosters
2. Click "Back to Form"
3. Form should appear (reset for new generation)
4. Generate counter should reset to 0
```

### Step 2: Discard All Button
```
1. Generate rosters
2. Click "Discard All"
3. Should navigate to home page
4. Generated rosters not saved
```

### Step 3: Month Selector
```
1. Generate 3 months
2. Click each month button
3. Verify correct month displays
4. Check styling (active = green, inactive = gray)
```

---

## 🏥 Test Scenario 7: History Integration

### Step 1: Generate and Save N-Month Rosters
```
Generate July, August, September 2026
Perform edits
Save
```

### Step 2: Verify in History
```
1. Navigate to History
2. Should see three new entries:
   - Month: 7, Year: 2026 (July)
   - Month: 8, Year: 2026 (August)
   - Month: 9, Year: 2026 (September)
   - All creation dates should be today

3. Click each entry
4. Should open RosterView showing:
   - Correct month/year
   - All roster data
   - Correct shift mode
   - All edits preserved
```

### Step 3: Verify Single-Month Rosters Still Work
```
1. Generate a single month using old workflow
2. Save it
3. Should appear in History alongside N-month rosters
4. Should function identically
```

---

## 🔗 Test Scenario 8: Management Integration

### Step 1: Save N-Month Rosters
```
Generate and save 3 months
```

### Step 2: Access Management for Each Roster
```
1. Go to History
2. For each saved roster:
   - Click the roster
   - Click "Management" button (if manager user)
   - Should open Management module
   - Should load auto-filled data
   - Should allow modifications
   - Should save changes without errors
```

---

## 🔀 Test Scenario 9: Shift Transition Integration

### Prerequisites
- At least one N-month roster saved
- Employee data configured

### Step 1: Generate Rosters for 2 Consecutive Months
```
Month 1: July 2026
Month 2: August 2026
(Should detect shift transitions)
```

### Step 2: Save Rosters
```
Save both months
```

### Step 3: View in History and Check Transition
```
1. Go to History
2. Open July 2026 roster
3. Scroll down to Shift Transition section
4. Should show employee transitions
5. Verify data accuracy
```

---

## ✅ Final Verification Checklist

### Frontend
- [ ] Form validation working
- [ ] Generate API call succeeds
- [ ] Generated months display correctly
- [ ] Month selector functional
- [ ] Roster table displays all data
- [ ] Drag-and-drop works for employees
- [ ] Inline editing works for all sections
- [ ] Save button triggers API call
- [ ] Success message displays
- [ ] Auto-redirect to History works
- [ ] Error messages clear and helpful
- [ ] No broken styling/layout
- [ ] Responsive design works

### Backend
- [ ] Compilation successful
- [ ] Generate endpoint responds
- [ ] Save endpoint responds
- [ ] Rosters saved to database
- [ ] Management data generated
- [ ] Employee history updated
- [ ] Error logging working
- [ ] No database errors

### Integration
- [ ] Rosters appear in History
- [ ] History displays correct data
- [ ] Management module works with saved rosters
- [ ] Shift Transition processes saved rosters
- [ ] All features integrate seamlessly

---

## 🎉 Success Criteria

All tests should pass:
- ✅ 7/7 test scenarios complete
- ✅ All form validation working
- ✅ Drag-and-drop functional
- ✅ Inline editing functional
- ✅ Save successful
- ✅ History integration
- ✅ Management integration
- ✅ Shift Transition integration
- ✅ Error handling robust
- ✅ UI/UX smooth

---

## 📊 Performance Expectations

### Generation Time
- 1 month: ~2-3 seconds
- 3 months: ~5-8 seconds
- 12 months: ~15-20 seconds

### Save Time
- 1 month: ~1 second
- 3 months: ~3 seconds
- 12 months: ~10 seconds

### UI Responsiveness
- Generate button click response: <100ms
- Month selector change: <50ms
- Drag-and-drop: Immediate
- Inline edit: Immediate

---

## 🐛 Debugging Tips

### Frontend Issues
```javascript
// Check browser console for errors
console.log("Generated months:", generatedMonths);
console.log("Save response:", response);

// Look in Network tab for API calls
// Check request/response payloads
```

### Backend Issues
```
// Check server logs
// Look for stack traces
// Check database connectivity
// Verify employee data exists
```

### Common Issues & Fixes
- 401 Unauthorized: Check user email in sessionStorage
- 500 Error: Check backend logs
- Data not saving: Check database permissions
- Drag-and-drop not working: Check browser compatibility

---

## 📝 Notes

- Tests assume 4-shift mode (update if using 3 or 5)
- Update email addresses based on your system
- Adjust month/year based on current date
- Check database capacity for large generations
- Monitor browser console for deprecation warnings

---

**Last Updated**: June 11, 2026
**Version**: 1.0
**Status**: Ready for Testing ✅

