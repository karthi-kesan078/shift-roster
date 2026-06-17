package com.example.roster.model;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.*;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Entity
@Table(name = "employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String primaryRole;

    private String skillLevel;

    private String off1;

    private String off2;

    private int lastShift;

    private int prevLastShift;

    private String previousOff1;

    private String previousOff2;

    @ElementCollection
    private Set<String> secondaryRoles;

    // ===== Constructors =====
    public Employee() {}

    public Employee(String name, String primaryRole, Set<String> secondaryRoles,
                    int lastShift, int prevLastShift, String skillLevel) {
        this.name = name;
        this.primaryRole = primaryRole.toUpperCase();
        this.secondaryRoles = secondaryRoles;
        this.lastShift = lastShift;
        this.prevLastShift = prevLastShift;
        this.skillLevel = skillLevel.toUpperCase();
    }

    // ===== Getters & Setters =====
    public Long getId() { return id; }
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)

    public void setId(Long id) {
        this.id = id;
    }

    public int preferredShift() {

        // Case 1: same shift repeated → force change
        if (lastShift == prevLastShift) {

            if (lastShift == 0) return 2;
            else if (lastShift == 1) return 0;
            else if (lastShift == 2) return 3;
            else if (lastShift == 3) return 4;
            else return 0; // fallback
        }

        // Case 2: normal rotation logic

        // Anti-clockwise
        if (lastShift > prevLastShift) {

            if (lastShift == 1) return 0;

            if (prevLastShift == 3 && lastShift == 4) {
                return 3; // special case
            }

            return ((lastShift - 1 + 5) % 5)==1?2:(lastShift - 1 + 5) % 5;
        }

        // Clockwise
        else {

            if (lastShift == 0) return 2;

            return ((lastShift + 1) % 5)==1?0:(lastShift + 1) % 5;
        }
    }

    public int preferredShiftFor4() {

        int totalShifts = 4;

        // Normalize (if somehow 4 comes, treat as 3)
        int last = (lastShift == 4) ? 3 : lastShift;
        int prev = (prevLastShift == 4) ? 3 : prevLastShift;

        // ===== CASE 1: Same shift repeated =====
        if (last == prev) {

            // Force change (anti-clockwise jump)
            return (last - 1 + totalShifts) % totalShifts;
        }

        // ===== CASE 2: Anti-clockwise =====
        if (last > prev) {

            return (last - 1 + totalShifts) % totalShifts;
        }

        // ===== CASE 3: Clockwise =====
        else {

            return (last + 1) % totalShifts;
        }

    }
    public int preferredShiftFor3() {

        int totalShifts = 3;

        // Normalize (if any invalid value comes, clamp it)
        int last = (lastShift >= totalShifts) ? 2 : lastShift;
        int prev = (prevLastShift >= totalShifts) ? 2 : prevLastShift;

        // ===== CASE 1: Same shift repeated =====
        if (last == prev) {

            // Force change (anti-clockwise rotation)
            return (last - 1 + totalShifts) % totalShifts;
        }

        // ===== CASE 2: Anti-clockwise =====
        if (last > prev) {

            return (last - 1 + totalShifts) % totalShifts;
        }

        // ===== CASE 3: Clockwise =====
        else {

            return (last + 1) % totalShifts;
        }
    }


    public boolean canHandle(String role) {
        return primaryRole.equalsIgnoreCase(role) ||
                secondaryRoles.contains(role.toUpperCase());
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPrimaryRole() { return primaryRole; }
    public void setPrimaryRole(String primaryRole) {

        if (primaryRole == null) {
            this.primaryRole = "";
        } else {
            this.primaryRole =
                primaryRole.toUpperCase();
        }
    }

    public String getSkillLevel() { return skillLevel; }
    public void setSkillLevel(String skillLevel) {

        if (skillLevel == null) {
            this.skillLevel = "";
        } else {
            this.skillLevel = skillLevel.toUpperCase();
        }
    }

    public int getLastShift() { return lastShift; }
    public void setLastShift(int lastShift) { this.lastShift = lastShift; }

    public int getPrevLastShift() { return prevLastShift; }
    public void setPrevLastShift(int prevLastShift) { this.prevLastShift = prevLastShift; }

    public int getShiftCount() {

        // If same shift repeated twice
        if (lastShift == prevLastShift) {
            return 2;
        }

        // Otherwise only once
        return 1;
    }


    public Set<String> getSecondaryRoles() { return secondaryRoles; }
    public void setSecondaryRoles(Set<String> secondaryRoles) {
        this.secondaryRoles = secondaryRoles;
    }

    public String getOff1() {
        return off1;
    }

    public void setOff1(String off1) {
        this.off1 = off1;
    }

    public String getOff2() {
        return off2;
    }

    public void setOff2(String off2) {
        this.off2 = off2;
    }

    public String getPreviousOff1() {
        return previousOff1;
    }

    public void setPreviousOff1(String previousOff1) {
        this.previousOff1 = previousOff1;
    }

    public String getPreviousOff2() {
        return previousOff2;
    }

    public void setPreviousOff2(String previousOff2) {
        this.previousOff2 = previousOff2;
    }


}
