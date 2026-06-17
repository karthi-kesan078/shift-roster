package com.example.roster.controller;

import com.example.roster.model.Employee;
import com.example.roster.model.ShiftTransition;

import com.example.roster.repository.EmployeeRepository;
import com.example.roster.repository.ShiftTransitionRepository;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/transition")
@CrossOrigin(origins = "*")
public class ShiftTransitionController {

    private final ShiftTransitionRepository transitionRepo;

    private final EmployeeRepository employeeRepo;

    public ShiftTransitionController(

        ShiftTransitionRepository transitionRepo,

        EmployeeRepository employeeRepo
    ) {

        this.transitionRepo = transitionRepo;

        this.employeeRepo = employeeRepo;
    }

    /*
     * GET SAVED TRANSITIONS
     */

    @GetMapping("/{rosterId}")
    public List<ShiftTransition> getTransitions(

        @PathVariable Long rosterId
    ) {

        return transitionRepo.findByRosterId(
            rosterId
        );
    }

    /*
     * ELIGIBLE EMPLOYEES
     */

    @GetMapping("/eligible/{rosterId}")
    public List<Employee> getEligibleEmployees(

        @PathVariable Long rosterId
    ) {

        return employeeRepo.findAll()

            .stream()

            .filter(emp ->

                emp.getOff1() != null

                    &&

                    emp.getOff2() != null
            )

            .collect(Collectors.toList());
    }

    /*
     * ADD TRANSITION
     */

    @PostMapping("/add")
    public ShiftTransition addTransition(

        @RequestBody ShiftTransition t
    ) {

        return transitionRepo.save(t);
    }

    /*
     * DELETE TRANSITION
     */

    @DeleteMapping("/{id}")
    public void deleteTransition(

        @PathVariable Long id
    ) {

        transitionRepo.deleteById(id);
    }
}
