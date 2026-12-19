package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.common.SecurityUtils;
import com.yanzihao.hrms.domain.ChangeType;
import com.yanzihao.hrms.domain.Department;
import com.yanzihao.hrms.domain.Employee;
import com.yanzihao.hrms.domain.EmployeeChange;
import com.yanzihao.hrms.domain.EmployeeStatus;
import com.yanzihao.hrms.domain.MigrationBatch;
import com.yanzihao.hrms.domain.MigrationItem;
import com.yanzihao.hrms.dto.CsvEmployeeRow;
import com.yanzihao.hrms.dto.MigrationBatchResult;
import com.yanzihao.hrms.idempotency.IdempotencyService;
import com.yanzihao.hrms.mapper.DepartmentMapper;
import com.yanzihao.hrms.mapper.EmployeeChangeMapper;
import com.yanzihao.hrms.mapper.EmployeeMapper;
import com.yanzihao.hrms.mapper.MigrationMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class MigrationService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final MigrationMapper migrationMapper;
    private final EmployeeMapper employeeMapper;
    private final DepartmentMapper departmentMapper;
    private final EmployeeChangeMapper changeMapper;
    private final CsvEmployeeParser csvParser;
    private final IdempotencyService idempotencyService;
    private final AuditService auditService;

    public MigrationService(MigrationMapper migrationMapper,
                            EmployeeMapper employeeMapper,
                            DepartmentMapper departmentMapper,
                            EmployeeChangeMapper changeMapper,
                            CsvEmployeeParser csvParser,
                            IdempotencyService idempotencyService,
                            AuditService auditService) {
        this.migrationMapper = migrationMapper;
        this.employeeMapper = employeeMapper;
        this.departmentMapper = departmentMapper;
        this.changeMapper = changeMapper;
        this.csvParser = csvParser;
        this.idempotencyService = idempotencyService;
        this.auditService = auditService;
    }

    @Transactional
    public MigrationBatchResult importEmployees(MultipartFile file, String idempotencyKey) {
        String key = normalizeKey(idempotencyKey);
        MigrationBatch existing = migrationMapper.findBatchByKey(key);
        if (existing != null) {
            return result(existing);
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请上传 CSV 文件");
        }

        List<CsvEmployeeRow> rows;
        try {
            rows = csvParser.parse(file.getInputStream());
        } catch (IOException ex) {
            throw new BusinessException(400, "读取上传文件失败");
        }
        if (!idempotencyService.tryAcquire("migration:" + key, Duration.ofMinutes(5))) {
            throw new BusinessException(409, "相同幂等键的请求正在处理中");
        }

        String operator = SecurityUtils.currentUsername();
        String batchNo = generateBatchNo();
        MigrationBatch batch = MigrationBatch.builder()
                .batchNo(batchNo)
                .idempotencyKey(key)
                .fileName(file.getOriginalFilename())
                .totalCount(rows.size())
                .successCount(0)
                .failedCount(0)
                .status("PROCESSING")
                .operator(operator)
                .build();
        try {
            migrationMapper.insertBatch(batch);
        } catch (DuplicateKeyException ex) {
            MigrationBatch concurrent = migrationMapper.findBatchByKey(key);
            if (concurrent != null) {
                return result(concurrent);
            }
            throw new BusinessException(409, "批次号或幂等键冲突，请重试");
        }

        int success = 0;
        int failed = 0;
        for (CsvEmployeeRow row : rows) {
            MigrationItem item = processRow(batchNo, operator, row);
            item.setBatchId(batch.getId());
            migrationMapper.insertItem(item);
            if ("SUCCESS".equals(item.getStatus())) {
                success++;
            } else {
                failed++;
            }
        }

        String status = success == 0 ? "FAILED" : (failed == 0 ? "COMPLETED" : "PARTIAL_FAILED");
        migrationMapper.updateBatch(batch.getId(), rows.size(), success, failed, status);
        auditService.log("MIGRATION_IMPORT", "migration:" + batchNo,
                "total=" + rows.size() + ", success=" + success + ", failed=" + failed);
        return result(migrationMapper.findBatchByNo(batchNo));
    }

    public MigrationBatchResult getBatch(String batchNo) {
        MigrationBatch batch = migrationMapper.findBatchByNo(batchNo);
        if (batch == null) {
            throw new BusinessException(404, "迁移批次不存在: " + batchNo);
        }
        return result(batch);
    }

    private MigrationItem processRow(String batchNo, String operator, CsvEmployeeRow row) {
        List<String> errors = validate(row);
        Department department = null;
        if (errors.isEmpty()) {
            department = departmentMapper.findByCode(row.deptCode());
            if (department == null) {
                errors.add("部门编码不存在: " + row.deptCode());
            }
        }
        if (errors.isEmpty() && employeeMapper.findByEmployeeNo(row.employeeNo()) != null) {
            errors.add("工号已存在: " + row.employeeNo());
        }
        if (!errors.isEmpty()) {
            return failedItem(row, String.join("; ", errors));
        }

        EmployeeStatus status = parseStatus(row.status());
        LocalDate hireDate = parseDate(row.hireDate());
        Employee employee = Employee.builder()
                .employeeNo(row.employeeNo())
                .name(row.name())
                .deptId(department.getId())
                .position(row.position())
                .email(row.email())
                .mobile(row.mobile())
                .status(status)
                .hireDate(hireDate)
                .build();
        try {
            employeeMapper.insert(employee);
        } catch (DuplicateKeyException ex) {
            return failedItem(row, "工号已存在: " + row.employeeNo());
        }
        changeMapper.insert(EmployeeChange.builder()
                .employeeId(employee.getId())
                .changeType(ChangeType.MIGRATION)
                .toDeptId(department.getId())
                .toStatus(status.name())
                .effectiveDate(hireDate)
                .remark("CSV 迁移批次 " + batchNo)
                .operator(operator)
                .build());

        return MigrationItem.builder()
                .rowNo(row.rowNo())
                .employeeNo(row.employeeNo())
                .name(row.name())
                .deptCode(row.deptCode())
                .rawData(row.rawData())
                .status("SUCCESS")
                .build();
    }

    private List<String> validate(CsvEmployeeRow row) {
        List<String> errors = new ArrayList<>();
        if (isBlank(row.employeeNo())) {
            errors.add("工号不能为空");
        } else if (row.employeeNo().length() > 50) {
            errors.add("工号长度不能超过 50");
        }
        if (isBlank(row.name())) {
            errors.add("姓名不能为空");
        } else if (row.name().length() > 100) {
            errors.add("姓名长度不能超过 100");
        }
        if (isBlank(row.deptCode())) {
            errors.add("部门编码不能为空");
        }
        if (!isBlank(row.status()) && !isAllowedStatus(row.status())) {
            errors.add("状态仅支持 PROBATION / ACTIVE");
        }
        if (!isBlank(row.hireDate()) && parseDate(row.hireDate()) == null) {
            errors.add("入职日期格式应为 yyyy-MM-dd");
        }
        if (!isBlank(row.email()) && !EMAIL_PATTERN.matcher(row.email()).matches()) {
            errors.add("邮箱格式不正确");
        }
        return errors;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isAllowedStatus(String status) {
        String value = status.trim().toUpperCase(Locale.ROOT);
        return EmployeeStatus.PROBATION.name().equals(value) || EmployeeStatus.ACTIVE.name().equals(value);
    }

    private EmployeeStatus parseStatus(String status) {
        if (isBlank(status)) {
            return EmployeeStatus.PROBATION;
        }
        return EmployeeStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
    }

    private LocalDate parseDate(String date) {
        if (isBlank(date)) {
            return null;
        }
        try {
            return LocalDate.parse(date.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private MigrationItem failedItem(CsvEmployeeRow row, String error) {
        return MigrationItem.builder()
                .rowNo(row.rowNo())
                .employeeNo(row.employeeNo())
                .name(row.name())
                .deptCode(row.deptCode())
                .rawData(row.rawData())
                .status("FAILED")
                .errorMessage(truncate(error, 500))
                .build();
    }

    private MigrationBatchResult result(MigrationBatch batch) {
        return new MigrationBatchResult(batch, migrationMapper.findItemsByBatchId(batch.getId()));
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

    private String generateBatchNo() {
        return "MIG-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
