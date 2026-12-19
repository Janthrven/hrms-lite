package com.yanzihao.hrms.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Employee {
    private Long id;
    private String employeeNo;
    private String name;
    private Long deptId;
    private String position;
    private String email;
    private String mobile;
    private EmployeeStatus status;
    private LocalDate hireDate;
    private LocalDate resignDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** Only populated by list/detail queries that join department. */
    private String deptName;
}
