package com.yanzihao.hrms.integration;

import com.yanzihao.hrms.domain.Employee;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MockESignAdapter implements IntegrationAdapter {

    @Override
    public IntegrationType type() {
        return IntegrationType.ESIGN;
    }

    @Override
    public String systemName() {
        return "电子签";
    }

    @Override
    public void sync(Employee employee) {
        if (employee.getEmployeeNo() == null || employee.getName() == null) {
            throw new IllegalStateException("同步电子签失败：员工工号或姓名缺失");
        }
        log.info("[mock] 电子签同步员工 {} {}", employee.getEmployeeNo(), employee.getName());
    }
}
