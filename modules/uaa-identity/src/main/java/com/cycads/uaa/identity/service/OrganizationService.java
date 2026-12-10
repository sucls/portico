package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.common.exception.ErrorCode;
import com.cycads.uaa.identity.command.OrganizationCommand;
import com.cycads.uaa.identity.entity.Organization;
import com.cycads.uaa.identity.repository.OrganizationRepository;
import com.cycads.uaa.identity.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 组织领域服务。维护邻接表与全路径的一致性。
 */
@Service
@Transactional
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;

    public OrganizationService(OrganizationRepository organizationRepository, UserRepository userRepository) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Organization> list() {
        return organizationRepository.findAllByDeletedFalseOrderBySortNoAscIdAsc();
    }

    @Transactional(readOnly = true)
    public Organization get(Long id) {
        return organizationRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "组织不存在"));
    }

    public Organization create(OrganizationCommand command) {
        String code = requireText(command.code(), "组织编码不能为空").trim();
        if (organizationRepository.existsByCodeAndDeletedFalse(code)) {
            throw new BusinessException(ErrorCode.CONFLICT, "组织编码已存在");
        }
        Organization org = new Organization();
        org.setCode(code);
        org.setName(requireText(command.name(), "组织名称不能为空"));
        org.setParentId(command.parentId());
        org.setSortNo(command.sortNo() == null ? 0 : command.sortNo());
        org.setStatus(command.status() == null ? "ACTIVE" : command.status());
        org.setRemark(command.remark());
        Organization saved = organizationRepository.save(org);
        saved.setFullPath(buildPath(command.parentId(), saved.getId()));
        return organizationRepository.save(saved);
    }

    public Organization update(Long id, OrganizationCommand command) {
        Organization org = get(id);
        if (command.parentId() != null && command.parentId().equals(id)) {
            throw new BusinessException("上级组织不能是自身");
        }
        String oldPath = org.getFullPath();
        org.setName(requireText(command.name(), "组织名称不能为空"));
        org.setParentId(command.parentId());
        org.setSortNo(command.sortNo() == null ? 0 : command.sortNo());
        if (command.status() != null) {
            org.setStatus(command.status());
        }
        org.setRemark(command.remark());
        org.setFullPath(buildPath(command.parentId(), id));
        Organization saved = organizationRepository.save(org);

        if (oldPath != null && !oldPath.equals(saved.getFullPath())) {
            rebaseChildren(id, oldPath, saved.getFullPath());
        }
        return saved;
    }

    private void rebaseChildren(Long selfId, String oldPrefix, String newPrefix) {
        List<Organization> descendants = organizationRepository.findByFullPathStartingWithAndDeletedFalse(oldPrefix);
        for (Organization child : descendants) {
            if (child.getId().equals(selfId)) {
                continue;
            }
            child.setFullPath(newPrefix + child.getFullPath().substring(oldPrefix.length()));
            organizationRepository.save(child);
        }
    }

    public void delete(Long id) {
        Organization org = get(id);
        if (organizationRepository.existsByParentIdAndDeletedFalse(id)) {
            throw new BusinessException("存在下级组织，无法删除");
        }
        if (userRepository.existsByOrgIdAndDeletedFalse(id)) {
            throw new BusinessException("组织下仍有用户，无法删除");
        }
        org.setDeleted(true);
        organizationRepository.save(org);
    }

    private String buildPath(Long parentId, Long id) {
        if (parentId == null) {
            return "/" + id + "/";
        }
        Organization parent = organizationRepository.findByIdAndDeletedFalse(parentId)
                .orElseThrow(() -> new BusinessException("上级组织不存在"));
        String parentPath = parent.getFullPath() == null ? "/" + parent.getId() + "/" : parent.getFullPath();
        return parentPath + id + "/";
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(message);
        }
        return value;
    }
}
