package com.cycads.uaa.admin.dto;

import com.cycads.uaa.identity.command.ClientCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 客户端创建/编辑请求。
 */
public record ClientRequest(
        @NotBlank(message = "应用标识不能为空")
        @Size(max = 64, message = "应用标识长度不得超过 64")
        String clientId,

        @NotBlank(message = "应用名称不能为空")
        @Size(max = 128, message = "应用名称长度不得超过 128")
        String clientName,

        String clientType,
        List<String> grantTypes,
        List<String> authMethods,
        List<String> redirectUris,
        List<String> postLogoutRedirectUris,
        List<String> scopes,
        Integer accessTokenTtlMinutes,
        Integer refreshTokenTtlMinutes,
        Integer authorizationCodeTtlMinutes,
        Integer idTokenTtlMinutes,
        Boolean requirePkce,
        Boolean requireConsent,
        String accessPolicy,
        String appUrl,
        String logoUrl,
        String themeColor,
        String ipWhitelist,
        String remark,
        List<Long> accessRoleIds,
        List<Long> accessUserIds) {

    public ClientCommand toCommand() {
        return new ClientCommand(clientId, clientName, clientType, grantTypes, authMethods,
                redirectUris, postLogoutRedirectUris, scopes,
                accessTokenTtlMinutes, refreshTokenTtlMinutes, authorizationCodeTtlMinutes, idTokenTtlMinutes,
                requirePkce, requireConsent, accessPolicy,
                appUrl, logoUrl, themeColor, ipWhitelist, remark,
                accessRoleIds, accessUserIds);
    }
}
