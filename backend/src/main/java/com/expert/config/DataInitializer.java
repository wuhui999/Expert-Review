package com.expert.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.expert.entity.SysUser;
import com.expert.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        int maxRetries = 10;
        for (int i = 1; i <= maxRetries; i++) {
            try {
                logger.info("开始初始化用户密码... (尝试 {}/{})", i, maxRetries);
                initPasswords();
                return;
            } catch (Exception e) {
                logger.warn("数据库连接失败 (尝试 {}/{}): {}", i, maxRetries, e.getMessage());
                if (i == maxRetries) {
                    logger.error("数据库连接重试已耗尽，密码初始化失败");
                    return;
                }
                try { Thread.sleep(3000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
            }
        }
    }

    private void initPasswords() {
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<>());
        for (SysUser user : users) {
            if (user.getPassword().contains("placeholder") ||
                    !user.getPassword().startsWith("$2a$")) {
                String defaultPassword = "123456";
                user.setPassword(passwordEncoder.encode(defaultPassword));
                userMapper.updateById(user);
                logger.info("用户密码已初始化: username={}", user.getUsername());
            } else {
                if (!passwordEncoder.matches("123456", user.getPassword())) {
                    user.setPassword(passwordEncoder.encode("123456"));
                    userMapper.updateById(user);
                    logger.info("用户密码已修复: username={}", user.getUsername());
                }
            }
        }
        logger.info("用户密码初始化完成，所有用户默认密码: 123456");
    }
}
