package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.common.SecurityUtils;
import com.yanzihao.hrms.domain.Employee;
import com.yanzihao.hrms.domain.IntegrationTask;
import com.yanzihao.hrms.idempotency.IdempotencyService;
import com.yanzihao.hrms.integration.IntegrationAdapter;
import com.yanzihao.hrms.integration.IntegrationType;
import com.yanzihao.hrms.mapper.EmployeeMapper;
import com.yanzihao.hrms.mapper.IntegrationMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class IntegrationService {

    private final IntegrationMapper integrationMapper;
    private final EmployeeMapper employeeMapper;
    private final Map<IntegrationType, IntegrationAdapter> adapters;
    private final IdempotencyService idempotencyService;
    private final AuditService auditService;

    public IntegrationService(IntegrationMapper integrationMapper,
                              EmployeeMapper employeeMapper,
                              List<IntegrationAdapter> adapterList,
                              IdempotencyService idempotencyService,
                              AuditService auditService) {
        this.integrationMapper = integrationMapper;
        this.employeeMapper = employeeMapper;
        this.adapters = adapterList.stream()
                .collect(Collectors.toMap(IntegrationAdapter::type, Function.identity()));
        this.idempotencyService = idempotencyService;
        this.auditService = auditService;
    }

    @Transactional
    public IntegrationTask sync(String typeValue, List<Long> employeeIds, String idempotencyKey) {
        IntegrationType type = parseType(typeValue);
        IntegrationAdapter adapter = adapters.get(type);
        if (adapter == null) {
            throw new BusinessException(400, "未配置该系统的集成适配器: " + type);
        }
        String key = normalizeKey(idempotencyKey);

        IntegrationTask existing = integrationMapper.findByKey(key);
        if (existing != null) {
            return existing;
        }

        List<Long> uniqueIds = new ArrayList<>(new LinkedHashSet<>(employeeIds));
        if (uniqueIds.size() > 200) {
            throw new BusinessException(400, "单次同步的员工不能超过 200 人");
        }
        List<Employee> employees = employeeMapper.findByIds(uniqueIds);
        if (employees.size() != uniqueIds.size()) {
            throw new BusinessException(404, "部分员工不存在");
        }

        if (!idempotencyService.tryAcquire("integration:" + key, Duration.ofMinutes(5))) {
            throw new BusinessException(409, "相同幂等键的请求正在处理中");
        }

        String operator = SecurityUtils.currentUsername();
        IntegrationTask task = IntegrationTask.builder()
                .taskNo(generateTaskNo())
                .idempotencyKey(key)
                .type(type.name())
                .targetCount(employees.size())
                .successCount(0)
                .failedCount(0)
                .status("PROCESSING")
                .operator(operator)
                .build();
        try {
            integrationMapper.insert(task);
        } catch (DuplicateKeyException ex) {
            IntegrationTask concurrent = integrationMapper.findByKey(key);
            if (concurrent != null) {
                return concurrent;
            }
            throw new BusinessException(409, "任务号或幂等键冲突，请重试");
        }

        int success = 0;
        int failed = 0;
        for (Employee employee : employees) {
            if (syncWithRetry(adapter, employee)) {
                success++;
            } else {
                failed++;
            }
        }

        String status = success == 0 ? "FAILED" : (failed == 0 ? "COMPLETED" : "PARTIAL_FAILED");
        integrationMapper.update(task.getId(), success, failed, status);
        auditService.log("INTEGRATION_SYNC", "integration:" + task.getTaskNo(),
                type + " target=" + employees.size() + ", success=" + success + ", failed=" + failed);
        return integrationMapper.findByTaskNo(task.getTaskNo());
    }

    private boolean syncWithRetry(IntegrationAdapter adapter, Employee employee) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                adapter.sync(employee);
                return true;
            } catch (Exception ex) {
                if (attempt < 3) {
                    try {
                        Thread.sleep(200L * attempt);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                }
            }
        }
        return false;
    }

    private IntegrationType parseType(String type) {
        try {
            return IntegrationType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new BusinessException(400, "不支持的集成类型: " + type);
        }
    }

    private String normalizeKey(String key) {
        if (key == null || key.isBlank()) {
            throw new BusinessException(400, "缺少 Idempotency-Key 请求头");
        }
        String normalized = key.trim();
        if (normalized.length() > 100) {
            throw new BusinessException(400, "Idempotency-Key 长度不能超过 100");
        }
        return normalized;
    }

    private String generateTaskNo() {
        return "INT-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }
}
