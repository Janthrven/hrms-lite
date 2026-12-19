package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.EmployeeChange;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface EmployeeChangeMapper {

    @Insert("""
            INSERT INTO employee_change
                (employee_id, change_type, from_dept_id, to_dept_id, from_status, to_status,
                 effective_date, remark, operator, created_at)
            VALUES
                (#{employeeId}, #{changeType}, #{fromDeptId}, #{toDeptId}, #{fromStatus}, #{toStatus},
                 #{effectiveDate}, #{remark}, #{operator}, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(EmployeeChange change);

    @Select("""
            SELECT id, employee_id, change_type, from_dept_id, to_dept_id, from_status, to_status,
                   effective_date, remark, operator, created_at
            FROM employee_change
            WHERE employee_id = #{employeeId}
            ORDER BY id DESC
            """)
    List<EmployeeChange> findByEmployeeId(Long employeeId);
}
