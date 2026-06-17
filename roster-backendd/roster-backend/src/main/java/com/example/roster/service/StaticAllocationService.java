package com.example.roster.service;

import com.example.roster.model.Employee;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class StaticAllocationService {

    /**
     * Get shift mapping for 3-Shift Mode Static Allocation
     * 
     * Mapping:
     * Backend 0 → Backend 2  (UI Shift 1 → UI Shift 3)
     * Backend 1 → Backend 0  (UI Shift 2 → UI Shift 1)
     * Backend 2 → Backend 1  (UI Shift 3 → UI Shift 2)
     */
    public Map<Integer, Integer> getShiftMapping3Shift() {
        Map<Integer, Integer> mapping = new HashMap<>();
        mapping.put(0, 2);
        mapping.put(1, 0);
        mapping.put(2, 1);
        return mapping;
    }

    /**
     * Get shift mapping for 4-Shift Mode Static Allocation
     *
     * Mapping:
     * Backend 0 → Backend 3  (UI Shift 1 → UI Shift 4)
     * Backend 1 → Backend 0  (UI Shift 2 → UI Shift 1)
     * Backend 2 → Backend 1  (UI Shift 3 → UI Shift 2)
     * Backend 3 → Backend 2  (UI Shift 4 → UI Shift 3)
     */
    public Map<Integer, Integer> getShiftMapping4Shift() {
        Map<Integer, Integer> mapping = new HashMap<>();
        mapping.put(0, 3);
        mapping.put(1, 0);
        mapping.put(2, 1);
        mapping.put(3, 2);
        return mapping;
    }

    /**
     * Apply static allocation mapping to get new shift for an employee
     */
    public int getNewShift(int currentShift, Map<Integer, Integer> shiftMapping) {
        return shiftMapping.getOrDefault(currentShift, 0);
    }
}

