package com.approval.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import com.approval.dto.Result;
import com.approval.entity.User;
import com.approval.repository.UserRepository;
import com.approval.service.UserService;
import com.approval.utils.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserRepository, User> implements UserService {

    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public UserServiceImpl(JwtUtil jwtUtil, AuthenticationManager authenticationManager) {
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
    }

    @Override
    public Result<Map<String, Object>> login(String username, String password) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password)
            );
            
            SecurityContextHolder.getContext().setAuthentication(authentication);
            
            User user = findByUsername(username);
            if (user == null) {
                return Result.error("用户不存在");
            }
            
            String token = jwtUtil.generateToken(user.getId(), user.getUsername());
            
            Map<String, Object> result = new HashMap<>();
            result.put("token", token);
            result.put("tokenType", "Bearer");
            
            return Result.success("登录成功", result);
        } catch (Exception e) {
            log.error("登录失败: {}", e.getMessage());
            return Result.error("用户名或密码错误");
        }
    }

    @Override
    public Result<Map<String, Object>> getUserInfo(Long userId) {
        User user = getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        Map<String, Object> result = new HashMap<>();
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("name", user.getName());
        userInfo.put("avatar", user.getAvatar());
        userInfo.put("email", user.getEmail());
        userInfo.put("phone", user.getPhone());
        userInfo.put("departmentId", user.getDepartmentId());
        
        result.put("userInfo", userInfo);
        result.put("roles", new String[]{"user"});
        result.put("permissions", new String[]{});
        
        return Result.success(result);
    }

    @Override
    public Result<Boolean> logout() {
        SecurityContextHolder.clearContext();
        return Result.success(true);
    }

    @Override
    public Result<Boolean> updatePassword(Long userId, String oldPassword, String newPassword) {
        User user = getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        if (!BCrypt.checkpw(oldPassword, user.getPassword())) {
            return Result.error("原密码错误");
        }
        
        user.setPassword(BCrypt.hashpw(newPassword));
        updateById(user);
        
        return Result.success("密码修改成功", true);
    }

    @Override
    public Result<Page<User>> getUserPage(int page, int size, String username, String name, Integer status) {
        Page<User> pageParam = new Page<>(page, size);
        
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(username), User::getUsername, username)
               .like(StringUtils.hasText(name), User::getName, name)
               .eq(status != null, User::getStatus, status)
               .orderByDesc(User::getCreateTime);
        
        Page<User> result = page(pageParam, wrapper);
        return Result.success(result);
    }

    @Override
    public Result<User> createUser(User user) {
        User existUser = findByUsername(user.getUsername());
        if (existUser != null) {
            return Result.error("用户名已存在");
        }
        
        user.setPassword(BCrypt.hashpw(user.getPassword()));
        user.setStatus(1);
        save(user);
        
        return Result.success("创建成功", user);
    }

    @Override
    public Result<User> updateUser(User user) {
        User existUser = getById(user.getId());
        if (existUser == null) {
            return Result.error("用户不存在");
        }
        
        if (StringUtils.hasText(user.getPassword())) {
            user.setPassword(BCrypt.hashpw(user.getPassword()));
        }
        
        updateById(user);
        return Result.success("更新成功", user);
    }

    @Override
    public Result<Boolean> deleteUser(Long id) {
        User user = getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        removeById(id);
        return Result.success("删除成功", true);
    }

    @Override
    public Result<User> getUserById(Long id) {
        User user = getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    @Override
    public User findByUsername(String username) {
        return baseMapper.findByUsername(username);
    }
}
