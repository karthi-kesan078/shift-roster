package com.example.roster.controller;

import com.example.roster.model.RosterFullData;
import com.example.roster.model.RosterHistory;
import com.example.roster.model.DayRoster;
import com.example.roster.repository.RosterHistoryRepository;
import com.example.roster.storage.RosterStorage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;
import java.util.Map;
import com.example.roster.service.ManagementAutoFillService;
//import com.example.roster.service.ShiftTransitionService;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/rosters")
@CrossOrigin(origins = "*")
public class RosterHistoryController {

    private final RosterHistoryRepository repository;
    private final ManagementAutoFillService autoService;
   // private final ShiftTransitionService transitionService;

    @Autowired
    public RosterHistoryController(
        RosterHistoryRepository repository,
        ManagementAutoFillService autoService
       // ShiftTransitionService transitionService
    ) {

        this.repository = repository;
        this.autoService = autoService;
      //  this.transitionService = transitionService;
    }

    //  SAVE FULL DATA (roster + oncall + pager + holiday)
    @PostMapping
    public ResponseEntity<?> saveRoster(
        @RequestBody RosterHistory rosterHistory) throws Exception {

        // Validate shiftMode
        if (rosterHistory.getShiftMode() != 3 &&
            rosterHistory.getShiftMode() != 4 &&
            rosterHistory.getShiftMode() != 5) {

            return ResponseEntity.badRequest().body("Invalid shiftMode. Must be 3, 4 or 5.");
        }

        //  Validate fullDataJson instead of rosterJson
        // Validate fullDataJson
        if (rosterHistory.getFullDataJson() == null || rosterHistory.getFullDataJson().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("fullDataJson cannot be empty.");
        }

        RosterHistory saved =
            repository.save(rosterHistory);

        try {

            autoService.generate(
                saved.getId()
            );

        } catch (Exception e) {

            System.out.println(
                "Management generation skipped: "
                    + e.getMessage()
            );
        }

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(saved);
    }

    //  GET ALL HISTORY
    @GetMapping
    public List<RosterHistory> getAllRosters() {
        return repository.findAll();
    }

    //  GET FULL DATA BY ID
    @GetMapping("/{id}")
    public RosterFullData getFullRoster(@PathVariable Long id) throws Exception {

        RosterHistory history = repository.findById(id).orElseThrow();

        ObjectMapper mapper = new ObjectMapper();

        return mapper.readValue(history.getFullDataJson(), RosterFullData.class);
    }
    @PutMapping("/update-notes")
    public ResponseEntity<?> updateNotes(@RequestBody Map<String, Object> request) {

        Long id = Long.valueOf(request.get("id").toString());
        Map<String, Object> notes = (Map<String, Object>) request.get("notes");

        Optional<RosterHistory> optional = repository.findById(id);

        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Roster not found");
        }

        try {
            RosterHistory history = optional.get();

            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> fullData =
                mapper.readValue(history.getFullDataJson(), Map.class);

            // UPDATE NOTES
            fullData.put("notes", notes);

            history.setFullDataJson(mapper.writeValueAsString(fullData));

            repository.save(history);

            return ResponseEntity.ok("Notes updated");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error updating notes");
        }
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRoster(@PathVariable Long id) {

        if (!repository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Roster not found");
        }

        repository.deleteById(id);

        return ResponseEntity.ok("Deleted successfully");
    }

    // ===== FIX 2: SAVE CURRENT ROSTER TO DATABASE AFTER MANUAL EDITS =====
    @PostMapping("/save-current-roster")
    public ResponseEntity<?> saveCurrentRoster(@RequestBody Map<String, Object> request) throws Exception {

        try {
            System.out.println("💾 Saving current roster from RosterStorage...");

            List<DayRoster> roster = RosterStorage.getRoster();
            if (roster == null || roster.isEmpty()) {
                return ResponseEntity.badRequest()
                    .body("No roster in storage. Generate roster first.");
            }

            Integer month = (Integer) request.get("month");
            Integer year = (Integer) request.get("year");
            Integer shiftMode = (Integer) request.get("shiftMode");
            String createdBy = (String) request.getOrDefault("createdBy", "system@kaleris.com");

            if (month == null || year == null || shiftMode == null) {
                return ResponseEntity.badRequest()
                    .body("month, year, and shiftMode are required");
            }

            if (shiftMode != 3 && shiftMode != 4 && shiftMode != 5) {
                return ResponseEntity.badRequest()
                    .body("Invalid shiftMode. Must be 3, 4, or 5.");
            }

            System.out.println("   Month: " + month + "/" + year);
            System.out.println("   Shift Mode: " + shiftMode);
            System.out.println("   Total days in roster: " + roster.size());

            // Create full data with current roster from RosterStorage
            RosterFullData fullData = new RosterFullData();
            fullData.setRoster(roster);
            fullData.setWeekendOnCall(new java.util.HashMap<>());
            fullData.setPagerDuty(new java.util.ArrayList<>());
            fullData.setPublicHolidays(new java.util.ArrayList<>());
            fullData.setNotes(new java.util.HashMap<>());

            ObjectMapper mapper = new ObjectMapper();
            String fullDataJson = mapper.writeValueAsString(fullData);

            // Create roster history record
            RosterHistory history = new RosterHistory();
            history.setMonth(month);
            history.setYear(year);
            history.setShiftMode(shiftMode);
            history.setCreatedBy(createdBy);
            history.setFullDataJson(fullDataJson);

            System.out.println("   Saving to database...");
            RosterHistory saved = repository.save(history);

            System.out.println("✅ Roster saved with ID: " + saved.getId());

            // Generate management data
            try {
                System.out.println("   Generating management data...");
                autoService.generate(saved.getId());
                System.out.println("✅ Management data generated");
            } catch (Exception e) {
                System.out.println("⚠️  Management generation skipped: " + e.getMessage());
            }

            Map<String, Object> response = new java.util.LinkedHashMap<>();
            response.put("success", true);
            response.put("message", "Roster saved successfully");
            response.put("rosterId", saved.getId());
            response.put("month", month);
            response.put("year", year);

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {
            System.out.println("❌ Error saving roster: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error saving roster: " + e.getMessage());
        }
    }
}
