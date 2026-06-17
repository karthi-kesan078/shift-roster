# 📋 QUICK REFERENCE GUIDE

**Project**: Shift Roster Management System  
**Status**: ✅ FULLY OPERATIO NAL  
**Current IP**: `10.48.48.75`

---

## 🚀 QUICK START

### Start Backend
```bash
cd C:\Users\karthikesan.e\Work-folder\New Roster\roster-backendd\roster-backend
./gradlew bootRun
# Or: ./gradlew build -x test
# Access: http://10.48.48.75:8080
```

### Start Frontend
```bash
cd C:\Users\karthikesan.e\Work-folder\New Roster\roster-frontendd\roster-frontend
npm install  # if needed
npm start
# Access: https://10.48.48.75:5173
```

### Database
- **Type**: SQLite
- **File**: `roster.db` (in backend root)
- **Access**: Auto-created on first run
- **Tables**: 8 tables (auto-created via Hibernate)

---

## 📊 KEY ENDPOINTS (40+)

### Employee Management
```
GET    /employees              List all
POST   /employees              Create new
PUT    /employees/{id}         Update
DELETE /employees/{id}         Delete
```

### Roster Core
```
POST /roster/generate           Generate monthly
POST /roster/generate-oncall   Weekend on-call
POST /roster/generate-pager-duty Manager assignment
POST /roster/generate-holiday   Holiday assignment
```

### Roster History
```
GET    /rosters                List saved
GET    /rosters/{id}           Get by ID
POST   /rosters                Save new
PUT    /rosters/update-notes   Update notes
DELETE /rosters/{id}           Delete
```

### Leave/Allowances
```
GET    /leave/{rosterId}       List leaves
POST   /leave                  Create leave
PUT    /leave/{id}             Approve/reject

GET    /management/{id}/{half} Get allowances
POST   /management             Save allowances
POST   /management/generate/{id} Auto-generate
```

### Shifts & Transitions
```
GET    /transition/{id}          List transitions
GET    /transition/eligible/{id} Eligible employees
POST   /transition/add           Create transition
DELETE /transition/{id}          Delete

POST   /holiday-excel/upload     Upload Excel
GET    /holiday-excel/{m}/{y}    Get holidays
```

### Images
```
GET    /images                  Get image
POST   /images/upload           Upload image
DELETE /images                  Delete image
```

### Manager Access (NEW)
```
GET    /managers                List all
GET    /managers/active         List active
POST   /managers                Add manager
PUT    /managers/{id}/disable   Disable
PUT    /managers/{id}/restore   Restore
DELETE /managers/{id}           Delete
```

---

## 🗄️ DATABASE TABLES

| Table | Purpose | Key Column |
|-------|---------|-----------|
| `employees` | Master employee data | `id`, `name`, `primary_role` |
| `roster_history` | Saved rosters | `id`, `month`, `year`, `created_by` |
| `leave_requests` | Leave tracking | `id`, `rosterId`, `status` |
| `management_data` | Allowances/shifts | `id`, `rosterId`, `employee_name` |
| `shift_transition` | Off-day changes | `id`, `rosterId`, `employee_name` |
| `image_data` | Uploaded images | `id`, `image_name`, `image_path` |
| `manager_access` | Dynamic managers | `id`, `email`, `active` |

---

## 👥 USER ROLES

### Non-Authenticated
- See login page

### Employee (Authenticated, non-manager)
- ✅ View roster history
- ✅ View saved rosters
- ❌ Generate new rosters
- ❌ Manage employees/shifts
- ❌ Approve leaves

### Manager (Authenticated, in `manager_access` DB)
- ✅ All employee permissions
- ✅ Generate rosters (3/4/5 shift modes)
- ✅ Manage employees
- ✅ Handle leave requests
- ✅ Assign shifts
- ✅ Modify rosters (drag-drop)
- ✅ Manage other managers
- ✅ Export to Excel/PDF

---

## 🔌 TECHNOLOGY STACK

| Layer | Technology |
|-------|-----------|
| Frontend | React 19, React Router, Azure MSAL |
| Backend | Spring Boot 4.0.5, Java 17 |
| Database | SQLite 3.45 |
| ORM | JPA/Hibernate 6.4.4 |
| Build | Gradle, npm |
| Export | XLSX, jsPDF |

---

## 📁 FILE LOCATIONS

### Documentation
```
COMPLETE_PROJECT_REVIEW.md      ← Main project overview
TECHNICAL_ARCHITECTURE.md       ← Deep technical details
QUICK_REFERENCE_GUIDE.md        ← This file
```

### Backend
```
src/main/java/com/example/roster/
├── controller/                 ← REST endpoints
├── service/                    ← Business logic
├── model/                      ← Entities
├── repository/                 ← Data access
├── security/                   ← Auth config
└── storage/                    ← Temp storage
```

### Frontend
```
src/
├── App.js                      ← Main app (1984 lines)
├── authConfig.js               ← Azure config
├── authRoles.js                ← Role mgmt
├── History.js                  ← History view
├── RosterView.js               ← Roster viewer
├── Management.js               ← Allowances
├── LeaveRequest.js             ← Leaves
├── Transition.js               ← Transitions
├── ExportUtils.js              ← Export logic
└── App.css                     ← Styling (528 lines)
```

---

## 🔐 AUTH FLOW

```
1. User clicks "Sign in with Microsoft"
2. Redirect to Azure AD login
3. User authenticates
4. Token returned to app
5. App checks email domain (@kaleris.com)
6. Call GET /managers/active API
7. Check if email in active managers
8. Set isManager state
9. Show appropriate UI (manager or employee)
```

---

## 🎯 COMMON TASKS

### Generate a Roster
```
1. Go to "https://10.48.48.75:5173" (as manager)
2. Enter Month & Year
3. Select Shift Mode (3, 4, or 5)
4. Click "Generate Roster"
5. View table
6. Optionally drag-drop to modify
7. Click "Save Roster"
```

### Add a Manager
```
1. As existing manager, click "Manage Manager Access"
2. Enter email address
3. Click "Add Manager"
4. Manager appears in "Active Managers" list
5. Manager can now log in with full access
```

### Approve Leave Request
```
1. Manager: Go to "/leave/{rosterId}"
2. See pending leave requests
3. Click "Approve" or "Reject"
4. Leave status updates
5. If approved: Shift days -= 1 in management table
```

### Export Roster
```
1. View roster
2. Click "Export as Excel" or "Export as PDF"
3. File downloads with formatting
4. Open in Excel/PDF viewer
```

---

## ⚠️ KNOWN ISSUES

| Issue | Impact | Workaround |
|-------|--------|-----------|
| `application.properties` shows port 5173 as server.port | Confusion | Backend is port 8080, frontend 5173 |
| CORS allows all origins | Security risk | Configure specific origins only |
| OAuth2 validation disabled | Security risk | Enable in SecurityConfig |
| No rate limiting | DoS risk | Implement in gateway |

---

## 💡 TIPS & TRICKS

### Clear Browser Cache (Auth Issues)
```
F12 → Application → Session Storage → Clear all
Then refresh page
```

### Check Backend Status
```
curl http://10.48.48.75:8080/employees
# Should return JSON array
```

### View Database
```
SQLite Browser: Open "roster.db"
Or: Use SQLite command line in backend directory
```

### Check Logs Backend
```
Console output during ./gradlew bootRun
Look for "Tomcat started" message
```

### Check Logs Frontend
```
Console (F12)
Network tab for failed requests
React DevTools browser extension
```

---

## 🔄 DATAFLOW EXAMPLES

### Roster Save Flow
```
Click "Save Roster"
    ↓
POST /rosters {month, year, shiftMode, fullDataJson}
    ↓
Backend saves to roster_history table
    ↓
Backend auto-generates management_data rows
    ↓
Frontend: alert("Saved")
    ↓
Record now in /rosters list
```

### Drag-Drop Flow
```
Drag employee from Shift 0 to Shift 1
    ↓
handleDrop() triggered
    ↓
Validation:
  - Not empty source shift?
  - Not duplicate in target?
    ↓
Update React state (setRoster)
    ↓
Call saveRoster() to persist
    ↓
Table re-renders with new position
```

---

## 📈 PROJECT STATS

| Metric | Count |
|--------|-------|
| Java Files | 39 |
| JS/CSS Files | 18 |
| Total Backend LOC | ~5000 |
| Total Frontend LOC | ~4700 |
| Database Tables | 8 |
| API Endpoints | 40+ |
| Services | 8 |
| Controllers | 9 |

---

## 🆘 TROUBLESHOOTING

### "Cannot connect to http://10.48.48.75:8080"
- ✅ Check if backend is running (`./gradlew bootRun`)
- ✅ Check IP is correct (ipconfig on Windows terminal)
- ✅ Check firewall allows port 8080

### "Access Denied Only Kaleris users can access"
- ✅ Use email ending with `@kaleris.com`
- ✅ Email must be valid Microsoft account

### "No roster history"
- ✅ First time? Generate and save a roster
- ✅ Check GET /rosters endpoint returns data
- ✅ Database may not have any saved rosters

### "Cannot add manager"
- ✅ Email must contain "@"
- ✅ Manager email not already existing
- ✅ Use lowercase email

### "Drag-drop not working"
- ✅ Make sure you're a manager (check isManager state)
- ✅ Try refreshing page
- ✅ Check browser console for errors

---

## 📞 SUPPORT

For issues, check:
1. Browser console (F12 → Console tab)
2. Backend logs (./gradlew bootRun output)
3. Database (open roster.db in SQLite Browser)
4. Network tab (F12 → Network) for failed requests

---

## ✅ VERIFICATION CHECKLIST

Before deployment:

- [ ] Backend running on port 8080
- [ ] Frontend running on port 5173
- [ ] Database file exists (roster.db)
- [ ] Can log in with @kaleris.com email
- [ ] Manager can see full UI
- [ ] Employee can see limited UI
- [ ] Can generate roster
- [ ] Can save roster
- [ ] Can view history
- [ ] Can approve leaves
- [ ] Can export to Excel/PDF
- [ ] Can manage managers

---

## 📚 DOCUMENTATION

| File | Purpose |
|------|---------|
| `COMPLETE_PROJECT_REVIEW.md` | **START HERE** - Full project overview |
| `TECHNICAL_ARCHITECTURE.md` | Deep technical implementation details |
| `QUICK_REFERENCE_GUIDE.md` | This file - quick lookup |

---

**Last Updated**: June 11, 2026  
**Version**: 2.0  
**Status**: ✅ PRODUCTION READY

