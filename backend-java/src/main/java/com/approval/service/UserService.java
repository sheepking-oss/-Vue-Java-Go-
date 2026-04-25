package com.approval.service;

import com.approval.dto.Result;
import com.approval.entity.User;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.Map;

public interface UserService extends IService<User> {

    Result<Map<String, Object>> login(String username, String password);

    Result<Map<String, Object>> getUserInfo(Long userId);

    Result<Boolean> logout();

    Result<Boolean> updatePassword(Long userId, String oldPassword, String newPassword);

    Result<Page<User>> getUserPage(int page, int size, String username, String name, Integer status);

    Result<User> createUser(User user);

    Result<User> updateUser(User user);

    Result<Boolean> deleteUser(Long id);

    Result<User> getUserById(Long id);

    User findByUsername(String username);
}
