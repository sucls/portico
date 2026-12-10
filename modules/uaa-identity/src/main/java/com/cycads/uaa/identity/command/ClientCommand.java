package com.cycads.uaa.identity.command;

import java.util.List;

/**
 * 客户端创建/编辑入参。
 */
public record ClientCommand(
        String clientId,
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
}
