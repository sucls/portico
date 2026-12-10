package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.common.exception.ErrorCode;
import com.cycads.uaa.identity.command.PermissionCommand;
import com.cycads.uaa.identity.entity.Permission;
import com.cycads.uaa.identity.repository.PermissionRepository;
import com.cycads.uaa.identity.repository.RolePermissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 权限领域服务。
 */
@Service
@Transactional
public class PermissionService {

    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public PermissionService(PermissionRepository permissionRepository,
                             RolePermissionRepository rolePermissionRepository) {
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Transactional(readOnly = true)
    public List<Permission> list(String keyword, Long appId) {
        return permissionRepository.search(keyword == null ? "" : keyword.trim(), appId);
    }

    @Transactional(readOnly = true)
    public Permission get(Long id) {
        return permissionRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "权限不存在"));
    }

    public Permission create(PermissionCommand command) {
        String code = requireText(command.code(), "权限编码不能为空").trim();
        if (command.appId() == null
                ? permissionRepository.existsByAppIdIsNullAndCodeAndDeletedFalse(code)
                : permissionRepository.existsByAppIdAndCodeAndDeletedFalse(command.appId(), code)) {
            throw new BusinessException(ErrorCode.CONFLICT, "权限编码已存在");
        }
        Permission permission = new Permission();
        permission.setCode(code);
        permission.setName(requireText(command.name(), "权限名称不能为空"));
        permission.setAppId(command.appId());
        permission.setType(command.type() == null ? "API" : command.type());
        permission.setRemark(command.remark());
        return permissionRepository.save(permission);
    }

    public Permission update(Long id, PermissionCommand command) {
        Permission permission = get(id);
        permission.setName(requireText(command.name(), "权限名称不能为空"));
        permission.setAppId(command.appId());
        permission.setType(command.type() == null ? "API" : command.type());
        permission.setRemark(command.remark());
        return permissionRepository.save(permission);
    }

    public void delete(Long id) {
        Permission permission = get(id);
        permission.setDeleted(true);
        permissionRepository.save(permission);
        rolePermissionRepository.deleteByPermissionId(id);
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(message);
        }
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
