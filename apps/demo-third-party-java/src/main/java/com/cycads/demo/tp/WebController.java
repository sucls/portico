package com.cycads.demo.tp;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.util.Map;

/**
 * 五个路由，对应协议里的五步。会话用容器自带的 {@link HttpSession}，
 * 令牌与 claims 只留在服务端——浏览器只有一个 JSESSIONID。
 *
 * <p>这里刻意不用 Spring Security：没有过滤器链、没有 OAuth2LoginConfigurer，
 * 每一步都由代码显式完成，方便看清「谁在什么时候发了什么请求」。</p>
 */
@Controller
public class WebController {

    private static final String S_STATE = "tp.state";
    private static final String S_NONCE = "tp.nonce";
    private static final String S_VERIFIER = "tp.verifier";
    private static final String S_TOKENS = "tp.tokens";
    private static final String S_CLAIMS = "tp.claims";
    private static final String S_USERINFO = "tp.userinfo";

    private final OAuthClient oauth;
    private final OAuthProperties props;

    public WebController(OAuthClient oauth, OAuthProperties props) {
        this.oauth = oauth;
        this.props = props;
    }

    /* ------------------------------------------------------------------ *
     * GET / —— 已登录看身份，未登录看接入参数
     * ------------------------------------------------------------------ */

    @GetMapping("/")
    public String home(HttpSession session, Model model) {
        if (session.getAttribute(S_CLAIMS) != null) {
            return profile(session, model);
        }
        model.addAttribute("cfg", props);
        return "home";
    }

    /* ------------------------------------------------------------------ *
     * GET /login —— 生成 state / nonce / PKCE → 302 到 authorize
     * ------------------------------------------------------------------ */

    @GetMapping("/login")
    public void login(HttpSession session, HttpServletResponse response) throws IOException {
        OAuthClient.Pkce pkce = OAuthClient.createPkce();
        session.setAttribute(S_STATE, OAuthClient.randomToken(16));
        session.setAttribute(S_NONCE, OAuthClient.randomToken(16));
        session.setAttribute(S_VERIFIER, pkce.verifier());

        String target = oauth.authorizeUrl(
                (String) session.getAttribute(S_STATE),
                (String) session.getAttribute(S_NONCE),
                pkce.challenge());
        System.out.println("[1/4] 302 → 授权端点（携带 state / nonce / code_challenge）");
        response.sendRedirect(target);
    }

    /* ------------------------------------------------------------------ *
     * GET /callback —— 校验 state → 换令牌 → 验签 → 取用户信息
     * ------------------------------------------------------------------ */

    @GetMapping("/callback")
    public String callback(@RequestParam(required = false) String code,
                           @RequestParam(required = false) String state,
                           @RequestParam(required = false) String error,
                           @RequestParam(name = "error_description", required = false) String errorDescription,
                           HttpServletRequest request,
                           HttpServletResponse response,
                           Model model) {
        HttpSession session = request.getSession(false);
        model.addAttribute("cfg", props);

        if (error != null) {
            return fail(model, response, 400, "认证中心返回错误：" + error, errorDescription);
        }
        if (session == null || session.getAttribute(S_STATE) == null) {
            return fail(model, response, 400, "会话不存在或已过期",
                    "回调时找不到发起登录时的会话，通常是 Cookie 丢失或回调落到了另一台实例");
        }
        if (code == null || !session.getAttribute(S_STATE).equals(state)) {
            return fail(model, response, 400, "state 校验失败",
                    "期望 " + session.getAttribute(S_STATE) + "，实际 " + state);
        }

        try {
            Map<String, Object> tokens = oauth.exchangeCode(code, (String) session.getAttribute(S_VERIFIER));
            System.out.printf("[2/4] 授权码换令牌成功：scope=%s 有效期=%s 秒%n",
                    tokens.get("scope"), tokens.get("expires_in"));

            String idToken = (String) tokens.get("id_token");
            Map<String, Object> claims = oauth.verifyIdToken(idToken, (String) session.getAttribute(S_NONCE));
            System.out.printf("[3/4] ID Token 验签通过：sub=%s iss=%s%n", claims.get("sub"), claims.get("iss"));

            Map<String, Object> userInfo = Map.of();
            try {
                userInfo = oauth.userInfo((String) tokens.get("access_token"));
                System.out.println("[4/4] /userinfo 返回：" + Json.compact(userInfo));
            } catch (RuntimeException e) {
                // 扩展属性拿不到不影响登录，降级继续
                System.out.println("读取 userinfo 失败：" + e.getMessage());
            }

            // 防会话固定：换一个 session id，再把临时数据清掉
            request.changeSessionId();
            session.removeAttribute(S_STATE);
            session.removeAttribute(S_NONCE);
            session.removeAttribute(S_VERIFIER);
            session.setAttribute(S_TOKENS, tokens);
            session.setAttribute(S_CLAIMS, claims);
            session.setAttribute(S_USERINFO, userInfo);
            return "redirect:/";
        } catch (OAuthClient.OAuthException e) {
            return fail(model, response, 502, e.getMessage(), "认证中心调用失败，检查 issuer 与网络连通性");
        }
    }

    /* ------------------------------------------------------------------ *
     * GET /me、/userinfo —— 展示令牌与用户信息
     * ------------------------------------------------------------------ */

    @GetMapping("/me")
    public String me(HttpSession session, Model model) {
        Object claims = session.getAttribute(S_CLAIMS);
        if (claims == null) {
            return "redirect:/login";
        }
        model.addAttribute("title", "ID Token claims");
        model.addAttribute("json", Json.pretty(claims));
        return "claims";
    }

    @GetMapping("/userinfo")
    public String userinfo(HttpSession session, Model model) {
        @SuppressWarnings("unchecked")
        Map<String, Object> tokens = (Map<String, Object>) session.getAttribute(S_TOKENS);
        if (tokens == null) {
            return "redirect:/login";
        }
        Map<String, Object> info = oauth.userInfo((String) tokens.get("access_token"));
        session.setAttribute(S_USERINFO, info);
        model.addAttribute("title", "UserInfo 响应");
        model.addAttribute("json", Json.pretty(info));
        return "claims";
    }

    /* ------------------------------------------------------------------ *
     * POST /logout —— 本地清会话 + 认证中心也退出
     * ------------------------------------------------------------------ */

    @PostMapping("/logout")
    public void logout(HttpSession session, HttpServletResponse response) throws IOException {
        @SuppressWarnings("unchecked")
        Map<String, Object> tokens = (Map<String, Object>) session.getAttribute(S_TOKENS);
        String idToken = tokens == null ? null : (String) tokens.get("id_token");

        session.invalidate();
        String target = oauth.logoutUrl(idToken, OAuthClient.randomToken(8));
        System.out.println("[logout] 302 → end_session_endpoint（携带 id_token_hint）");
        response.sendRedirect(target);
    }

    @GetMapping("/health")
    @ResponseBody
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    /* ------------------------------------------------------------------ *
     * 内部方法
     * ------------------------------------------------------------------ */

    @SuppressWarnings("unchecked")
    private String profile(HttpSession session, Model model) {
        Map<String, Object> claims = (Map<String, Object>) session.getAttribute(S_CLAIMS);
        Map<String, Object> tokens = (Map<String, Object>) session.getAttribute(S_TOKENS);
        Map<String, Object> userInfo = (Map<String, Object>) session.getAttribute(S_USERINFO);
        model.addAttribute("claims", claims);
        model.addAttribute("tokens", tokens == null ? Map.of() : tokens);
        model.addAttribute("userInfo", userInfo == null ? Map.of() : userInfo);
        long exp = claims.get("exp") instanceof Number n ? n.longValue() : 0L;
        model.addAttribute("remaining", Math.max(0L, exp - System.currentTimeMillis() / 1000));
        model.addAttribute("cfg", props);
        return "profile";
    }

    private String fail(Model model, HttpServletResponse response, int status, String message, String detail) {
        model.addAttribute("message", message);
        model.addAttribute("detail", detail == null ? "" : detail);
        model.addAttribute("cfg", props);
        response.setStatus(status);
        return "error";
    }
}
