package com.yanzihao.hrms.dto;

import com.yanzihao.hrms.domain.MigrationBatch;
import com.yanzihao.hrms.domain.MigrationItem;

import java.util.List;

public record MigrationBatchResult(
        MigrationBatch batch,
        List<MigrationItem> items
) {
}
