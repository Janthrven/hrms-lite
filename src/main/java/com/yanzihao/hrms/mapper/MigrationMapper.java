package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.MigrationBatch;
import com.yanzihao.hrms.domain.MigrationItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MigrationMapper {

    @Select("""
            SELECT id, batch_no, idempotency_key, file_name, total_count, success_count,
                   failed_count, status, operator, created_at
            FROM migration_batch
            WHERE idempotency_key = #{key}
            """)
    MigrationBatch findBatchByKey(String key);

    @Select("""
            SELECT id, batch_no, idempotency_key, file_name, total_count, success_count,
                   failed_count, status, operator, created_at
            FROM migration_batch
            WHERE batch_no = #{batchNo}
            """)
    MigrationBatch findBatchByNo(String batchNo);

    @Insert("""
            INSERT INTO migration_batch
                (batch_no, idempotency_key, file_name, total_count, success_count, failed_count,
                 status, operator, created_at)
            VALUES
                (#{batchNo}, #{idempotencyKey}, #{fileName}, #{totalCount}, #{successCount},
                 #{failedCount}, #{status}, #{operator}, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertBatch(MigrationBatch batch);

    @Update("""
            UPDATE migration_batch
            SET total_count = #{totalCount}, success_count = #{successCount},
                failed_count = #{failedCount}, status = #{status}
            WHERE id = #{id}
            """)
    int updateBatch(@Param("id") Long id,
                    @Param("totalCount") int totalCount,
                    @Param("successCount") int successCount,
                    @Param("failedCount") int failedCount,
                    @Param("status") String status);

    @Insert("""
            INSERT INTO migration_item
                (batch_id, row_no, employee_no, name, dept_code, raw_data, status, error_message)
            VALUES
                (#{batchId}, #{rowNo}, #{employeeNo}, #{name}, #{deptCode}, #{rawData},
                 #{status}, #{errorMessage})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertItem(MigrationItem item);

    @Select("""
            SELECT id, batch_id, row_no, employee_no, name, dept_code, raw_data, status, error_message
            FROM migration_item
            WHERE batch_id = #{batchId}
            ORDER BY row_no
            """)
    List<MigrationItem> findItemsByBatchId(Long batchId);
}
