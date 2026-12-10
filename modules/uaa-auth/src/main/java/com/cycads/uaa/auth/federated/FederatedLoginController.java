package com.cycads.uaa.auth.federated;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.auth.web.ClientIpResolver;
import com.cycads.uaa.auth.security.UaaUserDetailsService;
import com.cycads.uaa.identity.service.LoginLogService;
import com.cycads.uaa.identity.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;

/**
 * 联邦登录入口。
 *
 * <p>两个端点都在登录链（未认证可访问）：</p>
 * <ul>
 *   <li>{@code GET /federated/{idp}/authorize}：生成 state/nonce/PKCE 后 302 到上游；</li>
 *   <li>{@code GET /federated/callback/{idp}}：校验 state、换令牌、建本地会话，
 *       然后跳回原始请求（SAS 的 authorize 已被 RequestCache 记住），下游应用无感。</li>
 * </ul>
 */
@Controller
@RequestMapping("/federated")
public class FederatedLoginController {

    private static final Logger log = LoggerFactory.getLogger(FederatedLoginController.class);

    private final FederatedLoginService loginService;
    private final UaaUserDetailsService userDetailsService;
    private final UserService userService;
    private final LoginLogService loginLogService;
    private final UaaProperties properties;

    public FederatedLoginController(FederatedLoginService loginService,
                                    UaaUserDetailsService userDetailsService,
                                    UserService userService,
                                    LoginLogService loginLogService,
                                    UaaProperties properties) {
        this.loginService = loginService;
        this.userDetailsService = userDetailsService;
        this.userService = userService;
        this.loginLogService = loginLogService;
        this.properties = properties;
    }

    /**
     * 发起联邦登录。
     *
     * <p>失败情形都用错误页承接而不是抛 500：常见的是身份源刚被停用、标识拼错，
     * 或上游 discovery 不可达——这些对使用者来说都是「可读的提示」而非白屏。</p>
     */
    @GetMapping("/{idpCode}/authorize")
    public String authorize(@PathVariable String idpCode, HttpSession session,
                            HttpServletResponse response, Model model) throws IOException {
        try {
            String target = loginService.startUrl(idpCode, session);
            response.sendRedirect(target);
            return null;
        } catch (FederatedLoginException | BusinessException e) {
            return renderError(model, response, e.getMessage(), "请返回登录页重试，或改用账号密码登录");
        } catch (RuntimeException e) {
            log.error("发起联邦登录失败：idp={}", idpCode, e);
            return renderError(model, response, "无法发起第三方登录：" + e.getMessage(), "详情见服务端日志");
        }
    }

    @GetMapping("/callback/{idpCode}")
    public String callback(@PathVariable String idpCode,
                           @RequestParam(required = false) String code,
                           @RequestParam(required = false) String state,
                           @RequestParam(required = false) String error,
                           @RequestParam(name = "error_description", required = false) String errorDescription,
                           HttpServletRequest request,
                           HttpServletResponse response,
                           Model model) throws IOException {

        if (error != null) {
            return renderError(model, response, "上游拒绝或取消授权：" + error, errorDescription);
        }
        try {
            FederatedLoginService.Result result = loginService.finish(idpCode, code, state, request);
            signIn(result, request, response);
            return null;
        } catch (FederatedLoginException e) {
            return renderError(model, response, e.getMessage(), "请重试，或改用账号密码登录");
        } catch (RuntimeException e) {
            log.error("联邦登录失败：idp={}", idpCode, e);
            return renderError(model, response, "第三方登录失败：" + e.getMessage(), "详情见服务端日志");
        }
    }

    /**
     * 建立与表单登录等价的会话：同一套 SecurityContext 与 Cookie，
     * 因此 SAS 后续签发授权码时完全不知道用户是用什么方式登录的。
     */
    private void signIn(FederatedLoginService.Result result, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String username = result.user().getUsername();
        UserDetails principal = userDetailsService.loadForFederated(username);

        // 防会话固定：换 session id（同会话内的 saved request 会保留）
        request.changeSessionId();
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);

        String ip = ClientIpResolver.resolve(request);
        userService.markLoginSuccess(result.user().getId(), ip);
        loginLogService.record(result.user().getId(), username, null, true, null, ip,
                request.getHeader("User-Agent"), result.provider().getCode());
        log.info("联邦登录成功：provider={} user={} created={}",
                result.provider().getCode(), username, result.created());

        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        SavedRequest saved = requestCache.getRequest(request, response);
        String target = saved != null ? saved.getRedirectUrl() : properties.getConsolePath();
        if (saved != null) {
            requestCache.removeRequest(request, response);
        }
        new DefaultRedirectStrategy().sendRedirect(request, response, target);
    }

    private String renderError(Model model, HttpServletResponse response, String message, String detail) {
        model.addAttribute("title", properties.getTitle());
        model.addAttribute("message", message == null ? "第三方登录失败" : message);
        model.addAttribute("detail", detail == null ? "" : detail);
        response.setStatus(400);
        return "federated-error";
    }
}
