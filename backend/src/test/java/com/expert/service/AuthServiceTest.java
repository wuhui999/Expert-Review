package com.expert.service;

import com.expert.dto.LoginRequest;
import com.expert.dto.RegisterRequest;
import com.expert.entity.SysUser;
import com.expert.exception.BusinessException;
import com.expert.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        SysUser user = new SysUser();
        user.setUsername("testuser");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRealName("测试用户");
        user.setRole("USER");
        user.setStatus(1);
        user.setEmail("");
        user.setPhone("");
        user.setAvatar("");
        userMapper.insert(user);
    }

    @Test
    void testLoginSuccess() {
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("123456");
        Map<String, Object> result = authService.login(request);

        assertNotNull(result);
        assertNotNull(result.get("token"));
        assertNotNull(result.get("user"));
    }

    @Test
    void testLoginWrongPassword() {
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("wrongpass");

        assertThrows(BusinessException.class, () -> authService.login(request));
    }

    @Test
    void testLoginUserNotFound() {
        LoginRequest request = new LoginRequest();
        request.setUsername("nonexistent");
        request.setPassword("123456");

        assertThrows(BusinessException.class, () -> authService.login(request));
    }

    @Test
    void testRegisterSuccess() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("newuser");
        request.setPassword("123456");
        request.setRealName("新用户");

        Map<String, Object> result = authService.register(request);
        assertNotNull(result);
        assertNotNull(result.get("token"));
    }

    @Test
    void testRegisterDuplicateUsername() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser");
        request.setPassword("123456");

        assertThrows(BusinessException.class, () -> authService.register(request));
    }
}
