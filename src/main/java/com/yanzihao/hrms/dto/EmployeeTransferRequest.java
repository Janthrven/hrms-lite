package com.yanzihao.hrms.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EmployeeTransferRequest(
        @NotNull(message = "目标部门不能为空") Long deptId,
        String position,
        LocalDate effectiveDate,
        String remark
) {
}
