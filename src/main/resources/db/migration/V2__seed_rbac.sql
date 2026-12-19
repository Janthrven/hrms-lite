INSERT INTO sys_role (id, code, name) VALUES
    (1, 'ADMIN', '系统管理员'),
    (2, 'HR', 'HR 业务人员'),
    (3, 'VIEWER', '只读用户');

INSERT INTO sys_permission (id, code, name) VALUES
    (1, 'dept:read', '查看组织架构'),
    (2, 'dept:write', '维护组织架构'),
    (3, 'employee:read', '查看员工'),
    (4, 'employee:write', '维护员工'),
    (5, 'employee:lifecycle', '办理入转调离'),
    (6, 'migration:write', '执行数据迁移'),
    (7, 'integration:write', '执行外部系统同步'),
    (8, 'audit:read', '查看审计日志'),
    (9, 'migration:read', '查看迁移批次');

INSERT INTO sys_role_permission (role_id, permission_id) VALUES
    (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9),
    (2, 1), (2, 2), (2, 3), (2, 4), (2, 5), (2, 6), (2, 7), (2, 8), (2, 9),
    (3, 1), (3, 3);
