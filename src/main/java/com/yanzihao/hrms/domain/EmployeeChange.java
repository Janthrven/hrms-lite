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
public class EmployeeChange {
    private Long id;
    private Long employeeId;
    private ChangeType changeType;
    private Long fromDeptId;
    private Long toDeptId;
    private String fromStatus;
    private String toStatus;
    private LocalDate effectiveDate;
    private String remark;
    private String operator;
    private LocalDateTime createdAt;
}
