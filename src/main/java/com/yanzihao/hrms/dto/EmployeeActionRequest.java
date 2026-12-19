package com.yanzihao.hrms.dto;

import java.time.LocalDate;

public record EmployeeActionRequest(
        LocalDate effectiveDate,
        String remark
) {
}
