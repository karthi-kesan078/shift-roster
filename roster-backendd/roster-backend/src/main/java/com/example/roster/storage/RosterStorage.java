package com.example.roster.storage;

import com.example.roster.model.DayRoster;
import java.util.List;

public class RosterStorage {

    private static List<DayRoster> roster;

    public static void setRoster(List<DayRoster> r) {
        roster = r;
    }

    public static List<DayRoster> getRoster() {
        return roster;
    }
}
