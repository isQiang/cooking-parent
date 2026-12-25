package com.cooking.common.constant;

/**
 * 统一业务状态码枚举。
 * 0 表示成功；其余与 HTTP 语义对齐，便于前端按码分支处理。
 */
public enum ResultCode {
    /** 成功 */
    SUCCESS(0, "success"),
    /** 请求参数不合法（校验失败 / 格式错误） */
    BAD_REQUEST(400, "请求参数不合法"),
    /** 未授权（未登录 / token 无效 / 签名错误） */
    UNAUTHORIZED(401, "未授权"),
    /** 已登录但无权限访问（缺少接口所需角色或权限标识） */
    FORBIDDEN(403, "无权限访问"),
    /** 请求过于频繁（限流） */
    TOO_MANY_REQUESTS(429, "请求过于频繁"),
    /** 服务器内部错误 */
    SERVER_ERROR(500, "服务器内部错误");

    /** 业务状态码 */
    private final int code;
    /** 默认提示文案 */
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /** 业务状态码 */
    public int code() {
        return code;
    }

    /** 默认提示文案 */
    public String message() {
        return message;
    }
}