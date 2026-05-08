package com.expert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.expert.common.PageResult;
import com.expert.entity.SysNotification;
import com.expert.exception.BusinessException;
import com.expert.mapper.SysNotificationMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    private final SysNotificationMapper notificationMapper;

    public NotificationService(SysNotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    public PageResult<Map<String, Object>> listNotifications(Long userId, int page, int size) {
        Page<SysNotification> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<SysNotification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysNotification::getUserId, userId)
                .orderByDesc(SysNotification::getCreateTime);

        Page<SysNotification> result = notificationMapper.selectPage(pageObj, wrapper);
        List<Map<String, Object>> records = result.getRecords().stream()
                .map(this::buildNotificationInfo)
                .collect(Collectors.toList());

        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public long getUnreadCount(Long userId) {
        return notificationMapper.selectCount(
                new LambdaQueryWrapper<SysNotification>()
                        .eq(SysNotification::getUserId, userId)
                        .eq(SysNotification::getIsRead, 0));
    }

    public void markAsRead(Long id, Long userId) {
        SysNotification notification = notificationMapper.selectById(id);
        if (notification == null || !notification.getUserId().equals(userId)) {
            throw new BusinessException("通知不存在");
        }
        notification.setIsRead(1);
        notificationMapper.updateById(notification);
    }

    public void markAllAsRead(Long userId) {
        List<SysNotification> unread = notificationMapper.selectList(
                new LambdaQueryWrapper<SysNotification>()
                        .eq(SysNotification::getUserId, userId)
                        .eq(SysNotification::getIsRead, 0));
        for (SysNotification n : unread) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
        logger.info("用户全部通知已读: userId={}", userId);
    }

    private Map<String, Object> buildNotificationInfo(SysNotification notification) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", notification.getId());
        info.put("title", notification.getTitle());
        info.put("content", notification.getContent());
        info.put("type", notification.getType());
        info.put("isRead", notification.getIsRead());
        info.put("createTime", notification.getCreateTime());
        return info;
    }
}
