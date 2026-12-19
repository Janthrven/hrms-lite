package com.yanzihao.hrms.dto;

import java.util.List;

public record DepartmentNode(
        Long id,
        String code,
        String name,
        Long parentId,
        Integer sortOrder,
        List<DepartmentNode> children
) {
}
