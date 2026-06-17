package com.example.roster.repository;

import com.example.roster.model.RosterHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface RosterHistoryRepository extends JpaRepository<RosterHistory, Long> {

    // ===== FIX 4: Query methods for N-Month roster loading =====

    /**
     * Find a roster by specific month and year
     * Used to retrieve previously saved roster for N-Month carry-forward
     */
    Optional<RosterHistory> findByMonthAndYear(int month, int year);

    /**
     * Find all rosters for a specific year, ordered by month
     * Used for N-Month queries and historical analysis
     */
    List<RosterHistory> findByYearOrderByMonthAsc(int year);

    /**
     * Find latest roster for a month across any year
     * Used as fallback for finding previous month's roster
     */
    Optional<RosterHistory> findTopByMonthOrderByYearDescIdDesc(int month);
}
