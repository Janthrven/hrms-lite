package com.yanzihao.hrms.event;

public interface DomainEventPublisher {

    void publish(EmployeeEvent event);
}
