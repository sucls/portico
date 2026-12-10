package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.common.exception.ErrorCode;
import com.cycads.uaa.identity.entity.Scope;
import com.cycads.uaa.identity.repository.ScopeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 授权范围（Scope）目录服务。
 */
@Service
@Transactional
public class ScopeService {

    private final ScopeRepository scopeRepository;

    public ScopeService(ScopeRepository scopeRepository) {
        this.scopeRepository = scopeRepository;
    }

    @Transactional(readOnly = true)
    public List<Scope> list() {
        return scopeRepository.findAllByDeletedFalseOrderByCodeAsc();
    }

    public Scope create(String code, String name, String description) {
        String normalized = requireText(code, "Scope 编码不能为空").trim();
        if (scopeRepository.existsByCodeAndDeletedFalse(normalized)) {
            throw new BusinessException(ErrorCode.CONFLICT, "Scope 已存在");
        }
        Scope scope = new Scope();
        scope.setCode(normalized);
        scope.setName(requireText(name, "Scope 名称不能为空"));
        scope.setDescription(description);
        return scopeRepository.save(scope);
    }

    public Scope update(Long id, String name, String description) {
        Scope scope = scopeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Scope 不存在"));
        scope.setName(requireText(name, "Scope 名称不能为空"));
        scope.setDescription(description);
        return scopeRepository.save(scope);
    }

    public void delete(Long id) {
        Scope scope = scopeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Scope 不存在"));
        if (scope.isBuiltin()) {
            throw new BusinessException("内置 Scope 不允许删除");
        }
        scope.setDeleted(true);
        scopeRepository.save(scope);
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(message);
        }
        return value;
    }
}
