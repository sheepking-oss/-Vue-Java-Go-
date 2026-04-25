package com.approval.service;

import com.approval.dto.Result;
import com.approval.entity.Permission;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface PermissionService extends IService<Permission> {

    Result<List<Permission>> getUserPermissions(Long userId);

    Result<List<Permission>> getRolePermissions(Long roleId);

    Result<List<Permission>> getPermissionTree();

    Result<List<Map<String, Object>>> getPermissionMenus(Long userId);

    Result<Boolean> hasPermission(Long userId, String permissionCode);

    Result<Boolean> hasRole(Long userId, String roleCode);

    Result<Boolean> assignPermissionsToRole(Long roleId, List<Long> permissionIds);

    Result<List<Long>> getRolePermissionIds(Long roleId);

    Result<List<Permission>> getChildPermissions(Long parentId);
}
