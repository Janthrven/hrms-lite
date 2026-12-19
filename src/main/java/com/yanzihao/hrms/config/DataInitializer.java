package com.yanzihao.hrms.config;

import com.yanzihao.hrms.domain.ChangeType;
import com.yanzihao.hrms.domain.Department;
import com.yanzihao.hrms.domain.Employee;
import com.yanzihao.hrms.domain.EmployeeChange;
import com.yanzihao.hrms.domain.EmployeeStatus;
import com.yanzihao.hrms.domain.SysUser;
import com.yanzihao.hrms.mapper.DepartmentMapper;
import com.yanzihao.hrms.mapper.EmployeeChangeMapper;
import com.yanzihao.hrms.mapper.EmployeeMapper;
import com.yanzihao.hrms.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final SysUserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final EmployeeMapper employeeMapper;
    private final EmployeeChangeMapper changeMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SysUserMapper userMapper,
                           DepartmentMapper departmentMapper,
                           EmployeeMapper employeeMapper,
                           EmployeeChangeMapper changeMapper,
                           PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.departmentMapper = departmentMapper;
        this.employeeMapper = employeeMapper;
        this.changeMapper = changeMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedOrganization();
        log.info("HRMS Lite seed data ready");
    }

    private void seedUsers() {
        if (userMapper.count() > 0) {
            return;
        }
        createUser("admin", "admin123", "系统管理员", "ADMIN");
        createUser("hr", "hr123", "HR 专员", "HR");
        createUser("viewer", "viewer123", "只读用户", "VIEWER");
    }

    private void createUser(String username, String rawPassword, String realName, String roleCode) {
        SysUser user = SysUser.builder()
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .realName(realName)
                .enabled(true)
                .build();
        userMapper.insert(user);
        userMapper.assignRole(user.getId(), roleCode);
    }

    private void seedOrganization() {
        if (departmentMapper.count() > 0) {
            return;
        }
        Department hq = createDepartment("HQ", "总部", null, 1);
        Department rd = createDepartment("RD", "研发中心", hq.getId(), 1);
        Department hr = createDepartment("HR", "人力资源部", hq.getId(), 2);
        Department fin = createDepartment("FIN", "财务部", hq.getId(), 3);
        Department be = createDepartment("RD-BE", "后端组", rd.getId(), 1);
        Department fe = createDepartment("RD-FE", "前端组", rd.getId(), 2);

        if (employeeMapper.countAll() == 0) {
            createEmployee("E0001", "张三", be.getId(), "Java 开发工程师",
                    "zhangsan@example.com", "13800000001", EmployeeStatus.ACTIVE, LocalDate.of(2024, 3, 1));
            createEmployee("E0002", "李四", hr.getId(), "HRBP",
                    "lisi@example.com", "13800000002", EmployeeStatus.ACTIVE, LocalDate.of(2022, 7, 1));
            createEmployee("E0003", "王五", fe.getId(), "前端开发工程师",
                    "wangwu@example.com", "13800000003", EmployeeStatus.PROBATION, LocalDate.of(2026, 11, 1));
            createEmployee("E0004", "赵六", fin.getId(), "财务专员",
                    "zhaoliu@example.com", "13800000004", EmployeeStatus.ACTIVE, LocalDate.of(2023, 5, 15));
        }
    }

    private Department createDepartment(String code, String name, Long parentId, int sortOrder) {
        Department department = Department.builder()
                .code(code)
                .name(name)
                .parentId(parentId)
                .sortOrder(sortOrder)
                .build();
        departmentMapper.insert(department);
        return department;
    }

    private void createEmployee(String employeeNo, String name, Long deptId, String position,
                                String email, String mobile, EmployeeStatus status, LocalDate hireDate) {
        Employee employee = Employee.builder()
                .employeeNo(employeeNo)
                .name(name)
                .deptId(deptId)
                .position(position)
                .email(email)
                .mobile(mobile)
                .status(status)
                .hireDate(hireDate)
                .build();
        employeeMapper.insert(employee);
        changeMapper.insert(EmployeeChange.builder()
                .employeeId(employee.getId())
                .changeType(ChangeType.ONBOARD)
                .toDeptId(deptId)
                .toStatus(status.name())
                .effectiveDate(hireDate)
                .remark("初始化示例数据")
                .operator("system")
                .build());
    }
}
