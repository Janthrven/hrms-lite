package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.domain.Department;
import com.yanzihao.hrms.dto.DepartmentNode;
import com.yanzihao.hrms.dto.DepartmentRequest;
import com.yanzihao.hrms.mapper.DepartmentMapper;
import com.yanzihao.hrms.mapper.EmployeeMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DepartmentService {

    private final DepartmentMapper departmentMapper;
    private final EmployeeMapper employeeMapper;
    private final AuditService auditService;

    public DepartmentService(DepartmentMapper departmentMapper,
                             EmployeeMapper employeeMapper,
                             AuditService auditService) {
        this.departmentMapper = departmentMapper;
        this.employeeMapper = employeeMapper;
        this.auditService = auditService;
    }

    public List<Department> list() {
        return departmentMapper.findAll();
    }

    @Cacheable(cacheNames = "deptTree", key = "'all'")
    public List<DepartmentNode> tree() {
        List<Department> all = departmentMapper.findAll();
        Map<Long, Department> byId = new HashMap<>();
        for (Department department : all) {
            byId.put(department.getId(), department);
        }
        Map<Long, List<Department>> children = new HashMap<>();
        List<Department> roots = new ArrayList<>();
        for (Department department : all) {
            Long parentId = department.getParentId();
            if (parentId == null || !byId.containsKey(parentId)) {
                roots.add(department);
            } else {
                children.computeIfAbsent(parentId, key -> new ArrayList<>()).add(department);
            }
        }
        List<DepartmentNode> nodes = new ArrayList<>();
        for (Department root : roots) {
            nodes.add(buildNode(root, children));
        }
        return nodes;
    }

    private DepartmentNode buildNode(Department department, Map<Long, List<Department>> children) {
        List<DepartmentNode> childNodes = new ArrayList<>();
        for (Department child : children.getOrDefault(department.getId(), List.of())) {
            childNodes.add(buildNode(child, children));
        }
        return new DepartmentNode(
                department.getId(),
                department.getCode(),
                department.getName(),
                department.getParentId(),
                department.getSortOrder(),
                childNodes
        );
    }

    @Transactional
    @CacheEvict(cacheNames = "deptTree", allEntries = true)
    public Department create(DepartmentRequest request) {
        if (departmentMapper.findByCode(request.code()) != null) {
            throw new BusinessException(409, "部门编码已存在: " + request.code());
        }
        validateParent(request.parentId(), null);
        Department department = Department.builder()
                .code(request.code().trim())
                .name(request.name().trim())
                .parentId(request.parentId())
                .sortOrder(request.sortOrder() == null ? 0 : request.sortOrder())
                .build();
        departmentMapper.insert(department);
        auditService.log("DEPT_CREATE", "department:" + department.getId(), department.getCode() + " " + department.getName());
        return departmentMapper.findById(department.getId());
    }

    @Transactional
    @CacheEvict(cacheNames = "deptTree", allEntries = true)
    public Department update(Long id, DepartmentRequest request) {
        Department existing = requireDepartment(id);
        Department byCode = departmentMapper.findByCode(request.code());
        if (byCode != null && !byCode.getId().equals(id)) {
            throw new BusinessException(409, "部门编码已存在: " + request.code());
        }
        validateParent(request.parentId(), id);
        existing.setCode(request.code().trim());
        existing.setName(request.name().trim());
        existing.setParentId(request.parentId());
        existing.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        departmentMapper.update(existing);
        auditService.log("DEPT_UPDATE", "department:" + id, existing.getCode() + " " + existing.getName());
        return departmentMapper.findById(id);
    }

    @Transactional
    @CacheEvict(cacheNames = "deptTree", allEntries = true)
    public void delete(Long id) {
        Department existing = requireDepartment(id);
        if (departmentMapper.countByParentId(id) > 0) {
            throw new BusinessException(409, "存在子部门，不能删除");
        }
        if (employeeMapper.countByDeptId(id) > 0) {
            throw new BusinessException(409, "部门下存在员工，不能删除");
        }
        departmentMapper.deleteById(id);
        auditService.log("DEPT_DELETE", "department:" + id, existing.getCode() + " " + existing.getName());
    }

    private Department requireDepartment(Long id) {
        Department department = departmentMapper.findById(id);
        if (department == null) {
            throw new BusinessException(404, "部门不存在: " + id);
        }
        return department;
    }

    private void validateParent(Long parentId, Long currentId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(currentId)) {
            throw new BusinessException(400, "部门不能作为自己的上级");
        }
        Department parent = departmentMapper.findById(parentId);
        if (parent == null) {
            throw new BusinessException(400, "上级部门不存在: " + parentId);
        }
        // Prevent moving a department under one of its own descendants.
        Set<Long> visited = new HashSet<>();
        Department cursor = parent;
        while (cursor != null && cursor.getParentId() != null) {
            if (!visited.add(cursor.getId())) {
                throw new BusinessException(400, "组织架构存在循环引用");
            }
            if (cursor.getParentId().equals(currentId)) {
                throw new BusinessException(400, "不能将部门移动到自己的下级部门");
            }
            cursor = departmentMapper.findById(cursor.getParentId());
        }
    }
}
