package com.cycads.uaa.auth.web;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.auth.federated.FederatedLoginService;
import com.cycads.uaa.auth.security.CaptchaPolicy;
import com.cycads.uaa.auth.security.CaptchaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;

/**
 * 登录页、验证码与拒绝访问提示。
 */
@Controller
public class LoginController {

    private final UaaProperties properties;
    private final CaptchaService captchaService;
    private final CaptchaPolicy captchaPolicy;
    private final FederatedLoginService federatedLoginService;

    public LoginController(UaaProperties properties, CaptchaService captchaService, CaptchaPolicy captchaPolicy,
                           FederatedLoginService federatedLoginService) {
        this.properties = properties;
        this.captchaService = captchaService;
        this.captchaPolicy = captchaPolicy;
        this.federatedLoginService = federatedLoginService;
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error,
                        @RequestParam(required = false) String logout,
                        @RequestParam(required = false) String username,
                        @RequestParam(required = false) String redirect,
                        Model model,
                        HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken) && error == null) {
            return "redirect:" + (isSafe(redirect) ? redirect : properties.getConsolePath());
        }

        // 必须在渲染前把 CSRF 令牌实体化（它会顺带建立会话）。
        // 原因：登录页整页内联样式，HTML 超过 Tomcat 默认 8KB 响应缓冲后会被提前 flush；
        // 若等到 th:action 处理时（输出已提交）才去建会话，就会抛
        // IllegalStateException: Cannot create a session after the response has been committed。
        materializeCsrfToken(request);

        model.addAttribute("title", properties.getTitle());
        model.addAttribute("logoUrl", properties.getLogoUrl());
        model.addAttribute("themeColor", properties.getThemeColor());
        model.addAttribute("footerText", properties.getFooterText());
        model.addAttribute("username", username == null ? "" : username);
        model.addAttribute("errorMessage", errorMessage(error));
        model.addAttribute("noticeMessage", logout != null ? "您已安全退出" : null);
        model.addAttribute("captchaRequired", captchaPolicy.shouldRequire());
        model.addAttribute("redirect", isSafe(redirect) ? redirect : null);
        // 已启用的第三方身份源（登录页按此渲染按钮）
        model.addAttribute("providers", federatedLoginService.enabledProviders());
        return "login";
    }

    @GetMapping("/captcha")
    public void captcha(HttpSession session, HttpServletResponse response) throws IOException {
        String code = captchaService.createText(properties.getCaptcha().getLength());
        captchaService.store(session, code, properties.getCaptcha().getExpireSeconds());
        response.setContentType("image/png");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        captchaService.write(code, response.getOutputStream());
    }

    @GetMapping("/access-denied")
    public String accessDenied(@RequestParam(required = false) String reason,
                               @RequestParam(required = false) String client_id,
                               Model model) {
        String message = switch (reason == null ? "" : reason) {
            case "no_access" -> "您的账号未被授权访问该应用，请联系应用管理员。";
            case "ip_denied" -> "当前网络环境不在该应用的访问白名单内。";
            case "unknown_client" -> "目标应用不存在或已停用。";
            default -> "您无权访问该资源。";
        };
        model.addAttribute("title", properties.getTitle());
        model.addAttribute("message", message);
        model.addAttribute("clientId", client_id);
        return "access-denied";
    }

    /**
     * 提前触碰 CSRF 令牌，让其背后的会话在响应提交前建立。
     *
     * <p>{@code CsrfFilter} 放进 request 的是 {@code LazyCsrfTokenRepository} 的惰性令牌，
     * 首次取值才会写会话；页面大到需要多次 flush 时，若还等模板里的 {@code th:action}
     * 去触发，就会因为响应已提交而失败。</p>
     */
    private static void materializeCsrfToken(HttpServletRequest request) {
        if (request.getAttribute(CsrfToken.class.getName()) instanceof CsrfToken token) {
            token.getToken();
        }
    }

    private static String errorMessage(String error) {
        if (error == null) {
            return null;
        }
        return switch (error) {
            case "captcha" -> "验证码不正确或已失效";
            case "locked" -> "账号因多次登录失败已被临时锁定，请稍后再试";
            case "bad", "true" -> "用户名或密码错误";
            default -> "登录失败，请重试";
        };
    }

    private static boolean isSafe(String target) {
        return target != null && target.startsWith("/") && !target.startsWith("//") && !target.contains("\\");
    }
}
