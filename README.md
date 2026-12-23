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

- `cooking-websrv`：启动模块、Controller、Web 安全响应头、登录拦截器和 Flyway 入口。
- `cooking-service`：按业务包组织业务逻辑；认证业务位于 `com.cooking.auth`，只注入 Manager。
- `cooking-dao`：实体、MyBatis Mapper/XML、Manager；可直接执行的数据库脚本是 [cooking-schema.sql](cooking-dao/src/main/resources/cooking-schema.sql)。
- `cooking-base`：请求头常量、登录结果、Session Bean、`@RequireLogin` 注解、全局异常处理。
- `cooking-common`：统一响应、异常、Redis Key、枚举和工具类。

所有 Java 包统一使用 `com.cooking` 前缀。

## 认证接口

认证接口要求 `X-Cooking-Timestamp`、`X-Cooking-Nonce`、`X-Cooking-Sign`。签名为：

`HMAC-SHA256(secret, timestamp + "\n" + nonce + "\n" + requestPath)`

服务端限制时间窗 5 分钟、nonce 只能使用一次、同 IP 每分钟最多 10 次认证请求；短信验证码哈希存 Redis 5 分钟并在成功校验后删除，密码使用 BCrypt。生产环境必须设置 `COOKING_REQUEST_SECRET` 和长度至少 32 字节的 `COOKING_JWT_SECRET`，并通过 HTTPS 传输。

- `POST /api/v1/auth/sms/send`：发送短信验证码
- `POST /api/v1/auth/login/sms`：手机号 + 验证码登录
- `POST /api/v1/auth/login/password`：用户名 + 密码登录
- `POST /api/v1/auth/register`：手机号 + 用户名 + 密码注册
- `POST /api/v1/auth/login/wechat`：微信小程序 `wx.login` 的 code 登录（首次自动注册），需配置 `COOKING_WX_APPID` / `COOKING_WX_SECRET`

登录成功返回 `{ token, expiresIn, userId, username }`；业务接口携带 `Authorization: Bearer <token>`。

## 业务接口（对齐 cooking-minipro 小程序）

统一响应结构 `{ code: 0, message: "success", data: ... }`，`code === 0` 表示成功。
标注 🔒 的接口需登录；其余为可选登录（匿名返回平台数据，登录后返回个性化数据）。

### 首页 / 推荐（services/banner.ts、feed.ts、recommend.ts，pages/index）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/home/banners` | 轮播图列表（BannerItem[]） |
| GET | `/api/v1/home/announcements` | 小公告栏（string[]） |
| GET | `/api/v1/home/flip-dishes` | 翻牌「今天吃什么」3 道菜；登录后按评分/收藏口味画像推荐 |
| GET | `/api/v1/home/dishes` | 首页小炒列表：平台推荐 + 我的公开记录，参数 `keyword/category/spicy/flavor/page/pageSize`，返回 `{ list, total, page, pageSize, totalPages }` |
| GET | `/api/v1/home/dishes/{id}` | 菜品详情（统一 id：`rec-xxx` / `user-{记录id}`），不存在时 data 为 null |
| GET | `/api/v1/recommend/dishes` | 推荐页菜谱筛选，参数 `keyword/category/spicy/flavor/sort` |
| GET | `/api/v1/changelog` | 版本更新内容（ChangelogEntry[]） |

`category`：`meat/veg/egg/other/all`；`spicy`：`0~3/all`；`flavor`：`home/sweet_sour/sour_spicy/mala/garlic/light/sauce/all`。
列表项为完整视图模型（含 `stars/ratingText/isFavorite/myRating/sourceLabel` 等），前端可直接渲染。

### 做菜记录 🔒（services/dish.ts，pages/record、my-records）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/dishes` | 我的全部记录（DishRecord[]，创建时间倒序） |
| POST | `/api/v1/dishes` | 记一道菜（NewDishInput，返回完整记录） |
| PUT | `/api/v1/dishes/{id}` | 编辑记录；仅「仅自己可见且非拿手好菜」可编辑（否则 403），不存在 404 |
| DELETE | `/api/v1/dishes/{id}` | 删除记录（同时清理指向它的收藏/评分） |
| PUT | `/api/v1/dishes/{id}/public` | 展示到首页开关，body `{ isPublic }` |
| PUT | `/api/v1/dishes/{id}/specialty` | 拿手好菜开关，body `{ isSpecialty }`；超出上限返回 400 + 提示 |
| GET | `/api/v1/dishes/specialties` | 拿手好菜列表（视图模型，最多 3 道） |

拿手好菜上限读 `app_configs.specialty_limit`（默认 3，「扩容联系管理员」即改该配置）。

### 收藏 / 评分 🔒（services/feed.ts，pages/dish-detail、dish-list）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/favorites/toggle` | 切换收藏，body `{ dishId }`，返回 `{ favorited }` |
| GET | `/api/v1/favorites` | 我的收藏列表（最新收藏在前，已删除/下架的菜自动跳过） |
| GET | `/api/v1/favorites/ids` | 收藏 id 列表（统计数量用） |
| POST | `/api/v1/ratings` | 打 1~5 星，body `{ dishId, rating }`，返回更新后的菜品视图 |

评分口径与小程序一致：平台菜的用户评分展示时并入平均分（人数 +1）；用户自己的菜评分同时写回记录（影响等级平均分）。

### 用户 🔒（services/user.ts，pages/mine、profile-edit）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/user/profile` | 个人资料（UserProfile，joinedAt 为毫秒时间戳） |
| PUT | `/api/v1/user/profile` | 更新资料 `{ nickname?, bio?, avatarUrl? }`；昵称 ≤12 字、简介 ≤40 字，头像占位字按昵称首字重算 |
| GET | `/api/v1/user/stats` | 「我的」页统计：收录数/平均分/常做分类 + 收藏/拿手/发布数量 + 10 级称号进度（LevelInfo） |

### 使用意见 🔒（services/feedback.ts，pages/feedback）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/feedback` | 我的意见列表（最新在前，含 adopted 标志） |
| POST | `/api/v1/feedback` | 提交意见 `{ content }`（非空、≤200 字，默认未采纳） |

### 媒体上传 🔒（services/media.ts）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/media/upload` | multipart 上传，字段 `file`，`type=image/video`；图片 ≤10MB、视频 ≤50MB，返回 `{ url, size, type }` |

小程序侧用 `wx.uploadFile` 对接，返回的 `url` 直接写入做菜记录的 images/steps/video 或头像。
上传目录 `cooking.upload.dir`（默认 `./uploads`），URL 前缀 `cooking.upload.url-prefix`（生产改为 HTTPS 域名并配置 downloadFile 合法域名）。

### 暂未开放

- 「下厨奖励」页为占位页，暂无后端接口。

## 数据库

数据库表结构由 Flyway 自动执行，迁移脚本位于 `cooking-websrv/src/main/resources/db/migration`（V1 用户表、V2 业务表 + 种子数据）；完整可手工执行脚本（建库 + 全部表 + 与小程序 mock 一致的种子数据）位于 DAO 模块 [cooking-schema.sql](cooking-dao/src/main/resources/cooking-schema.sql)。

业务表：`dish_records`（做菜记录）、`recommend_dishes`（平台推荐菜）、`banners`（轮播）、`announcements`（公告）、`dish_favorites`（收藏）、`dish_ratings`（评分）、`feedbacks`（意见）、`changelogs`（版本更新）、`level_rules`（等级规则）、`app_configs`（应用配置）。

种子数据中的配料图/视频沿用小程序包内资源路径（`/assets/...`），正式上线请替换为 CDN URL。生产环境请通过环境变量覆盖数据库和 Redis 密码，不要使用 Compose 中的开发密码。