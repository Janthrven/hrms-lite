package com.yanzihao.hrms.integration;

import com.yanzihao.hrms.domain.Employee;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MockAccessControlAdapter implements IntegrationAdapter {

    @Override
    public IntegrationType type() {
        return IntegrationType.ACCESS_CONTROL;
    }

    @Override
    public String systemName() {
        return "门禁";
    }

    @Override
    public void sync(Employee employee) {
        if (employee.getMobile() == null || employee.getMobile().isBlank()) {
            throw new IllegalStateException("同步门禁失败：员工缺少手机号");
        }
        log.info("[mock] 门禁同步员工 {} {}", employee.getEmployeeNo(), employee.getName());
    }
}
