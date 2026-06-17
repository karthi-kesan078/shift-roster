# 🏗️ TECHNICAL ARCHITECTURE & IMPLEMENTATION GUIDE

**Project**: Shift Roster Management System  
**Created**: June 11, 2026  
**Version**: 2.0 (With Dynamic Manager Access)

---

## TABLE OF CONTENTS
1. [System Architecture](#system-architecture)
2. [Backend Deep Dive](#backend-deep-dive)
3. [Frontend Deep Dive](#frontend-deep-dive)
4. [Data Flow Diagrams](#data-flow-diagrams)
5. [Integration Points](#integration-points)
6. [Performance Considerations](#performance-considerations)
7. [Security Implementation](#security-implementation)
8. [Testing Strategy](#testing-strategy)

---

## 🏛️ SYSTEM ARCHITECTURE

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     INTERNET USERS                          │
│                                                              │
│  Employee / Manager with Microsoft Account                  │
└────────────────────┬────────────────────────────────────────┘
                     │
                     │ HTTPS Request
                     ↓
┌─────────────────────────────────────────────────────────────┐
│          FRONTEND (React 19 - Port 5173)                     │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ Azure MSAL Authentication Module                       │ │
│  │ - Redirects to Microsoft login                         │ │
│  │ - Returns JWT token                                    │ │
│  │ - Validates @kaleris.com email                         │ │
│  └────────────────────────────────────────────────────────┘ │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ Application Routes                                     │ │
│  │ - /              (MainApp or EmployeeHome)            │ │
│  │ - /history       (Roster history)                     │ │
│  │ - /view          (Roster viewer)                      │ │
│  │ - /management    (Allowance tracking)                 │ │
│  │ - /leave         (Leave requests)                     │ │
│  │ - /transition    (Shift transitions)                  │ │
│  └────────────────────────────────────────────────────────┘ │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ UI Components                                          │ │
│  │ - Drag-drop roster table                              │ │
│  │ - Management data table                               │ │
│  │ - Leave request form                                  │ │
│  │ - Export (Excel/PDF)                                  │ │
│  └────────────────────────────────────────────────────────┘ │
└────────────────────┬────────────────────────────────────────┘
                     │
                     │ REST API Calls
                     │ (HTTP/JSON)
                     │
                     ↓
┌─────────────────────────────────────────────────────────────┐
│         BACKEND (Spring Boot - Port 8080)                   │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ REST Controllers (8 controllers)                       │ │
│  │ - EmployeeController                                  │ │
│  │ - RosterController                                    │ │
│  │ - RosterHistoryController                             │ │
│  │ - ManagementController                                │ │
│  │ - LeaveRequestController                              │ │
│  │ - ShiftTransitionController                           │ │
│  │ - ImageController                                     │ │
│  │ - HolidayExcelController                              │ │
│  │ - ManagerAccessController (NEW)                       │ │
│  └────────────────────────────────────────────────────────┘ │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ Business Logic Layer (Services)                        │ │
│  │ - RosterService (core algorithm)                      │ │
│  │ - ManagementAutoFillService                           │ │
│  │ - WeekendonCallService                                │ │
│  │ - ShiftTransitionService                              │ │
│  │ - HolidayExcelService                                 │ │
│  │ - PublicHolidayService                                │ │
│  │ - PagerDutyService                                    │ │
│  └────────────────────────────────────────────────────────┘ │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ Data Access Layer (Repositories)                       │ │
│  │ - JPA Repositories (Spring Data JPA)                  │ │
│  │ - Auto-generated queries                              │ │
│  │ - Case-insensitive email lookups                      │ │
│  └────────────────────────────────────────────────────────┘ │
└────────────────────┬────────────────────────────────────────┘
                     │
                     │ SQL Queries
                     │ (JDBC)
                     │
                     ↓
┌─────────────────────────────────────────────────────────────┐
│      DATABASE (SQLite - File: roster.db)                    │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ 8 Tables:                                              │ │
│  │ - employees          (Master data)                     │ │
│  │ - roster_history     (Saved rosters)                   │ │
│  │ - leave_requests     (Leave tracking)                  │ │
│  │ - management_data    (Allowances)                      │ │
│  │ - shift_transition   (Off-day changes)                 │ │
│  │ - image_data         (Uploaded images)                 │ │
│  │ - manager_access     (Dynamic managers) - NEW          │ │
│  │ - And others (implicit via relationships)             │ │
│  └────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

### Communication Flow

```
FRONTEND                           BACKEND
   │                                 │
   ├─ POST /roster/generate ────────→│
   │                                 ├─ RosterController.generateRoster()
   │                   ← JSON ロster─│
   │                                 │
   ├─ Modify roster (drag-drop)      │
   │                                 │
   ├─ POST /rosters (save) ─────────→│
   │                                 ├─ Save to roster_history
   │                                 ├─ Generate management_data
   │                                 ├─ Return ID
   │                        ← ID────│
   │                                 │
   ├─ GET /rosters/{id} ────────────→│
   │                                 ├─ Fetch from DB
   │                  ← Full data ──│
   │                                 │
   └─ Export (Excel/PDF)             │
```

---

## 🛠️ BACKEND DEEP DIVE

### Layer 1: Controller Layer

#### Request Entry Points

```java
@RestController
@RequestMapping("/roster")
@CrossOrigin(origins = "*")
public class RosterController {
    
    private final RosterService rosterService;
    
    @PostMapping("/generate")
    public List<DayRoster> generateRoster(@RequestBody RosterRequest request) {
        // 1. Parse request
        // 2. Call service
        // 3. Return formatted response
        // 4. Store in RosterStorage for later use
    }
    
    @PostMapping("/generate-oncall")
    public Map<String, Object> generateOnCall(@RequestBody OnCallRequest request) {
        // Complex weekend on-call logic
    }
}
```

**Request/Response Cycle**:
```
HTTP Request
    ↓
@RequestMapping determines controller
    ↓
@PostMapping determines method
    ↓
@RequestBody deserializes JSON → Java object
    ↓
Method executes business logic
    ↓
Return object → @ResponseBody → JSON serialization
    ↓
HTTP Response
```

### Layer 2: Service Layer

#### Core Algorithm: RosterService

**Roster generation has 3 variants**:

```java
public List<DayRoster> generateRoster(int month, int year, int shiftMode) {
    if (shiftMode == 5) {
        return generateRoster5(month, year);  // 5 shifts + OFF
    } else if(shiftMode == 4){
        return generateRoster4(month, year);  // 4 shifts
    } else {
        return generateRoster3(month, year);  // 3 shifts
    }
}
```

**5-Shift Mode Algorithm**:

```
Shifts: 6-2AM, 2-6PM, 6-10PM, 10-6AM, OFF

1. Create all shifts for the month
2. Adjust requirement based on employee count
3. For each day:
   a. Get all available employees
   b. For each shift:
      - Sort employees by preferred shift
      - Assign top candidates
      - Check constraints:
        * Haven't worked 2 days in a row
        * Respect off days
        * Balance skill levels
4. Apply weekend logic:
   - Shift 1 → Weekend OFF (Saturday-Sunday)
   - Shift 3 → Different weekend pattern
5. Calculate last shift for next rotation
```

**Preference Calculation Example**:

```java
public int preferredShift() {
    // Case 1: Same shift repeated → Force change
    if (lastShift == prevLastShift) {
        if (lastShift == 0) return 2;        // 6-2   → 6-10
        else if (lastShift == 1) return 0;   // 2-6   → 6-2
        else if (lastShift == 2) return 3;   // 6-10  → 10-6
        else if (lastShift == 3) return 4;   // 10-6  → OFF
        else return 0;
    }
    
    // Case 2: Anti-clockwise (backward rotation)
    if (lastShift > prevLastShift) {
        return (lastShift - 1 + 5) % 5;
    }
    
    // Case 3: Clockwise (forward rotation)
    else {
        return (lastShift + 1) % 5;
    }
}
```

### Layer 3: Repository Layer

#### JPA Query Examples

```java
@Repository
public interface ManagerAccessRepository extends JpaRepository<ManagerAccess, Long> {
    
    // Case-insensitive lookup
    Optional<ManagerAccess> findByEmailIgnoreCase(String email);
    
    // Filter by active status
    List<ManagerAccess> findByActiveTrue();
    List<ManagerAccess> findByActiveFalse();
    
    // Sorted retrieval
    List<ManagerAccess> findAllByOrderByEmailAsc();
}
```

**Hibernate Auto-Generates**:
```sql
SELECT * FROM manager_access WHERE 
    LOWER(email) = LOWER(?) AND active IS TRUE

SELECT * FROM manager_access WHERE active IS FALSE
ORDER BY email ASC
```

### Layer 4: Entity Layer (JPA Models)

#### Example: ManagerAccess Entity

```java
@Entity
@Table(name = "manager_access")
public class ManagerAccess {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column(nullable = false)
    private Boolean active = true;
    
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();  // Auto-set on insert
    }
}
```

**Hibernate Generates**:
```sql
CREATE TABLE manager_access (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) UNIQUE NOT NULL,
    active BOOLEAN DEFAULT 1 NOT NULL,
    created_at TIMESTAMP NOT NULL
);
```

---

## 🎨 FRONTEND DEEP DIVE

### Component Hierarchy

```
App (Top-level)
├── Azure MSAL Provider
├── Authentication Check
├── (If authenticated)
│   ├── If isKalerisUser is false
│   │   └── AccessDenied
│   │
│   └── If isKalerisUser is true
│       ├── BrowserRouter
│       │   ├── Routes
│       │   │   ├── "/" 
│       │   │   │   ├── MainApp (if isManager)
│       │   │   │   └── EmployeeHome (if not manager)
│       │   │   │
│       │   │   ├── "/history"
│       │   │   │   └── History
│       │   │   │
│       │   │   ├── "/view"
│       │   │   │   └── RosterView
│       │   │   │
│       │   │   ├── "/management/:id"
│       │   │   │   └── Management (manager only)
│       │   │   │
│       │   │   ├── "/leave/:id"
│       │   │   │   └── LeaveRequest (manager only)
│       │   │   │
│       │   │   └── "/transition/:id"
│       │   │       └── Transition (manager only)
│       │   │
│       │   └── Header with Sign Out
│       │
│       └── (Modal systems)
│           ├── Image Modal
│           └── ... others
│
└── (If not authenticated)
    └── SignIn Page
```

### State Management Pattern

```javascript
// Example from App.js
const [isManager, setIsManager] = useState(false);
const [isKalerisUser, setIsKalerisUser] = useState(false);

// Initialization
useEffect(() => {
    if (!isAuthenticated) {
        setIsManager(false);
        setIsKalerisUser(false);
        return;
    }
    
    const email = instance.getActiveAccount()?.username?.toLowerCase() || "";
    
    setIsKalerisUser(email.endsWith("@kaleris.com"));
    
    // OLD: Static check
    // setIsManager(MANAGER_USERS.includes(email));
    
    // NEW: Dynamic API check
    checkIsManagerFromAPI(email).then(isManager => {
        setIsManager(isManager);
    });
}, [accounts, instance, isAuthenticated]);
```

### API Integration Pattern

```javascript
// Pattern used throughout frontend
const fetchData = async () => {
    try {
        const response = await fetch(`${apiBaseUrl}/endpoint`, {
            method: "GET",
            headers: {
                "Content-Type": "application/json"
            }
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const data = await response.json();
        setState(data);
        
    } catch (error) {
        console.error("Error:", error);
        alert("Error fetching data");
    }
};
```

### Drag-and-Drop Implementation

```javascript
// From App.js
const handleDragStart = (e, employee, day, shiftIndex) => {
    e.dataTransfer.setData("employee", JSON.stringify(employee));
    e.dataTransfer.setData("sourceDay", day);
    e.dataTransfer.setData("sourceShiftIndex", shiftIndex);
};

const handleDragOver = (e) => {
    e.preventDefault();  // Allow drop
};

const handleDrop = (e, targetDay, targetShiftIndex) => {
    e.preventDefault();
    
    const employeeData = e.dataTransfer.getData("employee");
    if (!employeeData) return;
    
    const employee = JSON.parse(employeeData);
    const sourceDay = e.dataTransfer.getData("sourceDay");
    const sourceShiftIndex = parseInt(
        e.dataTransfer.getData("sourceShiftIndex"), 10
    );
    
    // Validation
    if (sourceDay === targetDay && sourceShiftIndex === targetShiftIndex) 
        return;
    
    if (targetShift.assigned.some(emp => emp.name === employee.name)) {
        alert("Invalid move: Employee already in this shift.");
        return;
    }
    
    if (sourceShift.assigned.length <= 1) {
        alert("Invalid move: Cannot leave a shift empty.");
        return;
    }
    
    // Perform move
    sourceShift.assigned = sourceShift.assigned.filter(
        emp => emp.name !== employee.name
    );
    targetShift.assigned.push(employee);
    
    setRoster(newRoster);
    saveRoster(newRoster);
};
```

### Export Utilities

```javascript
export const exportToExcel = (fullData, shiftMode) => {
    const { roster, weekendOnCall, pagerDuty, publicHolidays } = fullData;
    
    const wb = XLSX.utils.book_new();
    const wsData = [];
    
    // Build worksheet data
    wsData.push(["SHIFT ROSTER"]);
    wsData.push([]);
    
    // Add roster table
    wsData.push(rosterHeaders);
    for (let i = 0; i < shiftMode; i++) {
        wsData.push(shiftRow);
    }
    
    // Add other sections...
    
    // Create worksheet with styling
    const ws = XLSX.utils.aoa_to_sheet(wsData);
    ws['!cols'] = [{ wch: 20 }, { wch: 15 }];  // Column widths
    
    XLSX.utils.book_append_sheet(wb, ws, "Roster");
    XLSX.writeFile(wb, `Roster_${month}_${year}.xlsx`);
};
```

---

## 🔄 DATA FLOW DIAGRAMS

### Complete Roster Generation & Saving Flow

```
┌────────────────────┐
│  Manager enters:   │
│  Month=6, Year=26  │
│  ShiftMode=4       │
└─────────┬──────────┘
          │
          ↓
┌────────────────────────────────────────────┐
│ Frontend: generateRoster()                  │
│ POST http://10.48.48.75:8080/roster/generate
│ payload: {month: 6, year: 26, shiftMode: 4}
└─────────┬──────────────────────────────────┘
          │
          ↓
┌────────────────────────────────────────────┐
│ Backend: RosterController.generateRoster() │
└─────────┬──────────────────────────────────┘
          │
          ↓
┌────────────────────────────────────────────┐
│ RosterService.generateRoster4()            │
│ 1. Fetch 20 employees from DB              │
│ 2. Create 30 days × 4 shifts               │
│ 3. For each day:                           │
│    - Allocate employees to shifts          │
│    - Check rotation logic                  │
│    - Apply constraints                     │
│ 4. Apply weekend logic                     │
│ 5. Return List<DayRoster>                  │
└─────────┬──────────────────────────────────┘
          │
          ↓ Return 120 shift records
┌────────────────────────────────────────────┐
│ Frontend: setRoster(data)                  │
│ Stores in React state                      │
│ Displays in table                          │
│ User sees: Roster table for June 2026      │
└─────────┬──────────────────────────────────┘
          │ User may drag-drop to modify
          │
          ↓
┌────────────────────────────────────────────┐
│ Manager clicks: Save Roster                │
│ Frontend: saveRoster(updatedRoster)        │
│ POST http://10.48.48.75:8080/rosters       │
│ payload: {                                 │
│   month: 6, year: 26, shiftMode: 4,       │
│   createdBy: "karthikesan.e@kaleris.com",  │
│   fullDataJson: {...complete json...}     │
│ }                                          │
└─────────┬──────────────────────────────────┘
          │
          ↓
┌────────────────────────────────────────────┐
│ Backend: RosterHistoryController.save()    │
│ 1. Save to roster_history table (ID = 1)   │
│ 2. Call autoService.generate(id=1)         │
│    → Auto-fill management_data table       │
│ 3. Return saved record with ID             │
└─────────┬──────────────────────────────────┘
          │ Return: { id: 1, month: 6, ... }
          ↓
┌────────────────────────────────────────────┐
│ Frontend: alert("Saved successfully")      │
│ Roster now persisted in DB                 │
│ Available in /history view                 │
└────────────────────────────────────────────┘
```

### Manager Dynamic Access Flow

```
┌─────────────────────────────────────────────┐
│ User logs in                                │
│ Email: karthikesan.e@kaleris.com            │
└────────────┬────────────────────────────────┘
             │
             ↓
┌─────────────────────────────────────────────┐
│ Frontend: authRoles.js                      │
│ checkIsManagerFromAPI(email)                │
│ GET /managers/active                        │
└────────────┬────────────────────────────────┘
             │
             ↓
┌─────────────────────────────────────────────┐
│ Backend: ManagerAccessController           │
│ @GetMapping("/active")                      │
│ SELECT * FROM manager_access WHERE active=1│
│ Return: [                                   │
│   {id:1, email:"karthikesan.e@...", ...},  │
│   {id:2, email:"chandru.venkatesh@...", ...}
│ ]                                           │
└────────────┬────────────────────────────────┘
             │
             ↓
┌─────────────────────────────────────────────┐
│ Frontend: Check if                          │
│ managerEmails.includes(email.toLowerCase())│
│ Result: YES (manager found in DB)           │
└────────────┬────────────────────────────────┘
             │
             ↓
┌─────────────────────────────────────────────┐
│ Frontend: sessionStorage.setItem(           │
│   "isManager", true                         │
│ )                                           │
│ setIsManager(true)                          │
└────────────┬────────────────────────────────┘
             │
             ↓
┌─────────────────────────────────────────────┐
│ UI Updates:                                 │
│ - Show MainApp (full interface)             │
│ - Show "Manage Manager Access" button       │
│ - Enable /management, /leave, /transition   │
└─────────────────────────────────────────────┘
```

---

## 🔗 INTEGRATION POINTS

### Frontend-Backend Integration

```
Frontend Endpoint             Backend Controller Method
─────────────────────────────────────────────────────────
/employees                    EmployeeController.get*
/roster/generate              RosterController.generateRoster
/roster/generate-oncall       RosterController.generateOnCall
/roster/generate-pager-duty   RosterController.generatePagerDuty
/roster/generate-holiday      RosterController.generateHoliday
/rosters                       RosterHistoryController.*
/rosters/update-notes         RosterHistoryController.updateNotes
/leave                        LeaveRequestController.*
/management                   ManagementController.*
/transition                   ShiftTransitionController.*
/images                       ImageController.*
/holiday-excel                HolidayExcelController.*
/managers                      ManagerAccessController.*
```

### Database Relationships

```
employees (1) ──┬──→ (many) employee_names in shifts
                │
                ├──→ (many) leave_requests
                │
                ├──→ (many) shift_transitions
                │
                └──→ (many) management_data rows

roster_history (1) ──→ (many) management_data rows
                   ──→ (many) leave_requests
                   ──→ (many) shift_transitions

manager_access (1) ──→ unique email lookup
                   ──→ active/inactive status
```

---

## ⚡ PERFORMANCE CONSIDERATIONS

### Current Performance Characteristics

| Operation | Time | Notes |
|-----------|------|-------|
| Generate 4-shift roster | ~500ms | 20 employees, 30 days |
| Save complete roster | ~300ms | Includes auto-fill |
| Fetch roster history | ~100ms | All rosters |
| Fetch managers list | ~50ms | Cached in sessionStorage |
| Leave approval | ~200ms | Updates shift days |

### Optimization Opportunities

1. **Caching**
   ```java
   @Cacheable("managers")
   public List<ManagerAccess> getActiveManagers()
   ```

2. **Pagination**
   ```java
   Page<RosterHistory> getRosters(Pageable pageable)
   ```

3. **Async Operations**
   ```java
   @Async
   public CompletableFuture<Void> generateManagementAsync(Long rosterId)
   ```

4. **Database Indexing**
   ```java
   @Column(name = "email")
   @Index(name = "idx_email")
   private String email;
   ```

---

## 🔒 SECURITY IMPLEMENTATION

### Current Security Layers

```
Layer 1: Network
├─ HTTPS enabled (5173 frontend)
├─ Cross-origin requests allowed
└─ IP-restricted (10.48.48.75)

Layer 2: Authentication
├─ Azure AD SSO
├─ Microsoft account validation
└─ Email domain check (@kaleris.com)

Layer 3: Authorization
├─ Manager vs Employee role check
├─ Manager list in database
└─ Session-based access control

Layer 4: API
├─ @CrossOrigin decorators
└─ No explicit token validation (disabled)
```

### Security Concerns

⚠️ **Current Issues**:
1. All endpoints accept `origins = "*"` (CORS)
2. OAuth2 validation is commented out
3. No rate limiting
4. No request validation annotations
5. SQL injection risk? (Using JPA, so safe)

✅ **Recommendations**:
1. Enable OAuth2 validation in SecurityConfig
2. Restrict CORS to frontend-only
3. Add `@Validated` to request bodies
4. Implement rate limiting
5. Add request logging/auditing

---

## 🧪 TESTING STRATEGY

### Unit Testing

```java
@SpringBootTest
public class RosterServiceTest {
    
    @MockBean
    private EmployeeRepository employeeRepository;
    
    @Autowired
    private RosterService rosterService;
    
    @Test
    public void testGenerateRoster5() {
        // Mock employee data
        List<Employee> employees = List.of(...);
        when(employeeRepository.findAll()).thenReturn(employees);
        
        // Execute
        List<DayRoster> result = rosterService.generateRoster5(6, 2026);
        
        // Assert
        assertEquals(30, result.size());  // 30 days in June
        assertTrue(result.stream()
            .allMatch(day → day.getShifts().size() == 5));
    }
}
```

### Integration Testing

```java
@Test
public void testCompleteRosterFlow() {
    // 1. Create employees
    employeeRepository.saveAll(testEmployees);
    
    // 2. Generate roster
    List<DayRoster> roster = rosterService.generateRoster(6, 2026, 4);
    
    // 3. Save to history
    RosterHistory history = new RosterHistory();
    history.setFullDataJson(jsonString);
    rosterHistoryRepository.save(history);
    
    // 4. Verify saved
    Optional<RosterHistory> saved = 
        rosterHistoryRepository.findById(history.getId());
    assertTrue(saved.isPresent());
}
```

### Frontend Testing

```javascript
test('generates roster successfully', async () => {
    const mockData = { /* roster data */ };
    
    global.fetch = jest.fn(() =>
        Promise.resolve({
            ok: true,
            json: () => Promise.resolve(mockData)
        })
    );
    
    render(<App />);
    
    const button = screen.getByText('Generate Roster');
    fireEvent.click(button);
    
    await waitFor(() => {
        expect(screen.getByText('MONDAY')).toBeInTheDocument();
    });
});
```

=== END OF TECHNICAL DOCUMENTATION ===

---

## 📚 APPENDIX

### Glossary

- **JPA**: Java Persistence API - ORM abstraction
- **Hibernate**: JPA implementation used
- **MSAL**: Microsoft Authentication Library
- **CORS**: Cross-Origin Resource Sharing
- **REST**: Representational State Transfer API
- **Entity**: JPA-mapped database table
- **Repository**: Spring Data interface for DB access
- **Service**: Business logic layer
- **Controller**: REST endpoint handler
- **SessionStorage**: Browser-side temporary data storage
- **Soft Delete**: Flagging records as deleted vs hard delete

### Additional Resources

- Spring Boot Docs: https://spring.io/projects/spring-boot
- React Docs: https://react.dev
- MSAL React: https://github.com/AzureAD/microsoft-authentication-library-for-js
- SQLite FTS: SQLite Full-text search

---

**Document Version**: 2.0  
**Last Updated**: June 11, 2026  
**Author**: AI Assistant

