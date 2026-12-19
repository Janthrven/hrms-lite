package com.yanzihao.hrms.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventLog {
    private Long id;
    private String eventId;
    private String eventType;
    private String payload;
    private LocalDateTime consumedAt;
}
