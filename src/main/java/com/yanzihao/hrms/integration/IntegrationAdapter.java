package com.yanzihao.hrms.integration;

import com.yanzihao.hrms.domain.Employee;

public interface IntegrationAdapter {

    IntegrationType type();

    String systemName();

    /**
     * Push one employee to the external system. Throw when the sync fails.
     */
    void sync(Employee employee);
}
