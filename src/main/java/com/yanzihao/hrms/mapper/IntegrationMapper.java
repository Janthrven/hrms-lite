package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.IntegrationTask;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface IntegrationMapper {

    @Select("""
            SELECT id, task_no, idempotency_key, type, target_count, success_count,
                   failed_count, status, operator, created_at
            FROM integration_task
            WHERE idempotency_key = #{key}
            """)
    IntegrationTask findByKey(String key);

    @Select("""
            SELECT id, task_no, idempotency_key, type, target_count, success_count,
                   failed_count, status, operator, created_at
            FROM integration_task
            WHERE task_no = #{taskNo}
            """)
    IntegrationTask findByTaskNo(String taskNo);

    @Insert("""
            INSERT INTO integration_task
                (task_no, idempotency_key, type, target_count, success_count, failed_count,
                 status, operator, created_at)
            VALUES
                (#{taskNo}, #{idempotencyKey}, #{type}, #{targetCount}, #{successCount},
                 #{failedCount}, #{status}, #{operator}, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(IntegrationTask task);

    @Update("""
            UPDATE integration_task
            SET success_count = #{successCount}, failed_count = #{failedCount}, status = #{status}
            WHERE id = #{id}
            """)
    int update(@Param("id") Long id,
               @Param("successCount") int successCount,
               @Param("failedCount") int failedCount,
               @Param("status") String status);
}
