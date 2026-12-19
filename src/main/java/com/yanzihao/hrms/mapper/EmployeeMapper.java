package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.Employee;
import com.yanzihao.hrms.domain.EmployeeStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface EmployeeMapper {

    List<Employee> search(@Param("keyword") String keyword,
                          @Param("deptId") Long deptId,
                          @Param("status") String status,
                          @Param("offset") int offset,
                          @Param("size") int size);

    long count(@Param("keyword") String keyword,
               @Param("deptId") Long deptId,
               @Param("status") String status);

    Employee findById(Long id);

    Employee findByEmployeeNo(String employeeNo);

    int insert(Employee employee);

    int updateStatus(@Param("id") Long id,
                     @Param("expectedStatus") EmployeeStatus expectedStatus,
                     @Param("newStatus") EmployeeStatus newStatus,
                     @Param("resignDate") LocalDate resignDate);

    int transfer(@Param("id") Long id,
                 @Param("deptId") Long deptId,
                 @Param("position") String position);

    long countByDeptId(Long deptId);

    long countAll();

    List<Employee> findByIds(@Param("ids") List<Long> ids);
}
