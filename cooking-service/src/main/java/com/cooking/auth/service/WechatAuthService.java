package com.cooking.auth.service;

import com.cooking.base.dto.LoginResult;
import com.cooking.common.exception.BusinessException;
import com.cooking.dao.entity.UserEntity;
import com.cooking.dao.manager.UserManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * 微信小程序登录：wx.login 的 code → code2session 换取 openid → 自动注册 / 登录 → 签发 JWT。
 * 需配置环境变量 COOKING_WX_APPID / COOKING_WX_SECRET（小程序后台获取）。
 */
@Service
public class WechatAuthService {
    /** 微信 code2session 接口地址 */
    private static final String CODE2SESSION_URL =
            "https://api.weixin.qq.com/sns/jscode2session?appid={appid}&secret={secret}&js_code={code}&grant_type=authorization_code";

    private final UserManager users;
    private final TokenService tokens;
    private final RestClient http = RestClient.create();
    private final ObjectMapper mapper = new ObjectMapper();
    /** 小程序 appid（环境变量 COOKING_WX_APPID） */
    private final String appid;
    /** 小程序密钥（环境变量 COOKING_WX_SECRET） */
    private final String secret;

    public WechatAuthService(UserManager users, TokenService tokens) {
        this.users = users;
        this.tokens = tokens;
        this.appid = System.getenv().getOrDefault("COOKING_WX_APPID", "");
        this.secret = System.getenv().getOrDefault("COOKING_WX_SECRET", "");
    }

    /**
     * 微信 code 登录：首次登录自动注册（仅 openid 身份），并发首登冲突时回读已注册用户。
     *
     * @param code wx.login 获取的临时登录凭证
     * @return 登录结果（token / 有效期 / 用户信息）
     * @throws BusinessException 500 未配置 / 微信服务异常；401 code 无效
     */
    public LoginResult login(String code) {
        if (appid.isBlank() || secret.isBlank()) {
            throw new BusinessException(500, "微信登录未配置：请设置 COOKING_WX_APPID / COOKING_WX_SECRET");
        }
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
        UserEntity user = users.findByOpenid(openid);
        if (user == null) {
            // 首次微信登录自动注册；并发首登时唯一键冲突则回读已注册的用户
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
}