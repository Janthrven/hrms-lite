package com.yanzihao.hrms.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrationItem {
    private Long id;
    private Long batchId;
    private Integer rowNo;
    private String employeeNo;
    private String name;
    private String deptCode;
    private String rawData;
    private String status;
    private String errorMessage;
}
