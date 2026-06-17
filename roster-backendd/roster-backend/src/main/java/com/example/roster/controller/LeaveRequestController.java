package com.example.roster.controller;

import com.example.roster.model.LeaveRequest;
import com.example.roster.model.ManagementData;
import com.example.roster.repository.LeaveRequestRepository;
import com.example.roster.repository.ManagementDataRepository;
import com.example.roster.service.ManagementAutoFillService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/leave")
@CrossOrigin(origins = "*")
public class LeaveRequestController {

    private final LeaveRequestRepository repository;

    private final ManagementAutoFillService autoService;

    private final ManagementDataRepository managementRepo;

    public LeaveRequestController(
        LeaveRequestRepository repository,
        ManagementAutoFillService autoService,
        ManagementDataRepository managementRepo
    ) {

        this.repository = repository;
        this.autoService = autoService;
        this.managementRepo = managementRepo;
    }

    // ===== SAVE =====
    @PostMapping
    public LeaveRequest save(
        @RequestBody LeaveRequest request
    ) {

        return repository.save(request);
    }

    // ===== GET =====
    @GetMapping("/{rosterId}")
    public List<LeaveRequest> get(
        @PathVariable Long rosterId
    ) {

        return repository.findByRosterId(rosterId);
    }

    // ===== UPDATE STATUS =====
    @PutMapping("/{id}")
    public LeaveRequest update(
        @PathVariable Long id,
        @RequestBody LeaveRequest updated
    ) throws Exception {

        LeaveRequest existing =
            repository.findById(id).orElseThrow();

        existing.setStatus(updated.getStatus());

        LeaveRequest saved =
            repository.save(existing);

        // ===== LEAVE APPROVED =====
        if ("APPROVED".equalsIgnoreCase(
            saved.getStatus()
        )) {

            String[] parts =
                saved.getLeaveDate().split("-");

            int leaveDate =
                Integer.parseInt(parts[2]);

            String half =
                leaveDate <= 15
                    ? "FIRST"
                    : "SECOND";

            List<ManagementData> rows =
                managementRepo.findByRosterIdAndHalf(
                    saved.getRosterId(),
                    half
                );

            for (ManagementData m : rows) {

                if (m.getEmployeeName()
                    .equalsIgnoreCase(
                        saved.getEmployeeName()
                    )) {

                    int current =
                        m.getShiftDays();

                    if (current > 0) {

                        m.setShiftDays(
                            current - 1
                        );

                        managementRepo.save(m);

                        System.out.println(
                            "SHIFT DAY REDUCED"
                        );
                    }

                    break;
                }
            }
        }

        return saved;
    }
}
