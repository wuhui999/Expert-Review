package com.expert.controller;

import com.expert.common.PageResult;
import com.expert.common.Result;
import com.expert.dto.PasswordChangeRequest;
import com.expert.dto.UserUpdateRequest;
import com.expert.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<Map<String, Object>>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status) {
        return Result.success(userService.listUsers(page, size, keyword, role, status));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getUserById(@PathVariable Long id) {
        return Result.success(userService.getUserById(id));
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> getCurrentUser(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(userService.getCurrentUser(userId));
    }

    @PutMapping("/me")
    public Result<Void> updateProfile(Authentication auth, @RequestBody UserUpdateRequest request) {
        Long userId = (Long) auth.getPrincipal();
        userService.updateProfile(userId, request);
        return Result.success("个人信息更新成功", null);
    }

    @PutMapping("/me/password")
    public Result<Void> changePassword(Authentication auth, @Valid @RequestBody PasswordChangeRequest request) {
        Long userId = (Long) auth.getPrincipal();
        userService.changePassword(userId, request);
        return Result.success("密码修改成功", null);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody UserUpdateRequest request,
                                   Authentication auth) {
        Long currentUserId = (Long) auth.getPrincipal();
        userService.updateUser(id, request, currentUserId);
        return Result.success("用户信息更新成功", null);
    }

    @PutMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> resetPassword(@PathVariable Long id, Authentication auth) {
        Long currentUserId = (Long) auth.getPrincipal();
        userService.resetPassword(id, currentUserId);
        return Result.success("密码已重置为123456", null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteUser(@PathVariable Long id, Authentication auth) {
        Long currentUserId = (Long) auth.getPrincipal();
        userService.deleteUser(id, currentUserId);
        return Result.success("用户删除成功", null);
    }

    @GetMapping("/experts")
    public Result<List<Map<String, Object>>> getExpertList() {
        return Result.success(userService.getExpertList());
    }
}
