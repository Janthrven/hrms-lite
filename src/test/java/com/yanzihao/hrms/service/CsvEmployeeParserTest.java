package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.dto.CsvEmployeeRow;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvEmployeeParserTest {

    private final CsvEmployeeParser parser = new CsvEmployeeParser();

    @Test
    void parsesValidRowsAndNormalizesHeader() {
        String csv = "employeeNo,name,deptCode,position,email,mobile,status,hireDate\n"
                + "E1001,张三,RD-BE,Java 开发工程师,zhangsan@example.com,13800000001,ACTIVE,2026-12-01\n"
                + "E1002,李四,HR,HRBP,lisi@example.com,13800000002,PROBATION,2026-12-10\n";

        List<CsvEmployeeRow> rows = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertEquals(2, rows.size());
        assertEquals(1, rows.get(0).rowNo());
        assertEquals("E1001", rows.get(0).employeeNo());
        assertEquals("张三", rows.get(0).name());
        assertEquals("RD-BE", rows.get(0).deptCode());
        assertEquals("2026-12-01", rows.get(0).hireDate());
    }

    @Test
    void supportsSnakeCaseHeaders() {
        String csv = "employee_no,name,dept_code,position,email,mobile,status,hire_date\n"
                + "E1003,王五,RD-FE,Vue 开发工程师,wangwu@example.com,13800000003,ACTIVE,2026-11-01\n";

        List<CsvEmployeeRow> rows = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertEquals(1, rows.size());
        assertEquals("E1003", rows.get(0).employeeNo());
        assertEquals("RD-FE", rows.get(0).deptCode());
    }

    @Test
    void rejectsMissingRequiredColumn() {
        String csv = "name,deptCode\n张三,RD-BE\n";

        assertThrows(BusinessException.class, () -> parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))));
    }
}
