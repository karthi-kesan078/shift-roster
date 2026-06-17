package com.example.roster.repository;

import com.example.roster.model.ManagementData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ManagementDataRepository
    extends JpaRepository<ManagementData, Long> {

    List<ManagementData> findByRosterIdAndHalf(
        Long rosterId,
        String half
    );

    void deleteByRosterIdAndHalf(
        Long rosterId,
        String half
    );
}
