package com.yanzihao.hrms.controller;

import com.yanzihao.hrms.common.ApiResponse;
import com.yanzihao.hrms.domain.Department;
import com.yanzihao.hrms.dto.DepartmentNode;
import com.yanzihao.hrms.dto.DepartmentRequest;
import com.yanzihao.hrms.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "组织架构")
@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @Operation(summary = "部门树")
    @PreAuthorize("hasAuthority('dept:read')")
    @GetMapping("/tree")
    public ApiResponse<List<DepartmentNode>> tree() {
        return ApiResponse.ok(departmentService.tree());
    }

    @Operation(summary = "部门列表")
    @PreAuthorize("hasAuthority('dept:read')")
    @GetMapping
    public ApiResponse<List<Department>> list() {
        return ApiResponse.ok(departmentService.list());
    }

    @Operation(summary = "新增部门")
    @PreAuthorize("hasAuthority('dept:write')")
    @PostMapping
    public ApiResponse<Department> create(@Valid @RequestBody DepartmentRequest request) {
        return ApiResponse.ok(departmentService.create(request));
    }

    @Operation(summary = "修改部门")
    @PreAuthorize("hasAuthority('dept:write')")
    @PutMapping("/{id}")
    public ApiResponse<Department> update(@PathVariable Long id,
                                         @Valid @RequestBody DepartmentRequest request) {
        return ApiResponse.ok(departmentService.update(id, request));
    }

    @Operation(summary = "删除部门")
    @PreAuthorize("hasAuthority('dept:write')")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ApiResponse.ok();
    }
}
