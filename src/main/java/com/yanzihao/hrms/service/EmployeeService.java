package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.common.PageResult;
import com.yanzihao.hrms.common.SecurityUtils;
import com.yanzihao.hrms.domain.ChangeType;
import com.yanzihao.hrms.domain.Department;
import com.yanzihao.hrms.domain.Employee;
import com.yanzihao.hrms.domain.EmployeeChange;
import com.yanzihao.hrms.domain.EmployeeStatus;
import com.yanzihao.hrms.dto.EmployeeActionRequest;
import com.yanzihao.hrms.dto.EmployeeCreateRequest;
import com.yanzihao.hrms.dto.EmployeeTransferRequest;
import com.yanzihao.hrms.event.DomainEventPublisher;
import com.yanzihao.hrms.event.EmployeeEvent;
import com.yanzihao.hrms.mapper.DepartmentMapper;
import com.yanzihao.hrms.mapper.EmployeeChangeMapper;
import com.yanzihao.hrms.mapper.EmployeeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class EmployeeService {

    private final EmployeeMapper employeeMapper;
    private final EmployeeChangeMapper changeMapper;
    private final DepartmentMapper departmentMapper;
    private final AuditService auditService;
    private final DomainEventPublisher eventPublisher;

    public EmployeeService(EmployeeMapper employeeMapper,
                           EmployeeChangeMapper changeMapper,
                           DepartmentMapper departmentMapper,
                           AuditService auditService,
                           DomainEventPublisher eventPublisher) {
        this.employeeMapper = employeeMapper;
        this.changeMapper = changeMapper;
        this.departmentMapper = departmentMapper;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    public PageResult<Employee> search(String keyword, Long deptId, String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        String normalizedKeyword = normalize(keyword);
        String normalizedStatus = normalize(status);
        List<Employee> records = employeeMapper.search(
                normalizedKeyword, deptId, normalizedStatus, offset, safeSize);
        long total = employeeMapper.count(normalizedKeyword, deptId, normalizedStatus);
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public Employee get(Long id) {
        Employee employee = employeeMapper.findById(id);
        if (employee == null) {
            throw new BusinessException(404, "员工不存在: " + id);
        }
        return employee;
    }

    @Transactional
    public Employee onboard(EmployeeCreateRequest request) {
        if (employeeMapper.findByEmployeeNo(request.employeeNo()) != null) {
            throw new BusinessException(409, "工号已存在: " + request.employeeNo());
        }
        requireDepartment(request.deptId());
        LocalDate hireDate = request.hireDate() == null ? LocalDate.now() : request.hireDate();
        Employee employee = Employee.builder()
                .employeeNo(request.employeeNo().trim())
                .name(request.name().trim())
                .deptId(request.deptId())
                .position(request.position())
                .email(request.email())
                .mobile(request.mobile())
                .status(EmployeeStatus.PROBATION)
                .hireDate(hireDate)
                .build();
        employeeMapper.insert(employee);
        recordChange(employee.getId(), ChangeType.ONBOARD, null, employee.getDeptId(),
                null, EmployeeStatus.PROBATION, hireDate, "入职");
        audit("EMPLOYEE_ONBOARD", employee, "入职");
        publish(employee, ChangeType.ONBOARD, null, EmployeeStatus.PROBATION,
                null, employee.getDeptId());
        return get(employee.getId());
    }

    @Transactional
    public Employee confirm(Long id, EmployeeActionRequest request) {
        Employee current = get(id);
        if (current.getStatus() != EmployeeStatus.PROBATION) {
            throw new BusinessException(409, "只有试用期员工可以转正");
        }
        LocalDate effectiveDate = effectiveDate(request);
        int updated = employeeMapper.updateStatus(
                id, EmployeeStatus.PROBATION, EmployeeStatus.ACTIVE, null);
        if (updated == 0) {
            throw new BusinessException(409, "员工状态已变化，请刷新后重试");
        }
        recordChange(id, ChangeType.CONFIRM, current.getDeptId(), current.getDeptId(),
                EmployeeStatus.PROBATION, EmployeeStatus.ACTIVE, effectiveDate, remark(request, "转正"));
        audit("EMPLOYEE_CONFIRM", current, "转正");
        publish(current, ChangeType.CONFIRM, EmployeeStatus.PROBATION, EmployeeStatus.ACTIVE,
                current.getDeptId(), current.getDeptId());
        return get(id);
    }

    @Transactional
    public Employee transfer(Long id, EmployeeTransferRequest request) {
        Employee current = get(id);
        if (current.getStatus() == EmployeeStatus.RESIGNED) {
            throw new BusinessException(409, "离职员工不能调动");
        }
        requireDepartment(request.deptId());
        if (Objects.equals(current.getDeptId(), request.deptId())
                && Objects.equals(current.getPosition(), request.position())) {
            throw new BusinessException(400, "调动前后部门与岗位均未变化");
        }
        int updated = employeeMapper.transfer(id, request.deptId(), request.position());
        if (updated == 0) {
            throw new BusinessException(409, "员工状态已变化，请刷新后重试");
        }
        LocalDate effectiveDate = request.effectiveDate() == null ? LocalDate.now() : request.effectiveDate();
        recordChange(id, ChangeType.TRANSFER, current.getDeptId(), request.deptId(),
                current.getStatus(), current.getStatus(), effectiveDate,
                request.remark() == null ? "调动" : request.remark());
        audit("EMPLOYEE_TRANSFER", current, "调动至部门 " + request.deptId());
        publish(current, ChangeType.TRANSFER, current.getStatus(), current.getStatus(),
                current.getDeptId(), request.deptId());
        return get(id);
    }

    @Transactional
    public Employee resign(Long id, EmployeeActionRequest request) {
        Employee current = get(id);
        if (current.getStatus() == EmployeeStatus.RESIGNED) {
            throw new BusinessException(409, "员工已离职");
        }
        LocalDate resignDate = effectiveDate(request);
        int updated = employeeMapper.updateStatus(
                id, current.getStatus(), EmployeeStatus.RESIGNED, resignDate);
        if (updated == 0) {
            throw new BusinessException(409, "员工状态已变化，请刷新后重试");
        }
        recordChange(id, ChangeType.RESIGN, current.getDeptId(), current.getDeptId(),
                current.getStatus(), EmployeeStatus.RESIGNED, resignDate,
                remark(request, "离职"));
        audit("EMPLOYEE_RESIGN", current, "离职");
        publish(current, ChangeType.RESIGN, current.getStatus(), EmployeeStatus.RESIGNED,
                current.getDeptId(), current.getDeptId());
        return get(id);
    }

    public List<EmployeeChange> changes(Long id) {
        get(id);
        return changeMapper.findByEmployeeId(id);
    }

    private void requireDepartment(Long deptId) {
        Department department = departmentMapper.findById(deptId);
        if (department == null) {
            throw new BusinessException(400, "部门不存在: " + deptId);
        }
    }

    private void recordChange(Long employeeId, ChangeType type, Long fromDeptId, Long toDeptId,
                              EmployeeStatus fromStatus, EmployeeStatus toStatus,
                              LocalDate effectiveDate, String remark) {
        changeMapper.insert(EmployeeChange.builder()
                .employeeId(employeeId)
                .changeType(type)
                .fromDeptId(fromDeptId)
                .toDeptId(toDeptId)
                .fromStatus(fromStatus == null ? null : fromStatus.name())
                .toStatus(toStatus == null ? null : toStatus.name())
                .effectiveDate(effectiveDate)
                .remark(remark)
                .operator(SecurityUtils.currentUsername())
                .build());
    }

    private void audit(String action, Employee employee, String detail) {
        auditService.log(action, "employee:" + employee.getId(),
                employee.getEmployeeNo() + " " + employee.getName() + " " + detail);
    }

    private void publish(Employee employee, ChangeType type,
                         EmployeeStatus fromStatus, EmployeeStatus toStatus,
                         Long fromDeptId, Long toDeptId) {
        eventPublisher.publish(new EmployeeEvent(
                UUID.randomUUID().toString(),
                type,
                employee.getId(),
                employee.getEmployeeNo(),
                fromStatus == null ? null : fromStatus.name(),
                toStatus == null ? null : toStatus.name(),
                fromDeptId,
                toDeptId,
                SecurityUtils.currentUsername(),
                Instant.now()
        ));
    }

    private LocalDate effectiveDate(EmployeeActionRequest request) {
        return request != null && request.effectiveDate() != null
                ? request.effectiveDate() : LocalDate.now();
    }

    private String remark(EmployeeActionRequest request, String defaultValue) {
        return request != null && request.remark() != null && !request.remark().isBlank()
                ? request.remark() : defaultValue;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
