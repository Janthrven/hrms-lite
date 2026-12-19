# HRMS Lite · 人事主数据与流程平台

> GitHub 仓库：<https://github.com/Janthrven/hrms-lite>

一个用 **Java / Spring Boot** 实现的企业人事后端学习项目：组织架构、员工主数据、入转调离、RBAC、CSV 数据迁移、飞书/电子签/门禁 Mock 集成、审计日志、Redis 幂等与 Kafka 事件。

> 这是个人学习项目，不是库洛游戏的生产系统。飞书、电子签、门禁都是 **Mock Adapter**，用于验证接口契约、重试、幂等和最终一致性设计。

## 为什么做这个项目

我在台达电子做了 4.8 年 .NET 后端，长期维护 HR 域的 AUT / EMP / ORG / TLT 系统。转 Java 时我不想只做增删改查的玩具项目，就用自己熟悉的 HR 业务场景，把 Java 技术栈完整走一遍：

- 组织、员工、权限这些主数据怎么建模；
- 入转调离怎么做状态机、并发更新和异动留痕；
- 旧系统 CSV 迁移怎么做校验、幂等、失败明细和对账；
- 外部系统（飞书、电子签、门禁）怎么用 Adapter 隔离、重试和补偿；
- Redis、Kafka 在真实业务流程里应该放在哪一层。

## 功能

| 模块 | 能力 |
| --- | --- |
| 认证 / RBAC | 登录签发 JWT、角色-权限-用户模型、方法级权限控制 |
| 组织架构 | 部门树、部门 CRUD、父子关系校验、缓存 |
| 员工主数据 | 分页搜索、入职、转正、调动、离职、异动记录 |
| 数据迁移 | CSV 批量导入、逐行校验、失败明细、幂等重放 |
| 外部集成 | 飞书 / 电子签 / 门禁 Adapter，失败重试，任务记录 |
| 审计 | 关键操作审计日志，分页查询 |
| 事件 | Kafka 发布员工生命周期事件，消费端按 event_id 幂等写入事件表 |

## 技术栈

- Java 21、Spring Boot 3.5、Maven 3.9
- MyBatis（XML + 注解）、MySQL 8 / H2（本地开发）
- Redis 7（幂等锁、部门树缓存）
- Kafka 3.9（员工事件）
- Spring Security + JWT（JJWT 0.12）
- Flyway 数据库版本管理、OpenCSV、Springdoc OpenAPI
- JUnit 5、Spring Boot Test、Mockito
- Docker Compose、GitHub Actions

## 架构

```mermaid
flowchart LR
    C[Client / Swagger] --> API[Controller]
    API --> SEC[Spring Security + JWT]
    SEC --> SVC[Service]
    SVC --> MAP[MyBatis Mapper]
    MAP --> MYSQL[(MySQL 8 / H2)]
    SVC --> REDIS[(Redis 7)]
    SVC --> KAFKA[[Kafka 3.9]]
    KAFKA --> CONSUMER[EmployeeEventListener]
    CONSUMER --> MYSQL
    SVC --> ADP[Feishu / ESign / Access Mock Adapters]
```

分层：`Controller` 只负责参数校验和返回包装；`Service` 负责业务规则、事务、幂等和事件；`Mapper` 负责 SQL。统一返回 `ApiResponse<T>`，全局异常处理，错误码与 HTTP 状态对齐。

## 核心设计

### 1. 入转调离状态机

```text
ONBOARD          CONFIRM           RESIGN
  └──> PROBATION ───────> ACTIVE ───────> RESIGNED
               \                 /
                \── TRANSFER ──/   （调动保持状态，只改部门/岗位）
```

- 转正只允许 `PROBATION -> ACTIVE`。
- 离职允许 `PROBATION / ACTIVE -> RESIGNED`。
- 调动只允许非离职状态，且记录 `from_dept_id` / `to_dept_id`。
- 状态更新 SQL 带 `WHERE status = #{expectedStatus}`，受影响行数为 0 时返回 409，避免并发状态覆盖。
- 每次变化写 `employee_change`，保证异动可追溯。

### 2. 幂等与请求防重

数据迁移和外部系统同步都要求 `Idempotency-Key`。

- 先查业务表唯一的 `idempotency_key`：已存在则直接返回上次结果（重放）。
- 再用 Redis `SET NX EX` 抢一个 5 分钟处理锁，防止并发重复处理。
- 业务表唯一键是最终兜底；Redis 锁是性能优化。
- 本地开发 Redis 关闭时，使用内存实现；Docker profile 使用真实 Redis。

相关代码：`MigrationService`、`IntegrationService`、`idempotency/` 包。

### 3. CSV 数据迁移

流程：上传 CSV → 解析表头（支持 snake_case）→ 逐行校验 → 部门/工号唯一性检查 → 写入员工和异动记录 → 保存逐行结果 → 更新批次统计。

- 部分行失败不会中断整个批次；批次状态为 `COMPLETED` / `PARTIAL_FAILED` / `FAILED`。
- 重复工号、部门不存在、邮箱格式错误、状态非法、日期格式错误都会落到逐行错误信息里。
- 迁移批次和明细可在 `GET /api/migrations/{batchNo}` 查询，便于对账。
- 示例文件：[samples/employees.csv](samples/employees.csv)、[samples/employees-with-errors.csv](samples/employees-with-errors.csv)。

### 4. 外部系统集成

`IntegrationAdapter` 按系统类型隔离实现，当前是 Mock：

- `MockFeishuAdapter`：校验邮箱；
- `MockESignAdapter`：校验工号/姓名；
- `MockAccessControlAdapter`：校验手机号。

真正接飞书/电子签时，只需替换 Adapter 实现和配置，业务服务不需要改。同步任务支持每员工最多 3 次重试、成功/失败计数、任务记录；接入真实系统时建议再增加本地消息表 / Outbox 和回调对账。

### 5. Kafka 事件

- 员工入职、转正、调动、离职后发布 `EmployeeEvent` 到 `hrms.employee.events`。
- 消费端写入 `event_log`，利用 `event_id` 唯一键做消费幂等。
- 本地开发 `app.kafka.enabled=false`，用日志发布器代替；Docker profile 启用真实 Kafka。
- 生产化还可以补充：Outbox、死信队列、监控告警。

### 6. RBAC

`sys_user` / `sys_role` / `sys_permission` / `sys_user_role` / `sys_role_permission`。登录成功返回角色和权限码，接口通过 `@PreAuthorize("hasAuthority('employee:read')")` 控制。

默认账号（仅用于本地演示）：

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | admin123 | ADMIN（全部权限） |
| hr | hr123 | HR（业务读写 + 迁移 + 集成 + 审计） |
| viewer | viewer123 | VIEWER（只读） |

## 快速开始

### 方式 A：本地开发（H2，无需 Docker）

要求：JDK 21、Maven 3.9+（或使用仓库里的 Maven Wrapper）。

```bash
git clone https://github.com/Janthrven/hrms-lite.git
cd hrms-lite
mvn spring-boot:run
```

- 默认 profile：`dev`
- 数据库：H2 文件库 `./data/hrms`
- Redis / Kafka：默认关闭，使用内存幂等与日志事件发布器
- Swagger：<http://localhost:8080/swagger-ui.html>
- H2 Console：<http://localhost:8080/h2-console>（JDBC URL：`jdbc:h2:file:./data/hrms;MODE=MySQL;DATABASE_TO_LOWER=TRUE`，用户 `sa`，空密码）

### 方式 B：完整栈（MySQL + Redis + Kafka）

需要 Docker Desktop / Docker Engine：

```bash
docker compose up --build
```

> `app` 服务设置了 `restart: unless-stopped`：MySQL 首次初始化时会短暂重启一次，若应用恰好在这时启动失败，Docker 会自动重试。

- 应用：<http://localhost:8080>
- Swagger：<http://localhost:8080/swagger-ui.html>
- MySQL：`localhost:3306`，库 `hrms`，用户 `hrms / hrms`
- Redis：`localhost:6379`
- Kafka：`localhost:9092`

应用启动时 Flyway 自动建表，`DataInitializer` 写入演示账号、部门、员工。

### 测试

```bash
mvn test
```

覆盖：

- `CsvEmployeeParserTest`：表头归一化、snake_case、必填列校验；
- `EmployeeServiceTest`：转正状态流转、非法状态拒绝；
- `DepartmentCacheSerializationTest`：部门树在 Redis JSON 序列化下可往返；
- `AuthAndLifecycleIntegrationTest`：登录、RBAC、未登录 401、入职→转正端到端。

### 本地验证记录

- H2 `dev` profile：10 个自动化测试全部通过；接口冒烟测试通过（登录、部门树、入职→转正→调动、CSV 迁移、幂等重放、外部同步、审计）。
- 本地便携服务：MySQL 8.0.29 + Redis 5.0.14.1 + Kafka 3.9.1 验证了完整链路；部门树缓存二次读取正常；Kafka 消费写入 `event_log`（入职/转正/调动共 3 条事件）。
- Docker Compose：Windows 11 + Docker Desktop 4.103.0（Hyper-V 后端）/ Engine 29.10.2 / Compose 5.8.1；`docker compose up --build` 完成镜像构建并启动 MySQL 8.4.13、Redis 7.4.12、Kafka 3.9.0 和应用；首次启动遇到 MySQL 初始化阶段短暂重启导致连接被拒，为 `app` 增加 `restart: unless-stopped` 后应用自动恢复，`/actuator/health` 返回 UP（MySQL、Redis），Swagger 正常；`scripts/smoke-test.mjs` 全部通过（登录、部门树、入职→转正→调动、CSV 迁移及幂等重放、飞书同步及幂等重放、审计）；Kafka 消费者成功消费入职/转正/调动 3 条事件并写入 `event_log`。
- 本地便携 Redis 5.0.14.1 的 `/actuator/health` Redis health indicator 仍有兼容问题；Docker Compose 使用 Redis 7.4.12，health indicator 已验证为 UP（version 7.4.12）。

## API 示例

先登录拿 token：

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

后续请求带 `Authorization: Bearer <token>`。

```bash
# 部门树
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/departments/tree

# 员工列表（可按 keyword / deptId / status 过滤）
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/employees?page=1&size=10"

# 员工入职
curl -X POST http://localhost:8080/api/employees \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"employeeNo":"E2001","name":"陈一","deptId":5,"position":"Java 开发工程师","email":"chenyi@example.com","mobile":"13900000001","hireDate":"2026-12-19"}'

# 转正
curl -X POST http://localhost:8080/api/employees/1/confirm \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{}'

# CSV 迁移（Idempotency-Key 必填）
curl -X POST http://localhost:8080/api/migrations/employees \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: demo-migration-001" \
  -F "file=@samples/employees.csv"

# 同步到飞书（Mock Adapter）
curl -X POST http://localhost:8080/api/integrations/FEISHU/sync \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: demo-feishu-001" \
  -H "Content-Type: application/json" \
  -d '{"employeeIds":[1,2]}'

# 审计日志
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/audit-logs?page=1&size=20"
```

> 迁移示例里 `employees-with-errors.csv` 同时包含成功行和失败行，可以演示 `PARTIAL_FAILED` 与逐行错误明细。

## 目录结构

```text
src/main/java/com/yanzihao/hrms
├── common/        ApiResponse、全局异常、分页、安全上下文工具
├── config/        Security、OpenAPI、Cache、数据初始化
├── controller/    REST 接口
├── domain/        实体与枚举
├── dto/           请求/响应对象
├── event/         领域事件、Kafka 发布与消费
├── idempotency/   Redis / 内存幂等锁
├── integration/   外部系统 Adapter（Mock）
├── mapper/        MyBatis Mapper
├── security/      JWT、UserDetails
└── service/       业务服务
src/main/resources
├── db/migration/  Flyway SQL
├── mapper/        MyBatis XML
└── application*.yml
```

## 已知限制

- 外部系统为 Mock，不是真实飞书/电子签/门禁调用。
- 迁移在单事务内执行；大数据量时建议改为分片 + 断点续跑 + 单独的对账任务。
- JWT 无状态，暂未实现刷新令牌和主动失效；生产可加 Redis 黑名单或短过期 + refresh token。
- 没有前端页面，使用 Swagger 和接口调用演示。
- Kafka 消费异常目前记录日志，生产建议接入重试队列/死信队列与告警。

## 更多

- [设计说明](docs/DESIGN.md)
- [面试讲稿与可能的问题](docs/INTERVIEW.md)
