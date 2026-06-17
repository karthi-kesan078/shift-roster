package com.example.roster.controller;

import com.example.roster.model.*;
import com.example.roster.service.NMonthRosterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/generate-n-months")
@CrossOrigin(origins = "*")
public class NMonthRosterController {

    private final NMonthRosterService nMonthRosterService;

    @Autowired
    public NMonthRosterController(NMonthRosterService nMonthRosterService) {
        this.nMonthRosterService = nMonthRosterService;
    }

    /**
     * NEW ENDPOINT: Generate N-month rosters WITHOUT saving
     * Returns generated data for frontend review/editing
     */
    @PostMapping("/generate-only")
    public ResponseEntity<?> generateRostersOnly(
            @RequestBody NMonthRosterRequest request,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail
    ) {

        try {

            // ===== VALIDATION =====
            if (request.getStartMonth() < 1 || request.getStartMonth() > 12) {
                return ResponseEntity.badRequest().body(
                        new NMonthGeneratedResponse(
                                false,
                                "Invalid start month. Must be between 1 and 12.",
                                null
                        )
                );
            }

            if (request.getNumberOfMonths() < 1 || request.getNumberOfMonths() > 12) {
                return ResponseEntity.badRequest().body(
                        new NMonthGeneratedResponse(
                                false,
                                "Invalid number of months. Must be between 1 and 12.",
                                null
                        )
                );
            }

            if (request.getShiftMode() < 3 || request.getShiftMode() > 5) {
                return ResponseEntity.badRequest().body(
                        new NMonthGeneratedResponse(
                                false,
                                "Invalid shift mode. Must be 3, 4, or 5.",
                                null
                        )
                );
            }

            if (request.getSaturdayTeam() == null || request.getSaturdayTeam().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                        new NMonthGeneratedResponse(
                                false,
                                "Saturday team is required.",
                                null
                        )
                );
            }

            if (request.getSundayTeam() == null || request.getSundayTeam().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                        new NMonthGeneratedResponse(
                                false,
                                "Sunday team is required.",
                                null
                        )
                );
            }

            if (request.getPagerManager1() == null || request.getPagerManager1().trim().isEmpty() ||
                    request.getPagerManager2() == null || request.getPagerManager2().trim().isEmpty() ||
                    request.getPagerManager3() == null || request.getPagerManager3().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                        new NMonthGeneratedResponse(
                                false,
                                "All pager duty managers are required.",
                                null
                        )
                );
            }

            // ===== GENERATION =====
            System.out.println("🚀 Starting N-Month Roster Generation (WITHOUT saving)");
            System.out.println("   Months: " + request.getStartMonth() + "/" + request.getStartYear() +
                    " for " + request.getNumberOfMonths() + " months");
            System.out.println("   Shift Mode: " + request.getShiftMode());
            System.out.println("   Saturday Team: " + request.getSaturdayTeam());
            System.out.println("   Sunday Team: " + request.getSundayTeam());

            List<GeneratedNMonthData> generatedMonths = nMonthRosterService.generateRostersOnlyForNMonths(request);

            NMonthGeneratedResponse response = new NMonthGeneratedResponse(
                    true,
                    "Successfully generated rosters for " + generatedMonths.size() + " months.",
                    generatedMonths
            );

            System.out.println("✅ N-Month Roster Generation Complete!");
            System.out.println("   Total months generated: " + generatedMonths.size());

            return ResponseEntity.status(HttpStatus.OK).body(response);

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    new NMonthGeneratedResponse(
                            false,
                            "Error generating rosters: " + e.getMessage(),
                            null
                    )
            );
        }
    }

    /**
     * NEW ENDPOINT: Save pre-generated rosters to database
     * Called AFTER user has reviewed and editing generated rosters
     */
    @PostMapping("/save-generated")
    public ResponseEntity<?> saveGeneratedRosters(
            @RequestBody List<GeneratedNMonthData> generatedMonths,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail
    ) {

        try {

            System.out.println("💾 Starting save operation for " + (generatedMonths != null ? generatedMonths.size() : 0) + " months");

            if (generatedMonths == null || generatedMonths.isEmpty()) {
                return ResponseEntity.badRequest().body(
                        new NMonthRosterResponse(
                                false,
                                "No rosters provided to save.",
                                null,
                                0
                        )
                );
            }

            List<Long> savedRosterIds = nMonthRosterService.saveGeneratedRostersForNMonths(
                    generatedMonths,
                    userEmail
            );

            NMonthRosterResponse response = new NMonthRosterResponse(
                    true,
                    "Successfully saved rosters for " + savedRosterIds.size() + " months.",
                    savedRosterIds,
                    savedRosterIds.size()
            );

            System.out.println("✅ Save operation complete!");
            System.out.println("   Saved IDs: " + savedRosterIds);

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {

            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    new NMonthRosterResponse(
                            false,
                            "Error saving rosters: " + e.getMessage(),
                            null,
                            0
                    )
            );
        }
    }
}




