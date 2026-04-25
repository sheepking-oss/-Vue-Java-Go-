package com.approval.controller;

import com.approval.dto.PageResult;
import com.approval.dto.Result;
import com.approval.entity.User;
import com.approval.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/list")
    public Result<PageResult<User>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status) {
        
        Result<Page<User>> result = userService.getUserPage(page, size, username, name, status);
        if (result.getCode() == 200) {
            Page<User> userPage = result.getData();
            PageResult<User> pageResult = new PageResult<>(
                userPage.getRecords(),
                userPage.getTotal(),
                userPage.getSize(),
                userPage.getCurrent()
            );
            return Result.success(pageResult);
        }
        return Result.error(result.getMessage());
    }

    @GetMapping("/{id}")
    public Result<User> getById(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    @PostMapping
    public Result<User> create(@RequestBody User user) {
        return userService.createUser(user);
    }

    @PutMapping
    public Result<User> update(@RequestBody User user) {
        return userService.updateUser(user);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return userService.deleteUser(id);
    }

    @PutMapping("/password")
    public Result<Boolean> updatePassword(
            @RequestBody Map<String, String> params,
            HttpServletRequest request) {
        
        Long userId = (Long) request.getAttribute("userId");
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        
        return userService.updatePassword(userId, oldPassword, newPassword);
    }

    @PutMapping("/profile")
    public Result<User> updateProfile(@RequestBody User user, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        user.setId(userId);
        user.setPassword(null);
        return userService.updateUser(user);
    }
}
