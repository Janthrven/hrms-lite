package com.yanzihao.hrms.event;

import com.yanzihao.hrms.domain.ChangeType;

import java.time.Instant;

public record EmployeeEvent(
        String eventId,
        ChangeType type,
        Long employeeId,
        String employeeNo,
        String fromStatus,
        String toStatus,
        Long fromDeptId,
        Long toDeptId,
        String operator,
        Instant occurredAt
) {
}
