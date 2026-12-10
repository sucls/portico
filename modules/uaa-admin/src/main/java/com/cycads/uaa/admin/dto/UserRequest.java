package com.cycads.uaa.admin.dto;

import com.cycads.uaa.identity.command.UserCommand;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 用户创建/编辑请求。
 */
public record UserRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(max = 64, message = "用户名长度不得超过 64")
        String username,

        @Size(min = 8, max = 64, message = "密码长度需在 8 到 64 位之间")
        String password,

        @Size(max = 64, message = "姓名长度不得超过 64")
        String realName,

        @Size(max = 64, message = "昵称长度不得超过 64")
        String nickname,

        @Email(message = "邮箱格式不正确")
        String email,

        String phone,
        String avatar,
        Long orgId,
        String remark,
        List<Long> roleIds) {

    public UserCommand toCommand() {
        return new UserCommand(username, password, realName, nickname, email, phone, avatar, orgId, remark, roleIds);
    }
}
