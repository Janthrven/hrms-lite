package com.yanzihao.hrms.controller;

import com.yanzihao.hrms.common.ApiResponse;
import com.yanzihao.hrms.domain.IntegrationTask;
import com.yanzihao.hrms.dto.IntegrationSyncRequest;
import com.yanzihao.hrms.service.IntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "外部系统集成")
@RestController
@RequestMapping("/api/integrations")
public class IntegrationController {

    private final IntegrationService integrationService;

    public IntegrationController(IntegrationService integrationService) {
        this.integrationService = integrationService;
    }

    @Operation(summary = "同步员工到外部系统（FEISHU / ESIGN / ACCESS_CONTROL，需 Idempotency-Key）")
    @PreAuthorize("hasAuthority('integration:write')")
    @PostMapping("/{type}/sync")
    public ApiResponse<IntegrationTask> sync(@PathVariable String type,
                                             @Valid @RequestBody IntegrationSyncRequest request,
                                             @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ApiResponse.ok(integrationService.sync(type, request.employeeIds(), idempotencyKey));
    }
}
