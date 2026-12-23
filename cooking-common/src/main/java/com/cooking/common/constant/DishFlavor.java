package com.cooking.common.constant;

/**
 * 菜品口味枚举，与小程序 models/recommend.ts 的 DISH_FLAVORS 一一对应。
 * 用于推荐 / 首页列表的口味筛选与视图展示。
 */
public enum DishFlavor {
    /** 家常咸鲜 */
    HOME("home", "家常咸鲜", "🍳"),
    /** 酸甜 */
    SWEET_SOUR("sweet_sour", "酸甜", "🍅"),
    /** 酸辣 */
    SOUR_SPICY("sour_spicy", "酸辣", "🍋"),
    /** 麻辣 */
    MALA("mala", "麻辣", "🌶️"),
    /** 蒜香 */
    GARLIC("garlic", "蒜香", "🧄"),
    /** 清淡 */
    LIGHT("light", "清淡", "🥬"),
    /** 酱香 */
    SAUCE("sauce", "酱香", "🥄");

    /** 存入数据里的口味标识 */
    private final String key;
    /** 口味中文名称 */
    private final String label;
    /** 口味点缀 emoji */
    private final String emoji;

    DishFlavor(String key, String label, String emoji) {
        this.key = key;
        this.label = label;
        this.emoji = emoji;
    }

    /** 口味标识 */
    public String key() {
        return key;
    }

    /** 口味中文名称 */
    public String label() {
        return label;
    }

    /** 口味 emoji */
    public String emoji() {
        return emoji;
    }

    /**
     * 根据 key 找口味；不合法时兜底第一项（与小程序 getFlavor 行为一致）。
     *
     * @param key 口味标识，可为 null
     * @return 对应口味，找不到时返回 {@link #HOME}
     */
    public static DishFlavor fromKey(String key) {
        for (DishFlavor flavor : values()) {
            if (flavor.key.equals(key)) return flavor;
        }
        return HOME;
    }
}