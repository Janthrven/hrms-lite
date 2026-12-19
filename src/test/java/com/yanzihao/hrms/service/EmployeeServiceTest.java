package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.domain.ChangeType;
import com.yanzihao.hrms.domain.Employee;
import com.yanzihao.hrms.domain.EmployeeChange;
import com.yanzihao.hrms.domain.EmployeeStatus;
import com.yanzihao.hrms.dto.EmployeeActionRequest;
import com.yanzihao.hrms.event.DomainEventPublisher;
import com.yanzihao.hrms.event.EmployeeEvent;
import com.yanzihao.hrms.mapper.DepartmentMapper;
import com.yanzihao.hrms.mapper.EmployeeChangeMapper;
import com.yanzihao.hrms.mapper.EmployeeMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeMapper employeeMapper;
    @Mock
    private EmployeeChangeMapper changeMapper;
    @Mock
    private DepartmentMapper departmentMapper;
    @Mock
    private AuditService auditService;
    @Mock
    private DomainEventPublisher eventPublisher;

    @InjectMocks
    private EmployeeService employeeService;

    @Test
    void confirmMovesProbationEmployeeToActive() {
        Employee probation = employee(EmployeeStatus.PROBATION);
        Employee active = employee(EmployeeStatus.ACTIVE);
        when(employeeMapper.findById(1L)).thenReturn(probation, active);
        when(employeeMapper.updateStatus(1L, EmployeeStatus.PROBATION, EmployeeStatus.ACTIVE, null))
                .thenReturn(1);

        Employee result = employeeService.confirm(1L, new EmployeeActionRequest(null, "转正"));

        assertEquals(EmployeeStatus.ACTIVE, result.getStatus());
        verify(changeMapper).insert(any(EmployeeChange.class));
        verify(auditService).log(eq("EMPLOYEE_CONFIRM"), eq("employee:1"), anyString());
        ArgumentCaptor<EmployeeEvent> eventCaptor = ArgumentCaptor.forClass(EmployeeEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(ChangeType.CONFIRM, eventCaptor.getValue().type());
        assertEquals("PROBATION", eventCaptor.getValue().fromStatus());
        assertEquals("ACTIVE", eventCaptor.getValue().toStatus());
    }

    @Test
    void confirmRejectsEmployeeWhoIsNotOnProbation() {
        when(employeeMapper.findById(1L)).thenReturn(employee(EmployeeStatus.ACTIVE));

        assertThrows(BusinessException.class,
                () -> employeeService.confirm(1L, new EmployeeActionRequest(null, "转正")));

        verify(employeeMapper, never()).updateStatus(anyLong(), any(), any(), any());
    }

    @Test
    void resignRejectsAlreadyResignedEmployee() {
        when(employeeMapper.findById(1L)).thenReturn(employee(EmployeeStatus.RESIGNED));

        assertThrows(BusinessException.class,
                () -> employeeService.resign(1L, new EmployeeActionRequest(null, "离职")));

        verify(employeeMapper, never()).updateStatus(anyLong(), any(), any(), any());
    }

    private Employee employee(EmployeeStatus status) {
        return Employee.builder()
                .id(1L)
                .employeeNo("E0001")
                .name("张三")
                .deptId(5L)
                .position("Java 开发工程师")
                .status(status)
                .build();
    }
}
