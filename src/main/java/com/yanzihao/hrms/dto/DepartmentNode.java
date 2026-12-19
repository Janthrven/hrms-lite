package com.yanzihao.hrms.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Mutable class (not a record) so the Redis JSON serializer can attach type
 * information for non-final types when caching the department tree.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentNode {
    private Long id;
    private String code;
    private String name;
    private Long parentId;
    private Integer sortOrder;
    private List<DepartmentNode> children;
}
