package com.cycads.uaa.identity.command;

/**
 * 角色入参。
 */
public record RoleCommand(String code, String name, Long appId, String remark) {
}
