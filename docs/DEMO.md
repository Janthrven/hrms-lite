# 演示脚本（3–5 分钟）

## 0. 启动

```bash
mvn spring-boot:run
```

打开 <http://localhost:8080/swagger-ui.html>。

## 1. 登录

`POST /api/auth/login`

```json
{"username":"admin","password":"admin123"}
```

复制返回的 `data.token`，点 Swagger 右上角 Authorize，粘贴 token。

## 2. 看组织树

`GET /api/departments/tree`

## 3. 入职 + 转正 + 调动

`POST /api/employees`

```json
{
  "employeeNo": "E2001",
  "name": "陈一",
  "deptId": 5,
  "position": "Java 开发工程师",
  "email": "chenyi@example.com",
  "mobile": "13900000001",
  "hireDate": "2026-12-19"
}
```

记住返回的 `data.id`。

- `POST /api/employees/{id}/confirm`，body `{}` → 状态变成 `ACTIVE`
- `POST /api/employees/{id}/transfer`：

```json
{"deptId": 6, "position": "后端开发工程师", "effectiveDate": "2026-12-20", "remark": "项目需要"}
```

- `GET /api/employees/{id}/changes` → 看到 ONBOARD / CONFIRM / TRANSFER 三条异动。

## 4. CSV 迁移（展示部分失败 + 幂等）

`POST /api/migrations/employees`

- Header：`Idempotency-Key: demo-mig-001`
- Form：`file` = `samples/employees-with-errors.csv`

返回：

- `batch.status = PARTIAL_FAILED`
- `items` 里成功和失败行逐条列出；
- 重复执行同样的 key，返回同一批次，不会重复导入。

## 5. 外部系统同步（Mock）

`POST /api/integrations/FEISHU/sync`

- Header：`Idempotency-Key: demo-sync-001`
- Body：`{"employeeIds":[1,2]}`

返回任务：`COMPLETED`，`successCount = 2`。重复调用同一 key，返回同一任务。

## 6. 审计

`GET /api/audit-logs?page=1&size=20`

看到登录、入职、转正、调动、迁移、同步等操作。

## 7. 如用 Docker（完整栈）

```bash
docker compose up --build
```

Kafka 消费记录会写入 `event_log` 表；启动日志中可以看到 `Consumed employee event`。
