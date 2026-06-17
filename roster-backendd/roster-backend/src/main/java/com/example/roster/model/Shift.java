package com.example.roster.model;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.*;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Shift {

    private int index;
    private String name;

    private Map<String, Integer> requirement = new LinkedHashMap<>();

    private List<Employee> assigned = new ArrayList<>();

    //  REQUIRED FOR JACKSON
    public Shift() {
    }

    public Shift(int index, String name) {
        this.index = index;
        this.name = name;
    }

    public int getIndex() {
        return index;
    }

    public String getName() {
        return name;
    }

    public Map<String, Integer> getRequirement() {
        return requirement;
    }

    public List<Employee> getAssigned() {
        return assigned;
    }

    public void setAssigned(List<Employee> assigned) {
        this.assigned = assigned;
    }

    public void setName(String name) {
        this.name = name;
    }
}
