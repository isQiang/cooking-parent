package com.cooking.common.constant;

/**
 * 辣度常量与展示工具，与小程序 models/dish.ts 的 SPICY_LABELS / getSpicyText 行为一致。
 * 辣度取值 0~3：0 不辣、1 微辣、2 中辣、3 特辣。
 */
public final class SpicyLabels {
    /** 辣度文字：下标即辣度数值，LABELS[1] == "微辣" */
    public static final String[] LABELS = {"不辣", "微辣", "中辣", "特辣"};

    private SpicyLabels() {
    }

    /**
     * 辣度展示文案：0 → 「不辣」，1~3 → 对应数量的 🌶️。
     *
     * @param level 辣度数值
     * @return 展示文案
     */
    public static String text(int level) {
        if (level <= 0) return "不辣";
        return "🌶️".repeat(Math.min(3, level));
    }

    /**
     * 把辣度收敛到合法范围 0~3。
     *
     * @param level 原始辣度
     * @return 收敛后的辣度
     */
    public static int clamp(int level) {
        return Math.max(0, Math.min(3, level));
    }

    /**
     * 解析筛选参数：null / 空串 / "all" → null（表示不限）；数字收敛到 0~3；非法值按不限处理。
     *
     * @param value 前端传来的辣度筛选值
     * @return 辣度数值；不限时返回 null
     */
    public static Integer parseFilter(String value) {
        if (value == null || value.isBlank() || "all".equals(value)) return null;
        try {
            return clamp(Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}