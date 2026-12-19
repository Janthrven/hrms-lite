package com.yanzihao.hrms.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record IntegrationSyncRequest(
        @NotEmpty(message = "员工 ID 列表不能为空") List<Long> employeeIds
) {
}
