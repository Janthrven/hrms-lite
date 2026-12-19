package com.yanzihao.hrms.controller;

import com.yanzihao.hrms.common.ApiResponse;
import com.yanzihao.hrms.dto.MigrationBatchResult;
import com.yanzihao.hrms.service.MigrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "数据迁移")
@RestController
@RequestMapping("/api/migrations")
public class MigrationController {

    private final MigrationService migrationService;

    public MigrationController(MigrationService migrationService) {
        this.migrationService = migrationService;
    }

    @Operation(summary = "CSV 批量导入员工（需 Idempotency-Key 请求头）")
    @PreAuthorize("hasAuthority('migration:write')")
    @PostMapping(value = "/employees", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<MigrationBatchResult> importEmployees(
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ApiResponse.ok(migrationService.importEmployees(file, idempotencyKey));
    }

    @Operation(summary = "查询迁移批次及逐行结果")
    @PreAuthorize("hasAuthority('migration:read')")
    @GetMapping("/{batchNo}")
    public ApiResponse<MigrationBatchResult> getBatch(@PathVariable String batchNo) {
        return ApiResponse.ok(migrationService.getBatch(batchNo));
    }
}
