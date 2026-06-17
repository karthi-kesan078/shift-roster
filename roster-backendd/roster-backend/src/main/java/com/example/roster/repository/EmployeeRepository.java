package com.example.roster.repository;

import com.example.roster.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeRepository
    extends JpaRepository<Employee, Long> {

    List<Employee>
    findAllByOrderByPrimaryRoleAscNameAsc();
}
