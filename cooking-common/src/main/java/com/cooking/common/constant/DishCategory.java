package com.cooking.common.constant;

/**
 * 菜品荤素分类枚举，与小程序 models/dish.ts 的 DISH_CATEGORIES 一一对应。
 * key 存数据库，label / shortLabel / emoji / gradient 用于接口下发渲染字段。
 */
public enum DishCategory {
    /** 荤菜 */
    MEAT("meat", "下饭荤菜", "荤菜", "🥩", "linear-gradient(135deg, #FFD9C7 0%, #FFB094 100%)"),
    /** 素菜 */
    VEG("veg", "清爽素菜", "素菜", "🥬", "linear-gradient(135deg, #DDF2D3 0%, #A9DD92 100%)"),
    /** 蛋类 */
    EGG("egg", "蛋香小炒", "蛋类", "🍳", "linear-gradient(135deg, #FFEFC0 0%, #FFD36B 100%)"),
    /** 其他（非法分类的兜底项） */
    OTHER("other", "其他小炒", "其他", "🥘", "linear-gradient(135deg, #E7DFFF 0%, #C3B2FF 100%)");

    /** 存入数据里的分类标识 */
    private final String key;
    /** 完整中文名称，如「下饭荤菜」 */
    private final String label;
    /** 筛选条 / 卡片用的短标签，如「荤菜」 */
    private final String shortLabel;
    /** 分类图标 emoji */
    private final String emoji;
    /** 封面色块渐变背景 */
    private final String gradient;

    DishCategory(String key, String label, String shortLabel, String emoji, String gradient) {
        this.key = key;
        this.label = label;
        this.shortLabel = shortLabel;
        this.emoji = emoji;
        this.gradient = gradient;
    }

    /** 分类标识（meat / veg / egg / other） */
    public String key() {
        return key;
    }

    /** 完整中文名称 */
    public String label() {
        return label;
    }

    /** 短标签 */
    public String shortLabel() {
        return shortLabel;
    }

    /** 分类 emoji */
    public String emoji() {
        return emoji;
    }

    /** 封面渐变背景 */
    public String gradient() {
        return gradient;
    }

    /**
     * 根据 key 找分类；不合法时兜底「其他小炒」（与小程序 getCategory 行为一致）。
     *
     * @param key 分类标识，可为 null
     * @return 对应分类，找不到时返回 {@link #OTHER}
     */
    public static DishCategory fromKey(String key) {
        for (DishCategory category : values()) {
            if (category.key.equals(key)) return category;
        }
        return OTHER;
    }
}