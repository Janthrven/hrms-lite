package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.PageResult;
import com.yanzihao.hrms.common.SecurityUtils;
import com.yanzihao.hrms.domain.AuditLog;
import com.yanzihao.hrms.mapper.AuditLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class AuditService {

    private final AuditLogMapper auditLogMapper;

    public AuditService(AuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    public void log(String action, String resource, String detail) {
        logAs(SecurityUtils.currentUsername(), action, resource, detail);
    }

    public void logAs(String username, String action, String resource, String detail) {
        try {
            auditLogMapper.insert(AuditLog.builder()
                    .username(username)
                    .action(action)
                    .resource(resource)
                    .detail(detail)
                    .build());
        } catch (Exception ex) {
            // Audit must not break the business operation.
            log.warn("Failed to write audit log: action={}, resource={}", action, resource, ex);
        }
    }

    public PageResult<AuditLog> page(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<AuditLog> records = auditLogMapper.findPage(offset, safeSize);
        return new PageResult<>(records, auditLogMapper.count(), safePage, safeSize);
    }
}
