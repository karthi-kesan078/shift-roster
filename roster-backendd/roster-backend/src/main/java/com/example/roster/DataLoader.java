package com.example.roster;

import com.example.roster.model.Employee;
import com.example.roster.repository.EmployeeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner loadData(EmployeeRepository repository) {
        return args -> {

            if (repository.count() == 0) {

                List<Employee> employees = List.of(

                        new Employee("Bhuvana", "APPLICATION", Set.of("EDI"), 4,3,"Low"),
                        new Employee("Imran", "APPLICATION", Set.of(), 3,2,"Low"),
                        new Employee("James", "APPLICATION", Set.of("EDI"), 0,4,"High"),
                        new Employee("Karthik P", "APPLICATION", Set.of(), 2,0,"Low"),
                        new Employee("Paranthaman", "APPLICATION", Set.of("EDI"), 4,4,"Low"),
                        new Employee("Seetharaman", "APPLICATION", Set.of(), 2,0,"High"),
                        new Employee("Yuvashree", "APPLICATION", Set.of(), 0,2,"Low"),

                        new Employee("Arun", "DB", Set.of(), 1,1,"High"),
                        new Employee("Karthick M", "DB", Set.of(), 4,4,"Low"),
                        new Employee("Perni", "DB", Set.of(), 3,3,"Low"),
                        new Employee("Rajmohan", "DB", Set.of(), 0,0,"Low"),

                        new Employee("Dipak", "EDI", Set.of("APPLICATION"), 0,0,"High"),
                        new Employee("Kannan", "EDI", Set.of("INFRA","APPLICATION"), 2,2,"High"),
                        new Employee("Vignesh", "EDI", Set.of("APPLICATION"), 3,2,"Low"),

                        new Employee("Abhishek", "INFRA", Set.of(), 0,4,"Low"),
                        new Employee("Aravinth", "INFRA", Set.of(), 3,0,"Low"),
                        new Employee("Bhagvathi", "INFRA", Set.of(), 4,3,"Low"),
                        new Employee("Kishore", "INFRA", Set.of("MONITORING & DIAGNOSTICS"), 3,2,"High"),
                        new Employee("Paramesh", "INFRA", Set.of("MONITORING & DIAGNOSTICS"), 2,2,"High"),
                        new Employee("Remal", "INFRA", Set.of("MONITORING & DIAGNOSTICS"), 4,3,"Low"),
                        new Employee("Safeeq", "INFRA", Set.of(), 2,3,"Low")

                );

                repository.saveAll(employees);
            }
        };
    }
}
