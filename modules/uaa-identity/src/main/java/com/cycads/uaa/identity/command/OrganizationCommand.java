package com.cycads.uaa.identity.command;

/**
 * 组织入参。
 */
public record OrganizationCommand(Long parentId, String code, String name, Integer sortNo, String status, String remark) {
}
