package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.Department;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface DepartmentMapper {

    @Select("""
            SELECT id, code, name, parent_id, sort_order, created_at, updated_at
            FROM department
            ORDER BY sort_order, id
            """)
    List<Department> findAll();

    @Select("""
            SELECT id, code, name, parent_id, sort_order, created_at, updated_at
            FROM department
            WHERE id = #{id}
            """)
    Department findById(Long id);

    @Select("""
            SELECT id, code, name, parent_id, sort_order, created_at, updated_at
            FROM department
            WHERE code = #{code}
            """)
    Department findByCode(String code);

    @Select("SELECT COUNT(*) FROM department WHERE parent_id = #{parentId}")
    long countByParentId(Long parentId);

    @Select("SELECT COUNT(*) FROM department")
    long count();

    @Insert("""
            INSERT INTO department (code, name, parent_id, sort_order, created_at, updated_at)
            VALUES (#{code}, #{name}, #{parentId}, #{sortOrder}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Department department);

    @Update("""
            UPDATE department
            SET code = #{code}, name = #{name}, parent_id = #{parentId},
                sort_order = #{sortOrder}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int update(Department department);

    @Delete("DELETE FROM department WHERE id = #{id}")
    int deleteById(Long id);
}
