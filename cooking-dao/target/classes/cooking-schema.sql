-- =====================================================================
-- 小炒菜记（jx_cooking）完整数据库脚本
-- 适用：MySQL 8.4 LTS / utf8mb4_0900_ai_ci
-- 说明：
--   1. 本脚本可独立手工执行（mysql -u root -p < cooking-schema.sql），
--      与 Flyway 迁移 V1__init.sql + V2__cooking_business.sql + V3__rbac.sql 的最终结构一致；
--   2. 已包含与小程序 mock 数据一致的种子数据（推荐菜 / 轮播 / 公告 /
--      版本更新 / 等级规则 / 应用配置 / 角色菜单权限），可重复执行（IF NOT EXISTS / INSERT IGNORE）；
--   3. 推荐菜的配料图 / 视频沿用小程序包内资源路径，正式上线请替换为 CDN URL。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS jx_cooking DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE jx_cooking;

-- ---------------------------------------------------------------------
-- 用户表：手机号 / 用户名 / 微信 openid 三种登录身份至少具备其一
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
  id BIGINT NOT NULL AUTO_INCREMENT,
  phone VARCHAR(32) NULL COMMENT '手机号',
  username VARCHAR(64) NULL COMMENT '用户名',
  password_hash VARCHAR(100) NULL COMMENT 'BCrypt 密码哈希',
  nickname VARCHAR(64) NOT NULL DEFAULT '' COMMENT '昵称（最长 12 字）',
  avatar_url VARCHAR(512) NOT NULL DEFAULT '' COMMENT '头像图片 URL，空串表示使用文字头像',
  avatar_text VARCHAR(8) NOT NULL DEFAULT '' COMMENT '文字头像占位字（昵称首字）',
  avatar_gradient VARCHAR(128) NOT NULL DEFAULT 'linear-gradient(135deg, #FF9A5C 0%, #E8552D 100%)' COMMENT '文字头像渐变背景',
  bio VARCHAR(80) NOT NULL DEFAULT '' COMMENT '个性签名，最长 40 字',
  openid VARCHAR(64) NULL COMMENT '微信小程序 openid',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间（前端「下厨第 N 天」起点）',
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_phone (phone),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_openid (openid),
  CONSTRAINT ck_users_login_identity CHECK (phone IS NOT NULL OR username IS NOT NULL OR openid IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户';

-- ---------------------------------------------------------------------
-- 用户做菜记录（小程序「记一道菜 / 我的做菜记录」）
-- images / steps 为 JSON 字符串数组；video 为流程视频 URL（空串表示没有）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dish_records (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '所属用户',
  name VARCHAR(64) NOT NULL COMMENT '菜名（前端最长 20 字）',
  category VARCHAR(16) NOT NULL DEFAULT 'other' COMMENT '分类：meat 荤菜 / veg 素菜 / egg 蛋类 / other 其他',
  spicy TINYINT NOT NULL DEFAULT 0 COMMENT '辣度：0 不辣 / 1 微辣 / 2 中辣 / 3 特辣',
  rating TINYINT NOT NULL DEFAULT 3 COMMENT '评分 1~5 星',
  note VARCHAR(255) NOT NULL DEFAULT '' COMMENT '下厨心得（前端最长 120 字）',
  images JSON NULL COMMENT '配菜图 URL 数组，最多 6 张',
  steps JSON NULL COMMENT '流程图 URL 数组，最多 10 张',
  video VARCHAR(512) NOT NULL DEFAULT '' COMMENT '流程视频 URL，最多 1 个，空串表示没有',
  is_public TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否展示到首页',
  is_specialty TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否拿手好菜（默认上限 3 道，见 app_configs）',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_dr_user_created (user_id, created_at DESC),
  KEY idx_dr_user_public (user_id, is_public),
  KEY idx_dr_user_specialty (user_id, is_specialty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户做菜记录';

-- ---------------------------------------------------------------------
-- 平台推荐菜谱（小程序推荐页 / 首页官方菜）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recommend_dishes (
  id VARCHAR(32) NOT NULL COMMENT '菜谱 id，如 rec-cola-wings',
  name VARCHAR(64) NOT NULL COMMENT '菜名',
  cuisine VARCHAR(32) NOT NULL DEFAULT '家常菜' COMMENT '菜系',
  category VARCHAR(16) NOT NULL DEFAULT 'other' COMMENT '荤素分类：meat / veg / egg / other',
  flavor VARCHAR(16) NOT NULL DEFAULT 'home' COMMENT '口味：home / sweet_sour / sour_spicy / mala / garlic / light / sauce',
  spicy TINYINT NOT NULL DEFAULT 0 COMMENT '辣度 0~3',
  rating DECIMAL(2,1) NOT NULL DEFAULT 0.0 COMMENT '星级评分 0~5，一位小数',
  rating_count INT NOT NULL DEFAULT 0 COMMENT '做过 / 收藏人数（评分相同时的排序依据）',
  description VARCHAR(255) NOT NULL DEFAULT '' COMMENT '一句话推荐语',
  emoji VARCHAR(16) NOT NULL DEFAULT '🍳' COMMENT '封面 emoji',
  gradient VARCHAR(128) NOT NULL DEFAULT '' COMMENT '封面渐变背景',
  cover_image VARCHAR(512) NOT NULL DEFAULT '' COMMENT '封面图 URL（可选，优先于 emoji + 渐变）',
  ingredient_images JSON NULL COMMENT '配料图 URL 数组',
  video_url VARCHAR(512) NOT NULL DEFAULT '' COMMENT '做菜视频 URL，空串表示没有',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '运营排序（越小越靠前）',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1 上架 / 0 下架',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_rd_status_rating (status, rating DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台推荐菜谱';

-- ---------------------------------------------------------------------
-- 首页轮播图
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS banners (
  id VARCHAR(32) NOT NULL,
  tag VARCHAR(32) NOT NULL DEFAULT '' COMMENT '左上角小标签，如「本周主题」',
  title VARCHAR(64) NOT NULL COMMENT '主标题',
  subtitle VARCHAR(128) NOT NULL DEFAULT '' COMMENT '副标题',
  emoji VARCHAR(16) NOT NULL DEFAULT '' COMMENT '无图时的装饰 emoji',
  gradient VARCHAR(128) NOT NULL DEFAULT '' COMMENT '无图时的渐变背景',
  image_url VARCHAR(512) NOT NULL DEFAULT '' COMMENT '图片 URL（可选）',
  link_url VARCHAR(255) NOT NULL DEFAULT '' COMMENT '点击跳转路径（可选）',
  sort_order INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='首页轮播图';

-- ---------------------------------------------------------------------
-- 首页小公告栏
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS announcements (
  id BIGINT NOT NULL AUTO_INCREMENT,
  content VARCHAR(255) NOT NULL COMMENT '公告内容',
  sort_order INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='首页公告';

-- ---------------------------------------------------------------------
-- 菜品收藏（dish_id 为统一 id：官方 rec-xxx / 用户 user-{记录id}）
-- 最新收藏在前：按 created_at DESC, id DESC 排序
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dish_favorites (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  dish_id VARCHAR(64) NOT NULL COMMENT '统一菜品 id',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_df_user_dish (user_id, dish_id),
  KEY idx_df_user_created (user_id, created_at DESC, id DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜品收藏';

-- ---------------------------------------------------------------------
-- 菜品评分（1~5 星）
-- 官方菜：展示时并入平均分（基础评分不变）；用户自己的菜：同时写回记录 rating
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dish_ratings (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  dish_id VARCHAR(64) NOT NULL COMMENT '统一菜品 id',
  rating TINYINT NOT NULL COMMENT '1~5 星',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_drat_user_dish (user_id, dish_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜品评分';

-- ---------------------------------------------------------------------
-- 使用意见（adopted 由管理员更新）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS feedbacks (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  content VARCHAR(255) NOT NULL COMMENT '意见内容，最长 200 字',
  adopted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已采纳',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_fb_user_created (user_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='使用意见';

-- ---------------------------------------------------------------------
-- 版本更新内容
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS changelogs (
  id BIGINT NOT NULL AUTO_INCREMENT,
  version VARCHAR(16) NOT NULL COMMENT '版本号，如 v1.1.0',
  release_date DATE NOT NULL COMMENT '发布日期',
  title VARCHAR(64) NOT NULL COMMENT '版本主题',
  items JSON NOT NULL COMMENT '更新条目字符串数组',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '越小越新',
  status TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_cl_version (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='版本更新内容';

-- ---------------------------------------------------------------------
-- 小炒称号等级规则（与小程序 models/level.ts 一致）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS level_rules (
  level TINYINT NOT NULL COMMENT '等级 1~10',
  label VARCHAR(32) NOT NULL COMMENT '称号',
  min_published INT NOT NULL DEFAULT 0 COMMENT '需发布到首页的菜品数量',
  min_avg_rating DECIMAL(2,1) NULL COMMENT '需已发布菜品平均评分；NULL 表示只看数量',
  PRIMARY KEY (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='小炒等级规则';

-- ---------------------------------------------------------------------
-- 应用配置（拿手好菜上限等可运营调整）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS app_configs (
  config_key VARCHAR(64) NOT NULL,
  config_value VARCHAR(255) NOT NULL DEFAULT '',
  remark VARCHAR(128) NOT NULL DEFAULT '',
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='应用配置';

-- =====================================================================
-- 种子数据（与小程序 mock 数据一致）
-- =====================================================================

INSERT IGNORE INTO banners (id, tag, title, subtitle, emoji, gradient, sort_order) VALUES
('banner-quick', '本周主题', '十分钟快手上桌', '下班后的救急小炒，简单也有锅气', '🥘', 'linear-gradient(135deg, #FF9A5C 0%, #E8552D 100%)', 1),
('banner-veg',   '时令鲜蔬', '把春天炒进盘子里', '蒜蓉油麦菜 · 清炒芦笋 · 上汤娃娃菜', '🥬', 'linear-gradient(135deg, #7CC47F 0%, #3F8E52 100%)', 2),
('banner-rice',  '下饭神器', '一勺汤汁拌三碗饭', '鱼香肉丝 · 小炒黄牛肉 · 农家一碗香', '🍚', 'linear-gradient(135deg, #F7B84F 0%, #D8761C 100%)', 3);

INSERT IGNORE INTO announcements (content, sort_order) VALUES
('小炒菜记 v1.1.0 已上线，翻牌推荐和拿手好菜来啦', 1),
('拿手好菜最多 3 道，想扩容请联系管理员', 2),
('欢迎到「我的 → 我的使用意见」给江西小炒菜提意见', 3),
('今天也要好好吃饭，别饿着自己～', 4);

INSERT IGNORE INTO recommend_dishes
(id, name, cuisine, category, flavor, spicy, rating, rating_count, description, emoji, gradient, ingredient_images, video_url, sort_order) VALUES
('rec-cola-wings', '可乐鸡翅', '家常菜', 'meat', 'sweet_sour', 0, 4.9, 3890, '甜咸酱汁挂满鸡翅，大火收汁到浓稠最香。', '🍗', 'linear-gradient(135deg, #FFE0E6 0%, #FFA8B8 100%)',
 '["/assets/ingredients/rec-cola-wings-1.jpg","/assets/ingredients/rec-cola-wings-2.jpg","/assets/ingredients/rec-cola-wings-3.jpg"]', '', 1),
('rec-mapo-tofu', '麻婆豆腐', '川菜', 'veg', 'mala', 2, 4.9, 3205, '麻辣鲜香、豆腐嫩滑，花椒面出锅前再撒。', '🍲', 'linear-gradient(135deg, #FFD9C7 0%, #FF9E80 100%)',
 '["/assets/ingredients/rec-mapo-tofu-1.jpg","/assets/ingredients/rec-mapo-tofu-2.jpg","/assets/ingredients/rec-mapo-tofu-3.jpg"]', '/assets/videos/rec-mapo-tofu-demo.mp4', 2),
('rec-boiled-beef', '水煮牛肉', '川菜', 'meat', 'mala', 3, 4.9, 2980, '牛肉滑嫩，热油泼在干辣椒上香气扑鼻。', '🥩', 'linear-gradient(135deg, #FFCDB8 0%, #FF7F6B 100%)',
 '["/assets/ingredients/rec-boiled-beef-1.jpg","/assets/ingredients/rec-boiled-beef-2.jpg","/assets/ingredients/rec-boiled-beef-3.jpg"]', '', 3),
('rec-pepper-pork', '辣椒炒肉', '湘菜', 'meat', 'home', 2, 4.9, 2650, '青椒炒出虎皮，五花肉煸出油，锅气十足。', '🌶️', 'linear-gradient(135deg, #FFE3C7 0%, #FFAB7A 100%)',
 '["/assets/ingredients/rec-pepper-pork-1.jpg","/assets/ingredients/rec-pepper-pork-2.jpg","/assets/ingredients/rec-pepper-pork-3.jpg"]', '/assets/videos/rec-pepper-pork-demo.mp4', 4),
('rec-tomato-egg', '番茄炒蛋', '家常菜', 'egg', 'sweet_sour', 0, 4.9, 2318, '鸡蛋滑嫩、番茄出沙，酸甜汁拌饭能吃两碗。', '🍅', 'linear-gradient(135deg, #FFE6C2 0%, #FFB07C 100%)',
 '["/assets/ingredients/rec-tomato-egg-1.jpg","/assets/ingredients/rec-tomato-egg-2.jpg","/assets/ingredients/rec-tomato-egg-3.jpg"]', '/assets/videos/rec-tomato-egg-demo.mp4', 5),
('rec-potato-shreds', '酸辣土豆丝', '家常菜', 'veg', 'sour_spicy', 2, 4.8, 4102, '土豆丝爽脆不粘锅，出锅前淋一勺香醋。', '🥔', 'linear-gradient(135deg, #FFF0C2 0%, #FFD873 100%)',
 '["/assets/ingredients/rec-potato-shreds-1.jpg","/assets/ingredients/rec-potato-shreds-2.jpg","/assets/ingredients/rec-potato-shreds-3.jpg"]', '', 6),
('rec-kungpao-chicken', '宫保鸡丁', '川菜', 'meat', 'sweet_sour', 1, 4.8, 2756, '鸡丁嫩、花生脆，酸甜微辣带一点糊辣香。', '🥜', 'linear-gradient(135deg, #F8E0C4 0%, #E9B27D 100%)',
 '["/assets/ingredients/rec-kungpao-chicken-1.jpg","/assets/ingredients/rec-kungpao-chicken-2.jpg","/assets/ingredients/rec-kungpao-chicken-3.jpg"]', '', 7),
('rec-yuxiang-pork', '鱼香肉丝', '川菜', 'meat', 'sour_spicy', 1, 4.8, 2430, '没有鱼却有鱼香，酸甜微辣特别下饭。', '🥕', 'linear-gradient(135deg, #FFE0C9 0%, #FFA878 100%)',
 '["/assets/ingredients/rec-yuxiang-pork-1.jpg","/assets/ingredients/rec-yuxiang-pork-2.jpg","/assets/ingredients/rec-yuxiang-pork-3.jpg"]', '', 8),
('rec-sweet-sour-pork', '糖醋里脊', '鲁菜', 'meat', 'sweet_sour', 0, 4.8, 2100, '外酥里嫩，酸甜酱汁裹得亮晶晶。', '🍯', 'linear-gradient(135deg, #FFF0C9 0%, #FFC86B 100%)',
 '["/assets/ingredients/rec-sweet-sour-pork-1.jpg","/assets/ingredients/rec-sweet-sour-pork-2.jpg","/assets/ingredients/rec-sweet-sour-pork-3.jpg"]', '', 9),
('rec-pepper-shreds', '青椒肉丝', '家常菜', 'meat', 'home', 1, 4.8, 1862, '肉丝上浆滑炒，青椒断生就出锅，鲜嫩下饭。', '🥬', 'linear-gradient(135deg, #E3F3D5 0%, #B4DD96 100%)',
 '["/assets/ingredients/rec-pepper-shreds-1.jpg","/assets/ingredients/rec-pepper-shreds-2.jpg","/assets/ingredients/rec-pepper-shreds-3.jpg"]', '', 10),
('rec-garlic-ribs', '蒜香排骨', '粤菜', 'meat', 'garlic', 0, 4.8, 1580, '蒜末炸到金黄，排骨外酥里嫩满是蒜香。', '🍖', 'linear-gradient(135deg, #F6E3C9 0%, #E2B987 100%)',
 '["/assets/ingredients/rec-garlic-ribs-1.jpg","/assets/ingredients/rec-garlic-ribs-2.jpg","/assets/ingredients/rec-garlic-ribs-3.jpg"]', '', 11),
('rec-shrimp-egg', '虾仁滑蛋', '粤菜', 'egg', 'light', 0, 4.8, 1320, '蛋液半凝固就关火，虾仁弹嫩、蛋香浓郁。', '🍤', 'linear-gradient(135deg, #FFF2D5 0%, #FFDD9A 100%)',
 '["/assets/ingredients/rec-shrimp-egg-1.jpg","/assets/ingredients/rec-shrimp-egg-2.jpg","/assets/ingredients/rec-shrimp-egg-3.jpg"]', '', 12),
('rec-di-san-xian', '地三鲜', '东北菜', 'veg', 'sauce', 0, 4.7, 1620, '茄子土豆青椒过油再烧，酱汁浓郁超下饭。', '🍆', 'linear-gradient(135deg, #E8DFFF 0%, #C5B4FF 100%)',
 '["/assets/ingredients/rec-di-san-xian-1.jpg","/assets/ingredients/rec-di-san-xian-2.jpg","/assets/ingredients/rec-di-san-xian-3.jpg"]', '', 13),
('rec-dry-fried-beans', '干煸四季豆', '川菜', 'veg', 'sauce', 1, 4.7, 1450, '四季豆煸到表皮起皱，肉末芽菜咸香入味。', '🥦', 'linear-gradient(135deg, #E1F3D8 0%, #A9DD92 100%)',
 '["/assets/ingredients/rec-dry-fried-beans-1.jpg","/assets/ingredients/rec-dry-fried-beans-2.jpg","/assets/ingredients/rec-dry-fried-beans-3.jpg"]', '', 14),
('rec-home-tofu', '家常豆腐', '家常菜', 'other', 'home', 1, 4.7, 1400, '豆腐煎到两面金黄，再和青椒木耳一起烧。', '🥘', 'linear-gradient(135deg, #FFE8CC 0%, #F5BE8B 100%)',
 '["/assets/ingredients/rec-home-tofu-1.jpg","/assets/ingredients/rec-home-tofu-2.jpg","/assets/ingredients/rec-home-tofu-3.jpg"]', '', 15),
('rec-ants-tree', '蚂蚁上树', '川菜', 'other', 'sauce', 1, 4.7, 1350, '肉末挂在粉丝上，咸香微辣，一筷子停不下来。', '🍜', 'linear-gradient(135deg, #F1E1C9 0%, #D9B382 100%)',
 '["/assets/ingredients/rec-ants-tree-1.jpg","/assets/ingredients/rec-ants-tree-2.jpg","/assets/ingredients/rec-ants-tree-3.jpg"]', '', 16),
('rec-garlic-greens', '蒜蓉油麦菜', '家常菜', 'veg', 'garlic', 0, 4.7, 1204, '大火快炒十几秒，蒜香浓郁、清脆不出水。', '🌿', 'linear-gradient(135deg, #DFF3D2 0%, #A8DD8F 100%)',
 '["/assets/ingredients/rec-garlic-greens-1.jpg","/assets/ingredients/rec-garlic-greens-2.jpg","/assets/ingredients/rec-garlic-greens-3.jpg"]', '', 17),
('rec-chive-egg', '韭菜炒蛋', '家常菜', 'egg', 'home', 0, 4.7, 1100, '韭菜鲜香、鸡蛋蓬松，五分钟就能上桌。', '🥚', 'linear-gradient(135deg, #EDF6D6 0%, #CBE59C 100%)',
 '["/assets/ingredients/rec-chive-egg-1.jpg","/assets/ingredients/rec-chive-egg-2.jpg","/assets/ingredients/rec-chive-egg-3.jpg"]', '', 18),
('rec-stir-fry-greens', '清炒时蔬', '家常菜', 'veg', 'light', 0, 4.6, 980, '当季蔬菜大火快炒，少油少盐吃本味。', '🥬', 'linear-gradient(135deg, #E4F4DC 0%, #B7E3A3 100%)',
 '["/assets/ingredients/rec-stir-fry-greens-1.jpg","/assets/ingredients/rec-stir-fry-greens-2.jpg","/assets/ingredients/rec-stir-fry-greens-3.jpg"]', '', 19),
('rec-mushroom-greens', '香菇青菜', '家常菜', 'veg', 'light', 0, 4.6, 870, '香菇提鲜，青菜清甜，清爽不油腻。', '🍄', 'linear-gradient(135deg, #E0EFE0 0%, #B1D6B2 100%)',
 '["/assets/ingredients/rec-mushroom-greens-1.jpg","/assets/ingredients/rec-mushroom-greens-2.jpg","/assets/ingredients/rec-mushroom-greens-3.jpg"]', '', 20);

INSERT IGNORE INTO changelogs (version, release_date, title, items, sort_order) VALUES
('v1.1.0', '2026-12-21', '翻牌点菜 & 拿手好菜',
 '["首页轮播升级为「翻牌 · 今天吃什么」，翻开三张牌看今日推荐的三道菜","首页小炒列表支持分页，每页 10 道，可上一页 / 下一页 / 点页码翻页","菜品详情新增星级评分与收藏，支持查看配料图和做菜视频","做菜记录支持开启「展示到首页」，展示的菜会进入首页小炒列表","新增「拿手好菜」，最多可设置 3 道，扩容请联系管理员","「我的」页支持编辑头像、昵称和简介，新增 10 级小炒称号"]', 1),
('v1.0.0', '2026-12-18', '小炒菜记上线',
 '["首页推荐菜谱，支持搜索与按菜系、辣度、口味筛选","记录做菜心得，上传配菜图与做菜流程视频","收藏喜欢的菜谱，一键导出个人做菜记录","「我的」页展示个人资料与做菜统计"]', 2);

INSERT IGNORE INTO level_rules (level, label, min_published, min_avg_rating) VALUES
(1,  '小炒新秀', 0,  NULL),
(2,  '初露锋芒', 1,  NULL),
(3,  '家常好手', 3,  NULL),
(4,  '掌勺能手', 6,  NULL),
(5,  '小炒达人', 10, NULL),
(6,  '烟火名家', 15, 3.5),
(7,  '灶台高手', 20, 3.8),
(8,  '金牌掌勺', 30, 4.0),
(9,  '私房大厨', 40, 4.3),
(10, '一代宗师', 50, 4.5);

INSERT IGNORE INTO app_configs (config_key, config_value, remark) VALUES
('app_version',    '1.1.0', '当前应用版本号'),
('specialty_limit', '3',    '拿手好菜数量上限（扩容改这里）'),
('favorite_limit',  '200',  '收藏数量上限'),
('home_page_size',  '10',   '首页小炒列表默认每页数量');

-- ---------------------------------------------------------------------
-- 角色 / 菜单权限（RBAC）表：与 Flyway V3__rbac.sql 一致
--   sys_role 角色 / sys_menu 菜单与权限点 / sys_user_role 用户角色 / sys_role_menu 角色菜单
--   permission 字段即接口鉴权标识（如 dish:create），接口用 @RequirePermission 校验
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

CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '用户 id（users.id）',
  role_id BIGINT NOT NULL COMMENT '角色 id（sys_role.id）',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_role (user_id, role_id),
  KEY idx_sys_user_role_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关联';

CREATE TABLE IF NOT EXISTS sys_role_menu (
  id BIGINT NOT NULL AUTO_INCREMENT,
  role_id BIGINT NOT NULL COMMENT '角色 id（sys_role.id）',
  menu_id BIGINT NOT NULL COMMENT '菜单 id（sys_menu.id）',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_role_menu (role_id, menu_id),
  KEY idx_sys_role_menu_menu (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色菜单关联';

INSERT IGNORE INTO sys_role (id, role_code, role_name, description, built_in, status, sort) VALUES
(1, 'ROLE_SUPER_ADMIN', '超级管理员', '内置超级管理员，拥有系统全部权限（代码直接放行）', 1, 1, 1),
(2, 'ROLE_OPERATOR',    '运营管理员', '可使用小程序全部业务功能，并可查看用户列表', 1, 1, 2),
(3, 'ROLE_USER',        '普通用户',   '默认角色，新注册 / 首次微信登录自动授予，可使用小程序全部业务功能', 1, 1, 3);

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

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, m.id FROM sys_menu m
WHERE m.id IN (1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,20,21,22,23,24,25,26,27,28,29,30,31);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2, m.id FROM sys_menu m
WHERE m.id IN (1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,20,21);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 3, m.id FROM sys_menu m
WHERE m.id IN (1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17);

-- 默认管理员账号 admin / admin123（生产环境请登录后立即修改）
INSERT IGNORE INTO users (phone, username, password_hash, nickname, avatar_text)
VALUES ('13800000000', 'admin', '$2a$10$2KsyH14Jyfvp2f/bdbeAZOv/MBmI7h9ZGOC725Dq7TurRBtMYOROS', '超级管理员', '超');

INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN sys_role r ON r.role_code = 'ROLE_SUPER_ADMIN'
WHERE u.username = 'admin';

INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN sys_role r ON r.role_code = 'ROLE_USER'
WHERE (u.username IS NULL OR u.username <> 'admin')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id);