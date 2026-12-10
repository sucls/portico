package com.cycads.uaa.admin.dto;

import com.cycads.uaa.identity.entity.IdentityProvider;
import com.cycads.uaa.identity.service.FederatedIdentityService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 身份源创建/编辑请求。
 *
 * <p>{@code clientSecret} 为空时表示「不修改」，避免页面回显后把密钥覆盖成空。</p>
 */
public record IdentityProviderRequest(
        @NotBlank(message = "标识不能为空")
        @Size(max = 32, message = "标识长度不得超过 32")
        String code,

        @NotBlank(message = "名称不能为空")
        @Size(max = 64, message = "名称长度不得超过 64")
        String name,

        /** OIDC / OAUTH2 / WECHAT */
        @NotBlank(message = "类型不能为空")
        String type,

        String issuer,
        @NotBlank(message = "client_id 不能为空")
        String clientId,
        String clientSecret,
        String scopes,
        @NotBlank(message = "回调地址不能为空")
        String redirectUri,
        String userNameAttr,
        String emailAttr,
        String avatarAttr,
        /** AUTO_CREATE / BIND_ONLY */
        String bindingMode,
        Long defaultRoleId,
        Long defaultOrgId,
        String icon,
        Integer sortNo,
        String status,
        String remark) {

    public FederatedIdentityService.IdentityProviderCommand toCommand() {
        return new FederatedIdentityService.IdentityProviderCommand(code, name, type, issuer, clientId,
                clientSecret, scopes, redirectUri, userNameAttr, emailAttr, avatarAttr, bindingMode,
                defaultRoleId, defaultOrgId, icon, sortNo, status, remark);
    }

    /** 登录页按钮用的最小信息。 */
    public record LoginOption(String code, String name, String icon) {
        public static LoginOption of(IdentityProvider provider) {
            return new LoginOption(provider.getCode(), provider.getName(), provider.getIcon());
        }
    }
}
