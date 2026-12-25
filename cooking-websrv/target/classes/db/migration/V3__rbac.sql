-- =====================================================================
-- V3: 角色 / 菜单权限（RBAC）表与初始化数据
-- 适用：MySQL 8.4 / utf8mb4_0900_ai_ci
-- 内容：
--   1. sys_role      角色表（内置超级管理员 / 运营管理员 / 普通用户）
--   2. sys_menu      菜单权限表（目录 dir / 菜单 menu / 按钮 button 三级，
--                    permission 即接口鉴权标识，如 dish:create）
--   3. sys_user_role 用户-角色关联表
--   4. sys_role_menu 角色-菜单关联表
--   5. 种子数据：默认管理员账号 admin / admin123（首次登录后请修改密码）、
--      角色菜单授权、存量用户补默认角色 ROLE_USER
-- 约定：
--   - 权限标识格式为「模块:动作」或「模块:资源:动作」，接口通过 @RequirePermission 校验；
--   - ROLE_SUPER_ADMIN 为超级管理员，代码中直接放行全部权限（不走 role_menu）；
--   - 菜单 path 仅用于前端路由展示，小程序/管理端可按需使用。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 角色表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '角色 id',
  role_code VARCHAR(64) NOT NULL COMMENT '角色编码，如 ROLE_USER（创建后不可修改）',
  role_name VARCHAR(64) NOT NULL COMMENT '角色名称',
  description VARCHAR(255) NOT NULL DEFAULT '' COMMENT '角色说明',
  built_in TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否内置角色：1 是（不可删除）0 否',
  status TINYINT(1) NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 停用（停用后该角色权限不生效）',
  sort INT NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统角色';

-- ---------------------------------------------------------------------
-- 2. 菜单权限表（目录 / 菜单 / 按钮，permission 为接口鉴权标识）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_menu (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '菜单 id',
  parent_id BIGINT NOT NULL DEFAULT 0 COMMENT '父菜单 id，0 表示顶级',
  menu_code VARCHAR(64) NOT NULL COMMENT '菜单编码（唯一）',
  menu_name VARCHAR(64) NOT NULL COMMENT '菜单名称',
  menu_type VARCHAR(16) NOT NULL DEFAULT 'menu' COMMENT '类型：dir 目录 / menu 菜单 / button 按钮',
  path VARCHAR(128) NOT NULL DEFAULT '' COMMENT '前端路由或页面路径（按钮可为空）',
  icon VARCHAR(64) NOT NULL DEFAULT '' COMMENT '图标（emoji 或图标名）',
  permission VARCHAR(128) NOT NULL DEFAULT '' COMMENT '权限标识，如 dish:create；目录/空表示不校验',
  sort INT NOT NULL DEFAULT 0 COMMENT '同级排序值，越小越靠前',
  visible TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否在菜单中显示：1 显示 / 0 隐藏',
  status TINYINT(1) NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 停用（停用后其权限失效）',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_menu_code (menu_code),
  KEY idx_sys_menu_parent (parent_id),
  KEY idx_sys_menu_permission (permission)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统菜单与权限点';

-- ---------------------------------------------------------------------
-- 3. 用户-角色关联表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '用户 id（users.id）',
  role_id BIGINT NOT NULL COMMENT '角色 id（sys_role.id）',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_role (user_id, role_id),
  KEY idx_sys_user_role_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关联';

-- ---------------------------------------------------------------------
-- 4. 角色-菜单关联表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role_menu (
  id BIGINT NOT NULL AUTO_INCREMENT,
  role_id BIGINT NOT NULL COMMENT '角色 id（sys_role.id）',
  menu_id BIGINT NOT NULL COMMENT '菜单 id（sys_menu.id）',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_role_menu (role_id, menu_id),
  KEY idx_sys_role_menu_menu (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色菜单关联';

-- ---------------------------------------------------------------------
-- 5. 种子数据：角色
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_role (id, role_code, role_name, description, built_in, status, sort) VALUES
(1, 'ROLE_SUPER_ADMIN', '超级管理员', '内置超级管理员，拥有系统全部权限（代码直接放行）', 1, 1, 1),
(2, 'ROLE_OPERATOR',    '运营管理员', '可使用小程序全部业务功能，并可查看用户列表', 1, 1, 2),
(3, 'ROLE_USER',        '普通用户',   '默认角色，新注册 / 首次微信登录自动授予，可使用小程序全部业务功能', 1, 1, 3);

-- ---------------------------------------------------------------------
-- 6. 种子数据：菜单与权限点
--    role_menu 授权：
--      ROLE_SUPER_ADMIN = 全部
--      ROLE_OPERATOR    = 小程序业务菜单(1~17) + 系统管理目录(20) + 用户管理(21)
--      ROLE_USER        = 小程序业务菜单(1~17)
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_menu (id, parent_id, menu_code, menu_name, menu_type, path, icon, permission, sort, visible, status) VALUES
(1,  0,  'app',               '小炒菜记',       'dir',    '',                                            '🍳', '',                    1, 1, 1),
(2,  1,  'home',              '首页',           'menu',   '/pages/index/index',                          '🏠', 'home:view',           1, 1, 1),
(3,  1,  'record',            '做菜记录',       'menu',   '/pages/my-records/my-records',                '📒', 'dish:list',           2, 1, 1),
(4,  3,  'record:create',     '记一道菜',       'button', '',                                            '',   'dish:create',         1, 1, 1),
(5,  3,  'record:update',     '编辑记录',       'button', '',                                            '',   'dish:update',         2, 1, 1),
(6,  3,  'record:delete',     '删除记录',       'button', '',                                            '',   'dish:delete',         3, 1, 1),
(7,  3,  'record:public',     '展示到首页',     'button', '',                                            '',   'dish:public',         4, 1, 1),
(8,  3,  'record:specialty',  '拿手好菜',       'button', '',                                            '',   'dish:specialty',      5, 1, 1),
(9,  3,  'media:upload',      '上传媒体',       'button', '',                                            '',   'media:upload',        6, 1, 1),
(10, 1,  'favorites',         '我的收藏',       'menu',   '/pages/dish-list/dish-list?mode=favorites',   '⭐', 'favorite:list',       3, 1, 1),
(11, 10, 'favorites:toggle',  '收藏/取消收藏',  'button', '',                                            '',   'favorite:toggle',     1, 1, 1),
(12, 1,  'rating',            '菜品评分',       'button', '',                                            '',   'rating:create',       4, 1, 1),
(13, 1,  'feedback',          '使用意见',       'menu',   '/pages/feedback/feedback',                    '💬', 'feedback:list',       5, 1, 1),
(14, 13, 'feedback:create',   '提交意见',       'button', '',                                            '',   'feedback:create',     1, 1, 1),
(15, 1,  'profile',           '个人资料',       'menu',   '/pages/profile-edit/profile-edit',            '👤', 'user:profile:view',   6, 1, 1),
(16, 15, 'profile:update',    '修改资料',       'button', '',                                            '',   'user:profile:update', 1, 1, 1),
(17, 15, 'profile:stats',     '我的统计',       'button', '',                                            '',   'user:stats:view',     2, 1, 1),
(20, 0,  'system',            '系统管理',       'dir',    '',                                            '⚙️', '',                    2, 1, 1),
(21, 20, 'admin:user',        '用户管理',       'menu',   '/admin/users',                                '👥', 'admin:user:list',     1, 1, 1),
(22, 21, 'admin:user:role',   '分配用户角色',   'button', '',                                            '',   'admin:user:role',     1, 1, 1),
(23, 20, 'admin:role',        '角色管理',       'menu',   '/admin/roles',                                '🛡️', 'admin:role:list',     2, 1, 1),
(24, 23, 'admin:role:create', '新增角色',       'button', '',                                            '',   'admin:role:create',   1, 1, 1),
(25, 23, 'admin:role:update', '编辑角色',       'button', '',                                            '',   'admin:role:update',   2, 1, 1),
(26, 23, 'admin:role:delete', '删除角色',       'button', '',                                            '',   'admin:role:delete',   3, 1, 1),
(27, 23, 'admin:role:menu',   '分配角色菜单',   'button', '',                                            '',   'admin:role:menu',     4, 1, 1),
(28, 20, 'admin:menu',        '菜单管理',       'menu',   '/admin/menus',                                '🧭', 'admin:menu:list',     3, 1, 1),
(29, 28, 'admin:menu:create', '新增菜单',       'button', '',                                            '',   'admin:menu:create',   1, 1, 1),
(30, 28, 'admin:menu:update', '编辑菜单',       'button', '',                                            '',   'admin:menu:update',   2, 1, 1),
(31, 28, 'admin:menu:delete', '删除菜单',       'button', '',                                            '',   'admin:menu:delete',   3, 1, 1);

-- 超级管理员：全部菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, m.id FROM sys_menu m
WHERE m.id IN (1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,20,21,22,23,24,25,26,27,28,29,30,31);

-- 运营管理员：小程序业务菜单 + 用户列表查看
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2, m.id FROM sys_menu m
WHERE m.id IN (1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,20,21);

-- 普通用户：小程序业务菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 3, m.id FROM sys_menu m
WHERE m.id IN (1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17);

-- ---------------------------------------------------------------------
-- 7. 种子数据：默认管理员账号 admin / admin123（生产环境请登录后立即修改）
-- ---------------------------------------------------------------------
INSERT IGNORE INTO users (phone, username, password_hash, nickname, avatar_text)
VALUES ('13800000000', 'admin', '$2a$10$2KsyH14Jyfvp2f/bdbeAZOv/MBmI7h9ZGOC725Dq7TurRBtMYOROS', '超级管理员', '超');

INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN sys_role r ON r.role_code = 'ROLE_SUPER_ADMIN'
WHERE u.username = 'admin';

-- ---------------------------------------------------------------------
-- 8. 存量用户补默认角色 ROLE_USER（不含 admin；已有任意角色的用户不重复添加）
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN sys_role r ON r.role_code = 'ROLE_USER'
WHERE (u.username IS NULL OR u.username <> 'admin')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id);
