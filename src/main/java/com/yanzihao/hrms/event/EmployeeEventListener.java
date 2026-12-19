package com.yanzihao.hrms.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yanzihao.hrms.domain.EventLog;
import com.yanzihao.hrms.mapper.EventLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.kafka", name = "enabled", havingValue = "true")
public class EmployeeEventListener {

    private final EventLogMapper eventLogMapper;
    private final ObjectMapper objectMapper;

    public EmployeeEventListener(EventLogMapper eventLogMapper, ObjectMapper objectMapper) {
        this.eventLogMapper = eventLogMapper;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = EventTopics.EMPLOYEE_EVENTS)
    public void onEmployeeEvent(String payload) {
        try {
            EmployeeEvent event = objectMapper.readValue(payload, EmployeeEvent.class);
            if (eventLogMapper.findByEventId(event.eventId()) != null) {
                log.info("Skip duplicate employee event {}", event.eventId());
                return;
            }
            eventLogMapper.insert(EventLog.builder()
                    .eventId(event.eventId())
                    .eventType(event.type().name())
                    .payload(payload)
                    .build());
            log.info("Consumed employee event {} type={}", event.eventId(), event.type());
        } catch (DuplicateKeyException ex) {
            log.info("Duplicate employee event ignored by unique key");
        } catch (Exception ex) {
            log.error("Failed to consume employee event payload={}", payload, ex);
        }
    }
}
