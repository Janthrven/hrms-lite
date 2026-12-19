# 设计说明

本文记录 HRMS Lite 的关键设计取舍，方便面试时讲清楚“为什么这么写”，也方便后续继续迭代。

## 1. 背景与边界

目标不是做一个大而全的 HR SaaS，而是用自己熟悉的 HR 域场景验证 Java 后端能力：

- 组织、员工、权限主数据；
- 入转调离状态流转；
- 旧系统 CSV 数据迁移；
- 飞书 / 电子签 / 门禁集成；
- Redis 幂等、缓存；Kafka 异步事件；
- 单元测试与集成测试。

边界：单模块 Spring Boot 应用，无前端；外部系统为 Mock；Kafka 单节点；JWT 无状态。生产化改造方向见文末。

## 2. 数据模型

核心表：

| 表 | 作用 | 关键约束 |
| --- | --- | --- |
| `sys_user` | 登录用户 | `username` 唯一 |
| `sys_role` / `sys_permission` | 角色、权限 | `code` 唯一 |
| `sys_user_role` / `sys_role_permission` | RBAC 关联 | 联合主键 |
| `department` | 部门树 | `code` 唯一；`parent_id` 自关联 |
| `employee` | 员工主数据 | `employee_no` 唯一 |
| `employee_change` | 入转调离异动 | 记录前后部门、前后状态、操作人 |
| `migration_batch` | 迁移批次 | `batch_no`、`idempotency_key` 唯一 |
| `migration_item` | 迁移逐行结果 | 记录原始行、成功/失败、错误信息 |
| `integration_task` | 外部同步任务 | `task_no`、`idempotency_key` 唯一 |
| `audit_log` | 操作审计 | 只追加 |
| `event_log` | Kafka 消费记录 | `event_id` 唯一，消费幂等 |

## 3. 入转调离状态机

```text
                CONFIRM                  RESIGN
（入职）──> PROBATION ────────> ACTIVE ────────────> RESIGNED
                  \                                  ^
                   \──────────── TRANSFER ───────────/  （调动不改变状态）
```

约束：

- 入职初始状态固定为 `PROBATION`；
- 转正要求当前状态为 `PROBATION`；
- 离职允许 `PROBATION` 或 `ACTIVE`；
- 离职后不允许再调动；
- 调动要求目标部门存在，且部门/岗位至少有一项变化；
- 每次状态变更都写 `employee_change`。

并发处理：

```sql
UPDATE employee
SET status = #{newStatus}, resign_date = #{resignDate}
WHERE id = #{id} AND status = #{expectedStatus}
```

如果受影响行数为 0，说明状态已被其他请求修改，返回 409。这比“先查再改”更安全，但仍然不是完整的乐观锁；后续可以增加 `version` 字段。

## 4. 幂等设计

适用接口：

- `POST /api/migrations/employees`
- `POST /api/integrations/{type}/sync`

请求必须带 `Idempotency-Key` 请求头。

流程：

1. 查业务表（`migration_batch` / `integration_task`）是否已有相同 `idempotency_key`，有则直接返回上次结果；
2. 用 Redis `SET key value NX EX 300` 抢处理锁；抢不到返回 409；
3. 执行业务；
4. 业务表唯一键作为最终兜底；并发插入冲突时回查并返回已有结果。

为什么不全用 Redis？

- Redis 适合做短时间防重和并发控制，但可能过期、丢失；
- 数据库唯一键才是持久化的幂等结果；
- 两者结合：Redis 挡并发，数据库保证最终唯一。

本地开发禁用 Redis 时，`InMemoryIdempotencyService` 用 `ConcurrentHashMap` + 过期时间实现同样的接口。

## 5. CSV 迁移

流程：

```text
上传 CSV
  → OpenCSV 解析（表头归一化：驼峰 / snake_case 都支持）
  → 逐行校验（必填、长度、状态、日期、邮箱）
  → 部门编码存在？工号不存在？
  → 写 employee + employee_change(MIGRATION)
  → 写 migration_item（SUCCESS / FAILED）
  → 更新 migration_batch 统计
```

批次状态：

- 全部成功：`COMPLETED`；
- 部分成功：`PARTIAL_FAILED`；
- 全部失败：`FAILED`。

事务边界：整个批次在一个事务里，单行失败通过捕获预期异常（如重复工号）并继续；非预期异常会回滚整个批次。这样实现简单、结果一致，但大批量导入时会持锁较久。

生产化改进：

- 分片 / 分批提交 + 断点续跑；
- 迁移前预检、迁移后对账；
- 异步任务 + 进度查询；
- 大批量使用 `batch insert` 而不是逐行插入。

## 6. 外部集成

`IntegrationAdapter` 接口按系统类型隔离：

```java
IntegrationType type();
String systemName();
void sync(Employee employee);
```

当前 Mock 实现：

- 飞书：校验邮箱；
- 电子签：校验工号、姓名；
- 门禁：校验手机号。

`IntegrationService` 负责：

- 去重员工 ID、限制单次 200 人；
- 每个员工最多尝试 3 次；
- 记录任务成功/失败数量与状态；
- 写审计、支持幂等重放。

真正接入飞书时，替换 `MockFeishuAdapter` 为真实 HTTP 实现即可，业务层不依赖具体协议。生产化建议：

- 外部请求超时、熔断、限流；
- 回调签名校验；
- 本地消息表 / Outbox + 补偿任务；
- 对账任务，处理“本地成功、外部失败”。

## 7. Kafka 事件

员工生命周期操作完成后发布 `EmployeeEvent` 到 `hrms.employee.events`：

```json
{
  "eventId": "uuid",
  "type": "ONBOARD",
  "employeeId": 7,
  "employeeNo": "E2001",
  "fromStatus": null,
  "toStatus": "PROBATION",
  "fromDeptId": null,
  "toDeptId": 5,
  "operator": "admin",
  "occurredAt": "2026-12-19T06:30:00Z"
}
```

消费端写 `event_log`，`event_id` 唯一键保证重复消费不会重复入库。当前消费失败只记录日志，生产化需加：重试、死信队列、告警、监控 lag。

注意：当前实现是“先写库，再发 Kafka”，极端情况下可能出现“库成功、消息没发出去”。生产化推荐 Outbox：业务数据和待发事件在同一事务里写入，再由后台任务可靠投递。

## 8. 缓存

部门树使用 Spring Cache：

- Redis profile：`RedisCacheManager`，5 分钟 TTL；
- 本地 profile：`ConcurrentMapCacheManager`；
- 部门新增/修改/删除时 `@CacheEvict(allEntries = true)`。

取舍：缓存整棵树，读多写少，简单有效；代价是部门变更后有一小段可接受的缓存失效窗口，以及大组织树的全量缓存会占内存。后续可以按租户/层级缓存，或改用版本号。

## 9. 安全与 RBAC

- 登录：`AuthenticationManager` + BCrypt；
- 令牌：JWT（HS256，8 小时）；
- 过滤器：解析 Bearer token，加载用户权限，放入 `SecurityContext`；
- 权限：`@PreAuthorize("hasAuthority('employee:read')")`；
- 401/403 返回统一 JSON；
- 审计：关键写操作记录操作人、动作、资源和详情。

注意：JWT 无状态，目前无法主动失效；生产可以加短过期 + refresh token，或用 Redis 维护黑名单。

## 10. 测试策略

- 纯单元测试：CSV 解析、员工状态流转（Mockito）；
- 集成测试：`@SpringBootTest` + MockMvc + H2，覆盖登录、401、入职→转正；
- 本地开发 profile 不依赖 Docker，方便快速验证；
- 完整栈已在本机用便携 MySQL 8.0.29 / Redis 5.0.14.1 / Kafka 3.9.1 验证；Docker Compose 配置已提供，但本机没有安装 Docker，尚未执行 `docker compose up --build`。

测试里没有使用 Testcontainers，因为本地机器没有 Docker；后续可以加 Testcontainers 集成测试，进一步贴近 MySQL/Redis/Kafka 的真实行为。

## 11. 后续迭代

1. Outbox / 本地消息表，解决“写库成功、发消息失败”；
2. MySQL 分页与索引压测；慢 SQL 记录；
3. 迁移任务分片、断点续跑；
4. JWT 刷新与失效；
5. 部门/员工查询缓存细化；
6. 前端页面（Vue 3）或简单 H5；
7. Testcontainers + GitHub Actions 服务容器；
8. 可观测性：traceId、Prometheus、日志聚合。
