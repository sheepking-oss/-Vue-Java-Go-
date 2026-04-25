package com.approval.service.impl;

import com.approval.dto.Result;
import com.approval.entity.Permission;
import com.approval.entity.Role;
import com.approval.entity.RolePermission;
import com.approval.entity.UserRole;
import com.approval.repository.*;
import com.approval.service.PermissionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PermissionServiceImpl extends ServiceImpl<PermissionRepository, Permission> implements PermissionService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public PermissionServiceImpl(UserRepository userRepository,
                                  RoleRepository roleRepository,
                                  UserRoleRepository userRoleRepository,
                                  RolePermissionRepository rolePermissionRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Override
    public Result<List<Permission>> getUserPermissions(Long userId) {
        List<UserRole> userRoles = userRoleRepository.findByUserId(userId);
        if (CollectionUtils.isEmpty(userRoles)) {
            return Result.success(new ArrayList<>());
        }

        List<Long> roleIds = userRoles.stream()
                .map(UserRole::getRoleId)
                .collect(Collectors.toList());

        Set<Long> permissionIds = new HashSet<>();
        for (Long roleId : roleIds) {
            List<RolePermission> rolePermissions = rolePermissionRepository.findByRoleId(roleId);
            if (!CollectionUtils.isEmpty(rolePermissions)) {
                rolePermissions.stream()
                        .map(RolePermission::getPermissionId)
                        .forEach(permissionIds::add);
            }
        }

        if (CollectionUtils.isEmpty(permissionIds)) {
            return Result.success(new ArrayList<>());
        }

        List<Permission> permissions = listByIds(permissionIds);
        permissions.sort(Comparator.comparing(Permission::getSort));

        return Result.success(permissions);
    }

    @Override
    public Result<List<Permission>> getRolePermissions(Long roleId) {
        List<RolePermission> rolePermissions = rolePermissionRepository.findByRoleId(roleId);
        if (CollectionUtils.isEmpty(rolePermissions)) {
            return Result.success(new ArrayList<>());
        }

        List<Long> permissionIds = rolePermissions.stream()
                .map(RolePermission::getPermissionId)
                .collect(Collectors.toList());

        List<Permission> permissions = listByIds(permissionIds);
        permissions.sort(Comparator.comparing(Permission::getSort));

        return Result.success(permissions);
    }

    @Override
    public Result<List<Permission>> getPermissionTree() {
        List<Permission> allPermissions = list(new LambdaQueryWrapper<Permission>()
                .orderByAsc(Permission::getSort));

        return Result.success(allPermissions);
    }

    @Override
    public Result<List<Map<String, Object>>> getPermissionMenus(Long userId) {
        Result<List<Permission>> result = getUserPermissions(userId);
        List<Permission> permissions = result.getData();

        if (CollectionUtils.isEmpty(permissions)) {
            return Result.success(new ArrayList<>());
        }

        List<Permission> menus = permissions.stream()
                .filter(p -> "menu".equals(p.getType()) || "directory".equals(p.getType()))
                .collect(Collectors.toList());

        List<Map<String, Object>> menuTree = buildMenuTree(menus, 0L);

        return Result.success(menuTree);
    }

    private List<Map<String, Object>> buildMenuTree(List<Permission> menus, Long parentId) {
        List<Map<String, Object>> tree = new ArrayList<>();

        List<Permission> parentMenus = menus.stream()
                .filter(m -> Objects.equals(m.getParentId(), parentId))
                .sorted(Comparator.comparing(Permission::getSort))
                .collect(Collectors.toList());

        for (Permission menu : parentMenus) {
            Map<String, Object> menuMap = new HashMap<>();
            menuMap.put("id", menu.getId());
            menuMap.put("name", menu.getName());
            menuMap.put("code", menu.getCode());
            menuMap.put("path", menu.getPath());
            menuMap.put("component", menu.getComponent());
            menuMap.put("icon", menu.getIcon());
            menuMap.put("type", menu.getType());
            menuMap.put("sort", menu.getSort());

            List<Map<String, Object>> children = buildMenuTree(menus, menu.getId());
            if (!CollectionUtils.isEmpty(children)) {
                menuMap.put("children", children);
            }

            tree.add(menuMap);
        }

        return tree;
    }

    @Override
    public Result<Boolean> hasPermission(Long userId, String permissionCode) {
        Result<List<Permission>> result = getUserPermissions(userId);
        List<Permission> permissions = result.getData();

        if (CollectionUtils.isEmpty(permissions)) {
            return Result.success(false);
        }

        boolean hasPermission = permissions.stream()
                .anyMatch(p -> permissionCode.equals(p.getPermission()) || permissionCode.equals(p.getCode()));

        return Result.success(hasPermission);
    }

    @Override
    public Result<Boolean> hasRole(Long userId, String roleCode) {
        List<UserRole> userRoles = userRoleRepository.findByUserId(userId);
        if (CollectionUtils.isEmpty(userRoles)) {
            return Result.success(false);
        }

        List<Long> roleIds = userRoles.stream()
                .map(UserRole::getRoleId)
                .collect(Collectors.toList());

        List<Role> roles = roleRepository.listByIds(roleIds);
        if (CollectionUtils.isEmpty(roles)) {
            return Result.success(false);
        }

        boolean hasRole = roles.stream()
                .anyMatch(r -> roleCode.equals(r.getCode()));

        return Result.success(hasRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> assignPermissionsToRole(Long roleId, List<Long> permissionIds) {
        rolePermissionRepository.delete(new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getRoleId, roleId));

        if (!CollectionUtils.isEmpty(permissionIds)) {
            for (Long permissionId : permissionIds) {
                RolePermission rolePermission = new RolePermission();
                rolePermission.setRoleId(roleId);
                rolePermission.setPermissionId(permissionId);
                rolePermissionRepository.insert(rolePermission);
            }
        }

        log.info("分配权限给角色成功: roleId={}, permissionIds={}", roleId, permissionIds);
        return Result.success("分配成功", true);
    }

    @Override
    public Result<List<Long>> getRolePermissionIds(Long roleId) {
        List<RolePermission> rolePermissions = rolePermissionRepository.findByRoleId(roleId);
        if (CollectionUtils.isEmpty(rolePermissions)) {
            return Result.success(new ArrayList<>());
        }

        List<Long> permissionIds = rolePermissions.stream()
                .map(RolePermission::getPermissionId)
                .collect(Collectors.toList());

        return Result.success(permissionIds);
    }

    @Override
    public Result<List<Permission>> getChildPermissions(Long parentId) {
        List<Permission> permissions = list(new LambdaQueryWrapper<Permission>()
                .eq(Permission::getParentId, parentId)
                .orderByAsc(Permission::getSort));

        return Result.success(permissions);
    }
}
