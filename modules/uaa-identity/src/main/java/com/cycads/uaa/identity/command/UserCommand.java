package com.cycads.uaa.identity.command;

import java.util.List;

/**
 * 用户创建/编辑入参。password 为空表示编辑时不修改密码。
 */
public record UserCommand(
        String username,
        String password,
        String realName,
        String nickname,
        String email,
        String phone,
        String avatar,
        Long orgId,
        String remark,
        List<Long> roleIds) {
}
