package com.cooking.auth.service;

import com.cooking.base.dto.LoginResult;
import com.cooking.common.exception.BusinessException;
import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.manager.UserManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * 微信小程序静默登录：wx.login 拿到的临时 code → code2session 换取 openid → 首次自动注册（仅 openid 身份）→ 签发 JWT。
 * <p>
 * 配置（application.yml → cooking.wechat，可用环境变量覆盖）：
 * <ul>
 *   <li>appid / secret：生产环境必须配置真实小程序凭据（COOKING_WX_APPID / COOKING_WX_SECRET）；</li>
 *   <li>mock-enabled：仅在 appid / secret 都为空时生效的本地模拟登录开关，便于未申请小程序凭据时联调：
 *       code 以 {@code mock:<name>} 开头映射为测试账号 openid=mock_&lt;name&gt;（可模拟多账号），
 *       其他任意 code 统一映射为 openid=mock_dev_user（多次启动稳定同一测试账号）。
 *       一旦配置了真实 appid / secret，模拟逻辑自动失效。</li>
 * </ul>
 * 登录成功后自动授予默认角色 ROLE_USER（已有任意角色时不重复授予），并在 LoginResult 中返回角色与权限标识。
 */
@Service
public class WechatAuthService {
    /** 日志 */
    private static final Logger log = LoggerFactory.getLogger(WechatAuthService.class);
    /** 微信 code2session 接口地址 */
    private static final String CODE2SESSION_URL =
            "https://api.weixin.qq.com/sns/jscode2session?appid={appid}&secret={secret}&js_code={code}&grant_type=authorization_code";
    /** 模拟登录默认测试账号 openid */
    private static final String MOCK_DEFAULT_OPENID = "mock_dev_user";
    /** openid 最大长度（users.openid VARCHAR(64)） */
    private static final int OPENID_MAX = 64;

    private final UserManager users;
    private final TokenService tokens;
    private final RestClient http = buildClient();
    private final ObjectMapper mapper = new ObjectMapper();
    /** 小程序 appid（cooking.wechat.appid / COOKING_WX_APPID） */
    private final String appid;
    /** 小程序密钥（cooking.wechat.secret / COOKING_WX_SECRET） */
    private final String secret;
    /** 是否允许本地模拟静默登录（仅在 appid / secret 未配置时生效） */
    private final boolean mockEnabled;

    public WechatAuthService(UserManager users, TokenService tokens,
                             @Value("${cooking.wechat.appid:}") String appid,
                             @Value("${cooking.wechat.secret:}") String secret,
                             @Value("${cooking.wechat.mock-enabled:false}") boolean mockEnabled) {
        this.users = users;
        this.tokens = tokens;
        this.appid = appid == null ? "" : appid.trim();
        this.secret = secret == null ? "" : secret.trim();
        this.mockEnabled = mockEnabled;
        if (this.appid.isBlank() || this.secret.isBlank()) {
            if (mockEnabled) {
                log.warn("微信登录未配置 cooking.wechat.appid / secret，已启用本地模拟静默登录（测试账号 openid={}，code 传 mock:<name> 可模拟其他账号）；生产环境请配置真实小程序凭据", MOCK_DEFAULT_OPENID);
            } else {
                log.warn("微信登录未配置 cooking.wechat.appid / secret，微信静默登录接口将返回 500，请配置 COOKING_WX_APPID / COOKING_WX_SECRET");
            }
        }
    }

    /**
     * 微信静默登录：code → openid → 登录 / 首次自动注册 → 签发令牌。
     *
     * @param code wx.login 获取的临时登录凭证（本地模拟模式下任意非空字符串均可，mock:&lt;name&gt; 可指定测试账号）
     * @return 登录结果（token / 有效期 / 用户信息 / 角色 / 权限标识）
     * @throws BusinessException 401 code 无效；500 未配置微信凭据 / 微信服务异常
     */
    public LoginResult login(String code) {
        String openid = resolveOpenid(code);
        UserEntity user = users.findByOpenid(openid);
        if (user == null) {
            // 首次微信登录自动注册（仅 openid 身份）；并发首登时唯一键冲突则回读已注册的用户
            user = new UserEntity();
            user.setOpenid(openid);
            user.setNickname("掌勺小当家");
            try {
                users.insert(user);
            } catch (org.springframework.dao.DuplicateKeyException e) {
                user = users.findByOpenid(openid);
                if (user == null) throw new BusinessException(500, "微信登录失败，请重试");
            }
        }
        return tokens.issue(user);
    }

    /**
     * 获取 openid：配置了真实凭据走微信 code2session；否则按 mock-enabled 走本地模拟。
     *
     * @param code wx.login 临时凭证
     * @return 微信 openid（或模拟 openid）
     */
    private String resolveOpenid(String code) {
        if (!appid.isBlank() && !secret.isBlank()) {
            return fetchOpenidFromWechat(code);
        }
        if (mockEnabled) {
            return mockOpenid(code);
        }
        throw new BusinessException(500, "微信登录未配置：请设置 cooking.wechat.appid / secret（环境变量 COOKING_WX_APPID / COOKING_WX_SECRET）");
    }

    /**
     * 调用微信 jscode2session 换取 openid。
     *
     * @param code wx.login 临时凭证
     * @return openid
     * @throws BusinessException 500 调用 / 解析失败；401 微信返回错误或未返回 openid
     */
    private String fetchOpenidFromWechat(String code) {
        String body;
        try {
            body = http.get().uri(CODE2SESSION_URL, appid, secret, code).retrieve().body(String.class);
        } catch (Exception e) {
            throw new BusinessException(500, "微信服务调用失败，请稍后重试");
        }
        JsonNode node;
        try {
            node = mapper.readTree(body == null ? "{}" : body);
        } catch (Exception e) {
            throw new BusinessException(500, "微信登录响应解析失败");
        }
        int errcode = node.path("errcode").asInt(0);
        if (errcode != 0) {
            throw new BusinessException(401, "微信登录失败：" + node.path("errmsg").asText("unknown error"));
        }
        String openid = node.path("openid").asText("");
        if (openid.isBlank()) {
            throw new BusinessException(401, "微信登录失败：未获取到 openid");
        }
        return openid;
    }

    /**
     * 本地模拟 openid：
     * code 为 {@code mock:<name>} 时返回 {@code mock_<name>}（仅保留字母数字下划线中划线），便于模拟多个测试账号；
     * 其他 code 统一返回固定测试账号 {@value #MOCK_DEFAULT_OPENID}，保证小程序多次重启登录仍是同一用户。
     *
     * @param code 请求传入的 code
     * @return 模拟 openid
     */
    private String mockOpenid(String code) {
        String raw = code == null ? "" : code.trim();
        if (raw.startsWith("mock:")) {
            String name = raw.substring(5).replaceAll("[^a-zA-Z0-9_-]", "");
            if (!name.isEmpty()) {
                String openid = "mock_" + name;
                return openid.length() > OPENID_MAX ? openid.substring(0, OPENID_MAX) : openid;
            }
        }
        return MOCK_DEFAULT_OPENID;
    }

    /**
     * 构建带超时的 HTTP 客户端（连接 3 秒、读取 5 秒），避免微信接口异常时长时间阻塞登录线程。
     *
     * @return RestClient 实例
     */
    private static RestClient buildClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().requestFactory(factory).build();
    }
}
