package com.cycads.uaa.identity.command;

/**
 * 权限入参。
 */
public record PermissionCommand(String code, String name, Long appId, String type, String remark) {
}
