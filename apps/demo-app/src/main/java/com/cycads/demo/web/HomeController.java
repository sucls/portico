package com.cycads.demo.web;

import com.cycads.uaa.client.UaaClientProperties;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 页面入口：展示当前登录身份与令牌内容，用于验证接入是否正确。
 */
@Controller
public class HomeController {

    private final UaaClientProperties properties;

    public HomeController(UaaClientProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/")
    public String index(Authentication authentication, Model model) {
        model.addAttribute("view", describe(authentication));
        model.addAttribute("issuer", properties.getIssuer());
        model.addAttribute("clientId", properties.getClientId());
        return "index";
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication,
                          @RegisteredOAuth2AuthorizedClient("uaa") OAuth2AuthorizedClient client,
                          Model model) {
        UserView view = describe(authentication);
        model.addAttribute("view", view);
        model.addAttribute("issuer", properties.getIssuer());
        model.addAttribute("clientId", properties.getClientId());
        model.addAttribute("claims", view.getClaims());

        if (client != null && client.getAccessToken() != null) {
            String accessToken = client.getAccessToken().getTokenValue();
            model.addAttribute("accessTokenPreview", preview(accessToken));
            model.addAttribute("accessTokenLength", accessToken.length());
        }
        if (authentication != null && authentication.getPrincipal() instanceof OidcUser oidcUser
                && oidcUser.getIdToken() != null) {
            model.addAttribute("idToken", oidcUser.getIdToken().getTokenValue());
        }
        return "profile";
    }

    private UserView describe(Authentication authentication) {
        if (!(authentication instanceof OAuth2AuthenticationToken token)
                || !(token.getPrincipal() instanceof OidcUser oidcUser)) {
            return new UserView(false, null, null, List.of(), Map.of());
        }
        Map<String, Object> claims = new LinkedHashMap<>(oidcUser.getClaims());
        String displayName = firstNonBlank(
                stringValue(claims.get("name")),
                stringValue(claims.get("preferred_username")),
                oidcUser.getName());
        List<String> roles = valueList(claims.get("roles"));
        List<String> authorities = token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        return new UserView(true, oidcUser.getName(), displayName, roles, claims, authorities);
    }

    private static String preview(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= 48 ? value : value.substring(0, 48) + "…";
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "未知用户";
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static List<String> valueList(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }

    public static class UserView {

        private final boolean loggedIn;
        private final String username;
        private final String displayName;
        private final List<String> roles;
        private final Map<String, Object> claims;
        private final List<String> authorities;

        public UserView(boolean loggedIn, String username, String displayName,
                        List<String> roles, Map<String, Object> claims, List<String> authorities) {
            this.loggedIn = loggedIn;
            this.username = username;
            this.displayName = displayName;
            this.roles = roles;
            this.claims = claims;
            this.authorities = authorities;
        }

        public UserView(boolean loggedIn, String username, String displayName,
                        List<String> roles, Map<String, Object> claims) {
            this(loggedIn, username, displayName, roles, claims, List.of());
        }

        public boolean isLoggedIn() {
            return loggedIn;
        }

        public String getUsername() {
            return username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public List<String> getRoles() {
            return roles;
        }

        public Map<String, Object> getClaims() {
            return claims;
        }

        public List<String> getAuthorities() {
            return authorities;
        }
    }
}
