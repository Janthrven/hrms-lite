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
public class MigrationBatch {
    private Long id;
    private String batchNo;
    private String idempotencyKey;
    private String fileName;
    private Integer totalCount;
    private Integer successCount;
    private Integer failedCount;
    private String status;
    private String operator;
    private LocalDateTime createdAt;
}
