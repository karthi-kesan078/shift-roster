package com.example.roster.controller;

import com.example.roster.model.ManagementData;
import com.example.roster.repository.ManagementDataRepository;
import org.springframework.web.bind.annotation.*;
import com.example.roster.service.ManagementAutoFillService;

import java.util.List;

@RestController
@RequestMapping("/management")
@CrossOrigin(origins = "*")
public class ManagementController {

    private final ManagementDataRepository repo;
    private final ManagementAutoFillService autoService;

    public ManagementController(
        ManagementDataRepository repository,
        ManagementAutoFillService autoService
    ) {
        this.repo = repository;
        this.autoService = autoService;
    }

    // SAVE
    @PostMapping
    public List<ManagementData> save(@RequestBody List<ManagementData> data) {

        if (!data.isEmpty()) {

            Long rosterId = data.get(0).getRosterId();
            String half = data.get(0).getHalf();

            //  DELETE OLD DATA FOR SAME HALF
            repo.deleteAll(repo.findByRosterIdAndHalf(rosterId, half));
        }

        return repo.saveAll(data);
    }

    // LOAD
    @GetMapping("/{rosterId}/{half}")
    public List<ManagementData> get(
        @PathVariable Long rosterId,
        @PathVariable String half) {

        return repo.findByRosterIdAndHalf(rosterId, half);
    }
    @PostMapping("/generate/{rosterId}")
    public void generate(
        @PathVariable Long rosterId
    ) throws Exception {

        autoService.generate(rosterId);
    }
}
