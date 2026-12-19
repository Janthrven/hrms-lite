package com.yanzihao.hrms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EmployeeCreateRequest(
        @NotBlank(message = "工号不能为空") String employeeNo,
        @NotBlank(message = "姓名不能为空") String name,
        @NotNull(message = "部门不能为空") Long deptId,
        String position,
        @Email(message = "邮箱格式不正确") String email,
        String mobile,
        LocalDate hireDate
) {
}
