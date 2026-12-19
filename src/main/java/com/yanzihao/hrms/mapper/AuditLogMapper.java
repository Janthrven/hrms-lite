package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.AuditLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AuditLogMapper {

    @Insert("""
            INSERT INTO audit_log (username, action, resource, detail, created_at)
            VALUES (#{username}, #{action}, #{resource}, #{detail}, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AuditLog log);

    @Select("""
            SELECT id, username, action, resource, detail, created_at
            FROM audit_log
            ORDER BY id DESC
            LIMIT #{size} OFFSET #{offset}
            """)
    List<AuditLog> findPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM audit_log")
    long count();
}
