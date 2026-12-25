# cooking API

多模块后端基础架构：Spring Boot 3.5 + Java 21 + MySQL 8.4 LTS + Redis 7.4。

## 本地启动

```bash
docker compose up -d
mvn -pl cooking-websrv -am spring-boot:run
```

启动后可访问（应用统一前缀 `context-path = /cooking`，下文所有接口路径都拼在它后面，完整地址为 `http://localhost:8080/cooking` + 接口路径）：

- `GET http://localhost:8080/cooking/api/v1/health`：应用检查
- `GET http://localhost:8080/cooking/actuator/health`：Spring Actuator 健康检查

## 模块职责

- `cooking-websrv`：启动模块、Controller、Web 安全响应头、登录拦截器和 Flyway 入口。
- `cooking-service`：按业务包组织业务逻辑；认证业务位于 `com.cooking.auth`，权限（RBAC）业务位于 `com.cooking.rbac`，只注入 Manager。
- `cooking-dao`：实体、MyBatis Mapper/XML、Manager；可直接执行的数据库脚本是 [cooking-schema.sql](cooking-dao/src/main/resources/cooking-schema.sql)。
- `cooking-base`：请求头常量、登录结果、Session Bean、`@RequireLogin` / `@RequirePermission` / `@RequireRole` 注解、全局异常处理。
- `cooking-common`：统一响应、异常、Redis Key、枚举和工具类。

所有 Java 包统一使用 `com.cooking` 前缀。

## 认证接口

认证接口要求 `X-Cooking-Timestamp`、`X-Cooking-Nonce`、`X-Cooking-Sign`。签名为：

`HMAC-SHA256(secret, timestamp + "\n" + nonce + "\n" + requestPath)`

其中 `requestPath` 为**不含 `context-path`** 的应用内路径，例如 `/api/v1/auth/sms/send`（即使完整 URL 是 `http://localhost:8080/cooking/api/v1/auth/sms/send`）。

服务端限制时间窗 5 分钟、nonce 只能使用一次、同 IP 每分钟最多 10 次认证请求；短信验证码哈希存 Redis 5 分钟并在成功校验后删除，密码使用 BCrypt。生产环境必须设置 `COOKING_REQUEST_SECRET` 和长度至少 32 字节的 `COOKING_JWT_SECRET`，并通过 HTTPS 传输。

- `POST /api/v1/auth/sms/send`：发送短信验证码
- `POST /api/v1/auth/login/sms`：手机号 + 验证码登录
- `POST /api/v1/auth/login/password`：用户名 + 密码登录
- `POST /api/v1/auth/register`：手机号 + 用户名 + 密码注册
- `POST /api/v1/auth/login/wechat`：微信小程序静默登录（`wx.login` 的 code → openid，首次自动注册为普通用户）
- `GET /api/v1/auth/me` 🔒：当前用户信息 + 角色 + 权限标识 + 可见菜单树（只需 Bearer，不需签名头）
- `POST /api/v1/auth/logout` 🔒：注销当前令牌（jti 写入 Redis 黑名单直至过期，之后携带该令牌返回 401）

前 5 个接口需要上面的签名头；`/me`、`/logout` 由 `Authorization: Bearer <token>` 保护。

登录成功返回 `{ token, expiresIn, userId, username, roles, permissions }`（小程序旧代码会忽略多出的 roles / permissions）；业务接口携带 `Authorization: Bearer <token>`。令牌 12 小时有效，注销黑名单即时生效；角色 / 权限不写死在令牌里，每次请求实时查 RBAC 表，管理员调整授权后无需重新登录。

### 微信静默登录

`POST /api/v1/auth/login/wechat`，请求体 `{ "code": "wx.login 返回的 code" }`：

- **已配置小程序凭据**（`cooking.wechat.appid` / `secret`，环境变量 `COOKING_WX_APPID` / `COOKING_WX_SECRET`）：调用微信 `jscode2session` 换 openid（连接 3s / 读取 5s 超时）；微信返回 errcode≠0 → 401；未取到 openid → 401。
- **首次登录自动注册**：按 openid 建用户（仅 openid 身份、昵称「掌勺小当家」），并发首登唯一键冲突时回读已注册用户；登录成功自动授予默认角色 `ROLE_USER`（已有任意角色不重复授予）。
- **本地模拟静默登录**：未配置 appid / secret 时，`cooking.wechat.mock-enabled`（默认 true，环境变量 `COOKING_WX_MOCK`）会启用模拟登录，方便未申请小程序 appid 时联调——任意 code 登录到固定测试账号 `openid=mock_dev_user`（小程序重启仍是同一用户）；code 传 `mock:<name>`（如 `mock:user2`）可模拟多个账号。配置真实凭据后模拟逻辑自动失效，生产环境请设置 `COOKING_WX_MOCK=false` 并使用真实凭据。

## 权限（RBAC）与登录校验

表（`V3__rbac.sql`）：`sys_role` 角色、`sys_menu` 菜单与权限点（`permission` 列即接口鉴权标识，`menu_type` 为 dir / menu / button）、`sys_user_role` 用户角色、`sys_role_menu` 角色菜单。

内置角色：`ROLE_SUPER_ADMIN` 超级管理员（代码直接放行全部权限）、`ROLE_OPERATOR` 运营管理员（小程序业务菜单 + 查看用户列表）、`ROLE_USER` 普通用户（默认角色，注册 / 首次登录自动授予）。默认管理员账号 `admin` / `admin123`（V3 种子数据，生产环境请立即修改密码）。删除全部角色的历史用户在下次登录时会自动补回 `ROLE_USER`。

校验链路：`AuthInterceptor` 解析 Bearer 令牌（校验签名、过期时间与 Redis 注销黑名单）→ 实时加载「用户 → 启用角色 → 启用菜单 permission」→ 校验 Controller 方法 / 类上的注解：

- `@RequireLogin`：必须登录，否则 `code=401`；
- `@RequirePermission({"dish:create"})`：必须已登录且拥有任一指定权限标识，否则 `code=403`（隐含要求登录）；方法注解优先于类注解；
- `@RequireRole({"ROLE_OPERATOR"})`：必须已登录且拥有任一指定角色，否则 `code=403`；与 `@RequirePermission` 同时标注时两者都需满足；
- `ROLE_SUPER_ADMIN` 对 `@RequirePermission` / `@RequireRole` 直接放行。

接口-权限对照（🔒 接口）：

| 权限标识 | 对应接口 |
| --- | --- |
| dish:list | GET /dishes、GET /dishes/specialties |
| dish:create / dish:update / dish:delete | POST /dishes、PUT /dishes/{id}、DELETE /dishes/{id} |
| dish:public / dish:specialty | PUT /dishes/{id}/public、PUT /dishes/{id}/specialty |
| favorite:list / favorite:toggle | GET /favorites、GET /favorites/ids、POST /favorites/toggle |
| rating:create | POST /ratings |
| user:profile:view / user:profile:update / user:stats:view | GET /user/profile、PUT /user/profile、GET /user/stats |
| feedback:list / feedback:create | GET /feedback、POST /feedback |
| media:upload | POST /media/upload |
| admin:user:list | GET /admin/users、GET /admin/users/{id}/roles |
| admin:user:role | PUT /admin/users/{id}/roles |
| admin:role:list | GET /admin/roles、GET /admin/roles/{id}、GET /admin/roles/{id}/menus |
| admin:role:create / update / delete / menu | POST /admin/roles、PUT /admin/roles/{id}、DELETE /admin/roles/{id}、PUT /admin/roles/{id}/menus |
| admin:menu:list | GET /admin/menus |
| admin:menu:create / update / delete | POST /admin/menus、PUT /admin/menus/{id}、DELETE /admin/menus/{id} |

### 管理端接口（均需 Bearer 令牌，权限见上表）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/admin/roles` | 全部角色（含停用，按 sort、id 升序） |
| GET | `/api/v1/admin/roles/{id}` | 角色详情 |
| POST | `/api/v1/admin/roles` | 新增自定义角色 `{ roleCode, roleName, description?, sort?, enabled? }`，roleCode 需大写（如 `ROLE_EDITOR`） |
| PUT | `/api/v1/admin/roles/{id}` | 更新角色 `{ roleName, description?, sort?, enabled? }`（编码不可改，超管不可停用） |
| DELETE | `/api/v1/admin/roles/{id}` | 删除自定义角色（内置角色不可删；同时清理用户绑定与角色菜单） |
| GET | `/api/v1/admin/roles/{id}/menus` | 角色已授权菜单 id 列表 |
| PUT | `/api/v1/admin/roles/{id}/menus` | 重新分配菜单 `{ "menuIds": [1, 2, 3] }`（整体覆盖，空数组表示清空） |
| GET | `/api/v1/admin/menus` | 菜单树（含停用 / 隐藏节点）；`?flat=true` 返回扁平列表 |
| POST | `/api/v1/admin/menus` | 新增菜单 `{ parentId?, menuCode, menuName, menuType, path?, icon?, permission?, sort?, visible?, enabled? }` |
| PUT | `/api/v1/admin/menus/{id}` | 更新菜单（不能把父节点设成自己的子孙） |
| DELETE | `/api/v1/admin/menus/{id}` | 删除菜单（有子菜单时 400；同时清理角色授权） |
| GET | `/api/v1/admin/users?page=1&pageSize=20&keyword=` | 分页用户列表（含 roleIds / roleCodes） |
| GET | `/api/v1/admin/users/{id}/roles` | 用户角色 id 列表 |
| PUT | `/api/v1/admin/users/{id}/roles` | 重新分配用户角色 `{ "roleIds": [3] }`（至少一个角色；系统至少保留一个超级管理员） |

新增菜单时「目录 dir → 菜单 menu → 按钮 button」通过 `parentId` 关联，权限标识（`permission`）即上表的鉴权字符串；`/api/v1/auth/me` 会按当前用户返回可见菜单树（仅 `visible=true`）。

## 业务接口（对齐 cooking-minipro 小程序）

统一响应结构 `{ code: 0, message: "success", data: ... }`，`code === 0` 表示成功。
标注 🔒 的接口需登录，并按 RBAC 校验权限标识（对照表见下一节「权限（RBAC）与登录校验」）；其余为可选登录（匿名返回平台数据，登录后返回个性化数据）。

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
上传目录 `cooking.upload.dir`（默认 `./uploads`），URL 前缀 `cooking.upload.url-prefix`（默认 `http://localhost:8080/cooking/uploads`，已含 context-path；生产改为 HTTPS 域名并配置 downloadFile 合法域名）。

小程序侧 `services/config.ts` 的 `API_BASE_URL` 应配置为 `http://localhost:8080/cooking`（或线上域名 + 该前缀），`request` 里的接口路径仍写 `/api/v1/...` 即可。

### 暂未开放

- 「下厨奖励」页为占位页，暂无后端接口。

## 数据库

数据库表结构由 Flyway 自动执行，迁移脚本位于 `cooking-websrv/src/main/resources/db/migration`（V1 用户表、V2 业务表 + 种子数据、V3 角色菜单权限表 + 默认管理员）；完整可手工执行脚本（建库 + 全部表 + 与小程序 mock 一致的种子数据）位于 DAO 模块 [cooking-schema.sql](cooking-dao/src/main/resources/cooking-schema.sql)。

业务表：`dish_records`（做菜记录）、`recommend_dishes`（平台推荐菜）、`banners`（轮播）、`announcements`（公告）、`dish_favorites`（收藏）、`dish_ratings`（评分）、`feedbacks`（意见）、`changelogs`（版本更新）、`level_rules`（等级规则）、`app_configs`（应用配置）。
权限表：`sys_role`（角色）、`sys_menu`（菜单 / 权限点）、`sys_user_role`（用户角色）、`sys_role_menu`（角色菜单）。

种子数据中的配料图/视频沿用小程序包内资源路径（`/assets/...`），正式上线请替换为 CDN URL。生产环境请通过环境变量覆盖数据库和 Redis 密码，不要使用 Compose 中的开发密码。