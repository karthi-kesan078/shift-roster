package com.example.roster.service;

import com.example.roster.model.Employee;
import com.example.roster.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    // Get All Employees
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    // Add Employee
    public Employee addEmployee(Employee employee) {
        return employeeRepository.save(employee);
    }

    // Update Employee
    public Employee updateEmployee(Long id, Employee updatedEmployee) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        employee.setName(updatedEmployee.getName());
        employee.setPrimaryRole(updatedEmployee.getPrimaryRole());
        employee.setSecondaryRoles(updatedEmployee.getSecondaryRoles());
        employee.setSkillLevel(updatedEmployee.getSkillLevel());
        employee.setLastShift(updatedEmployee.getLastShift());
        employee.setPrevLastShift(updatedEmployee.getPrevLastShift());

        return employeeRepository.save(employee);
    }

    // Delete Employee
    public void deleteEmployee(Long id) {
        employeeRepository.deleteById(id);
    }
}
