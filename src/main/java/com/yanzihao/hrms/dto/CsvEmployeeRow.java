package com.yanzihao.hrms.dto;

public record CsvEmployeeRow(
        int rowNo,
        String employeeNo,
        String name,
        String deptCode,
        String position,
        String email,
        String mobile,
        String status,
        String hireDate,
        String rawData
) {
}
