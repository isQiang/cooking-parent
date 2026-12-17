# cooking API

多模块后端基础架构：Spring Boot 3.5 + Java 21 + MySQL 8.4 LTS + Redis 7.4。

## 本地启动

```bash
docker compose up -d
mvn -pl cooking-websrv -am spring-boot:run
```

启动后可访问：

- `GET http://localhost:8080/api/v1/health`：应用检查
- `GET http://localhost:8080/actuator/health`：Spring Actuator 健康检查

## 模块职责

- `cooking-websrv`：启动模块、Controller、Web 安全响应头和 Flyway 入口。
- `cooking-service`：按业务包组织业务逻辑；认证业务位于 `com.cooking.auth`，只注入 Manager。
- `cooking-dao`：实体、MyBatis Mapper/XML、Manager；可直接执行的数据库脚本是 [cooking-schema.sql](cooking-dao/src/main/resources/cooking-schema.sql)。
- `cooking-base`：请求头常量、登录结果、Session Bean、全局异常处理。
- `cooking-common`：统一响应、异常、Redis Key、枚举和工具类。

所有 Java 包统一使用 `com.cooking` 前缀。

## 认证接口

认证接口要求 `X-Cooking-Timestamp`、`X-Cooking-Nonce`、`X-Cooking-Sign`。签名为：

`HMAC-SHA256(secret, timestamp + "\\n" + nonce + "\\n" + requestPath)`

服务端限制时间窗 5 分钟、nonce 只能使用一次、同 IP 每分钟最多 10 次认证请求；短信验证码哈希存 Redis 5 分钟并在成功校验后删除，密码使用 BCrypt。生产环境必须设置 `COOKING_REQUEST_SECRET` 和长度至少 32 字节的 `COOKING_JWT_SECRET`，并通过 HTTPS 传输。

- `POST /api/v1/auth/sms/send`：发送短信验证码
- `POST /api/v1/auth/login/sms`：手机号 + 验证码登录
- `POST /api/v1/auth/login/password`：用户名 + 密码登录

数据库表结构由 Flyway 自动执行，迁移脚本位于 `cooking-websrv/src/main/resources/db/migration`；完整可手工执行脚本位于 DAO 模块。生产环境请通过环境变量覆盖数据库和 Redis 密码，不要使用 Compose 中的开发密码。
