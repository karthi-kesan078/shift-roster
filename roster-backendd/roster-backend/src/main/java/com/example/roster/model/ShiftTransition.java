package com.example.roster.model;

import jakarta.persistence.*;

@Entity
@Table(name = "shift_transition")
public class ShiftTransition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long rosterId;

    private String employeeName;

    private String previousOff;

    private String currentOff;

    private String transitionStart;

    // ===== GETTERS & SETTERS =====

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRosterId() {
        return rosterId;
    }

    public void setRosterId(Long rosterId) {
        this.rosterId = rosterId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getPreviousOff() {
        return previousOff;
    }

    public void setPreviousOff(String previousOff) {
        this.previousOff = previousOff;
    }

    public String getCurrentOff() {
        return currentOff;
    }

    public void setCurrentOff(String currentOff) {
        this.currentOff = currentOff;
    }

    public String getTransitionStart() {
        return transitionStart;
    }

    public void setTransitionStart(String transitionStart) {
        this.transitionStart = transitionStart;
    }
}
