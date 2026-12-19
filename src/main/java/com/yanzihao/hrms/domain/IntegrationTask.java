package com.yanzihao.hrms.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntegrationTask {
    private Long id;
    private String taskNo;
    private String idempotencyKey;
    private String type;
    private Integer targetCount;
    private Integer successCount;
    private Integer failedCount;
    private String status;
    private String operator;
    private LocalDateTime createdAt;
}
