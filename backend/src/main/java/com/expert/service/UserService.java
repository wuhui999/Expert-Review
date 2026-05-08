package com.expert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.expert.common.PageResult;
import com.expert.dto.PasswordChangeRequest;
import com.expert.dto.UserUpdateRequest;
import com.expert.entity.SysUser;
import com.expert.exception.BusinessException;
import com.expert.mapper.SysUserMapper;
import com.expert.mapper.ProjectExpertMapper;
import com.expert.mapper.ScoreRecordMapper;
import com.expert.entity.ProjectExpert;
import com.expert.entity.ScoreRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final SysUserMapper userMapper;
    private final ProjectExpertMapper projectExpertMapper;
    private final ScoreRecordMapper scoreRecordMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(SysUserMapper userMapper, ProjectExpertMapper projectExpertMapper,
                       ScoreRecordMapper scoreRecordMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.projectExpertMapper = projectExpertMapper;
        this.scoreRecordMapper = scoreRecordMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public PageResult<Map<String, Object>> listUsers(int page, int size, String keyword, String role, Integer status) {
        Page<SysUser> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getRealName, keyword)
                    .or().like(SysUser::getEmail, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(SysUser::getRole, role);
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getCreateTime);

        Page<SysUser> result = userMapper.selectPage(pageObj, wrapper);
        List<Map<String, Object>> records = result.getRecords().stream()
                .map(this::buildUserInfo)
                .collect(Collectors.toList());

        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public Map<String, Object> getUserById(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return buildUserInfo(user);
    }

    public Map<String, Object> getCurrentUser(Long userId) {
        return getUserById(userId);
    }

    public void updateUser(Long id, UserUpdateRequest request, Long currentUserId) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        validateEmailAndPhone(request.getEmail(), request.getPhone());

        if (request.getRole() != null && id.equals(currentUserId) && "ADMIN".equals(user.getRole())) {
            if (!"ADMIN".equals(request.getRole())) {
                throw new BusinessException("管理员不能修改自己的角色");
            }
        }

        if (request.getStatus() != null && request.getStatus() == 0 && id.equals(currentUserId)) {
            throw new BusinessException("不能禁用自己的账号");
        }

        if (request.getRealName() != null) user.setRealName(request.getRealName());
        if (request.getEmail() != null) user.setEmail(request.getEmail());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAvatar() != null) user.setAvatar(request.getAvatar());
        if (request.getRole() != null) user.setRole(request.getRole());
        if (request.getStatus() != null) user.setStatus(request.getStatus());

        userMapper.updateById(user);
        logger.info("用户信息更新: userId={}, operator={}", id, currentUserId);
    }

    public void updateProfile(Long userId, UserUpdateRequest request) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        validateEmailAndPhone(request.getEmail(), request.getPhone());

        if (request.getRealName() != null) user.setRealName(request.getRealName());
        if (request.getEmail() != null) user.setEmail(request.getEmail());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAvatar() != null) user.setAvatar(request.getAvatar());

        userMapper.updateById(user);
        logger.info("用户个人信息更新: userId={}", userId);
    }

    public void changePassword(Long userId, PasswordChangeRequest request) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码错误");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
        logger.info("用户密码修改成功: userId={}", userId);
    }

    public void resetPassword(Long id, Long currentUserId) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setPassword(passwordEncoder.encode("123456"));
        userMapper.updateById(user);
        logger.info("用户密码重置: userId={}, operator={}", id, currentUserId);
    }

    public void deleteUser(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw new BusinessException("不能删除自己的账号");
        }

        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        Long expertCount = projectExpertMapper.selectCount(
                new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getExpertId, id));
        Long scoreCount = scoreRecordMapper.selectCount(
                new LambdaQueryWrapper<ScoreRecord>().eq(ScoreRecord::getExpertId, id));

        if (expertCount > 0 || scoreCount > 0) {
            throw new BusinessException("该用户有关联的评审数据，无法删除");
        }

        userMapper.deleteById(id);
        logger.info("用户删除: userId={}, operator={}", id, currentUserId);
    }

    public List<Map<String, Object>> getExpertList() {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(SysUser::getRole, "EXPERT", "ADMIN")
                .eq(SysUser::getStatus, 1)
                .orderByAsc(SysUser::getRealName);

        return userMapper.selectList(wrapper).stream()
                .map(this::buildUserInfo)
                .collect(Collectors.toList());
    }

    private void validateEmailAndPhone(String email, String phone) {
        if (StringUtils.hasText(email) && !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }
        if (StringUtils.hasText(phone) && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("手机号格式不正确");
        }
    }

    private Map<String, Object> buildUserInfo(SysUser user) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("email", user.getEmail());
        info.put("phone", user.getPhone());
        info.put("avatar", user.getAvatar());
        info.put("role", user.getRole());
        info.put("status", user.getStatus());
        info.put("createTime", user.getCreateTime());
        info.put("updateTime", user.getUpdateTime());
        return info;
    }
}
