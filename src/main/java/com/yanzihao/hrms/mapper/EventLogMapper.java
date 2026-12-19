package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.EventLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EventLogMapper {

    @Select("""
            SELECT id, event_id, event_type, payload, consumed_at
            FROM event_log
            WHERE event_id = #{eventId}
            """)
    EventLog findByEventId(String eventId);

    @Insert("""
            INSERT INTO event_log (event_id, event_type, payload, consumed_at)
            VALUES (#{eventId}, #{eventType}, #{payload}, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(EventLog log);
}
