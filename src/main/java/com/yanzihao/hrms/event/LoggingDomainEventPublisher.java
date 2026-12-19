package com.yanzihao.hrms.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.kafka", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LoggingDomainEventPublisher implements DomainEventPublisher {

    @Override
    public void publish(EmployeeEvent event) {
        log.info("Employee event (Kafka disabled): id={}, type={}, employeeNo={}, {} -> {}",
                event.eventId(), event.type(), event.employeeNo(), event.fromStatus(), event.toStatus());
    }
}
