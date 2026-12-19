package com.yanzihao.hrms.integration;

import com.yanzihao.hrms.domain.Employee;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MockFeishuAdapter implements IntegrationAdapter {

    @Override
    public IntegrationType type() {
        return IntegrationType.FEISHU;
    }

    @Override
    public String systemName() {
        return "飞书";
    }

    @Override
    public void sync(Employee employee) {
        if (employee.getEmail() == null || employee.getEmail().isBlank()) {
            throw new IllegalStateException("同步飞书失败：员工缺少邮箱");
        }
        log.info("[mock] 飞书同步员工 {} {}", employee.getEmployeeNo(), employee.getName());
    }
}
