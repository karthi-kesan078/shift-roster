package com.example.roster.repository;

import com.example.roster.model.ShiftTransition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShiftTransitionRepository
    extends JpaRepository<ShiftTransition, Long> {

    List<ShiftTransition>
    findByRosterId(Long rosterId);

    void deleteByRosterId(Long rosterId);
}
