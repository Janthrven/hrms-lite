package com.yanzihao.hrms.controller;

import com.yanzihao.hrms.common.ApiResponse;
import com.yanzihao.hrms.common.PageResult;
import com.yanzihao.hrms.domain.Employee;
import com.yanzihao.hrms.domain.EmployeeChange;
import com.yanzihao.hrms.dto.EmployeeActionRequest;
import com.yanzihao.hrms.dto.EmployeeCreateRequest;
import com.yanzihao.hrms.dto.EmployeeTransferRequest;
import com.yanzihao.hrms.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "员工与入转调离")
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @Operation(summary = "分页查询员工")
    @PreAuthorize("hasAuthority('employee:read')")
    @GetMapping
    public ApiResponse<PageResult<Employee>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(employeeService.search(keyword, deptId, status, page, size));
    }

    @Operation(summary = "员工详情")
    @PreAuthorize("hasAuthority('employee:read')")
    @GetMapping("/{id}")
    public ApiResponse<Employee> get(@PathVariable Long id) {
        return ApiResponse.ok(employeeService.get(id));
    }

    @Operation(summary = "办理入职")
    @PreAuthorize("hasAuthority('employee:write')")
    @PostMapping
    public ApiResponse<Employee> onboard(@Valid @RequestBody EmployeeCreateRequest request) {
        return ApiResponse.ok(employeeService.onboard(request));
    }

    @Operation(summary = "办理转正")
    @PreAuthorize("hasAuthority('employee:lifecycle')")
    @PostMapping("/{id}/confirm")
    public ApiResponse<Employee> confirm(@PathVariable Long id,
                                         @RequestBody(required = false) EmployeeActionRequest request) {
        return ApiResponse.ok(employeeService.confirm(id, request));
    }

    @Operation(summary = "办理调动")
    @PreAuthorize("hasAuthority('employee:lifecycle')")
    @PostMapping("/{id}/transfer")
    public ApiResponse<Employee> transfer(@PathVariable Long id,
                                          @Valid @RequestBody EmployeeTransferRequest request) {
        return ApiResponse.ok(employeeService.transfer(id, request));
    }

    @Operation(summary = "办理离职")
    @PreAuthorize("hasAuthority('employee:lifecycle')")
    @PostMapping("/{id}/resign")
    public ApiResponse<Employee> resign(@PathVariable Long id,
                                        @RequestBody(required = false) EmployeeActionRequest request) {
        return ApiResponse.ok(employeeService.resign(id, request));
    }

    @Operation(summary = "员工异动记录")
    @PreAuthorize("hasAuthority('employee:read')")
    @GetMapping("/{id}/changes")
    public ApiResponse<List<EmployeeChange>> changes(@PathVariable Long id) {
        return ApiResponse.ok(employeeService.changes(id));
    }
}
