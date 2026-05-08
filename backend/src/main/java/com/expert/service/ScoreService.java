package com.expert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.expert.dto.ScoreSubmitRequest;
import com.expert.entity.*;
import com.expert.exception.BusinessException;
import com.expert.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ScoreService {

    private static final Logger logger = LoggerFactory.getLogger(ScoreService.class);

    private final ScoreRecordMapper scoreRecordMapper;
    private final ScoreItemMapper scoreItemMapper;
    private final ScoreHistoryMapper scoreHistoryMapper;
    private final ProjectExpertMapper projectExpertMapper;
    private final ReviewProjectMapper projectMapper;
    private final SysUserMapper userMapper;
    private final SysNotificationMapper notificationMapper;

    public ScoreService(ScoreRecordMapper scoreRecordMapper, ScoreItemMapper scoreItemMapper,
                        ScoreHistoryMapper scoreHistoryMapper, ProjectExpertMapper projectExpertMapper,
                        ReviewProjectMapper projectMapper, SysUserMapper userMapper,
                        SysNotificationMapper notificationMapper) {
        this.scoreRecordMapper = scoreRecordMapper;
        this.scoreItemMapper = scoreItemMapper;
        this.scoreHistoryMapper = scoreHistoryMapper;
        this.projectExpertMapper = projectExpertMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.notificationMapper = notificationMapper;
    }

    public List<Map<String, Object>> getScoreBoard(Long projectId, Long expertId) {
        List<ScoreItem> items = scoreItemMapper.selectList(
                new LambdaQueryWrapper<ScoreItem>()
                        .eq(ScoreItem::getProjectId, projectId)
                        .orderByAsc(ScoreItem::getSortOrder));

        return items.stream().map(item -> {
            Map<String, Object> m = new HashMap<>();
            m.put("scoreItemId", item.getId());
            m.put("name", item.getName());
            m.put("description", item.getDescription());
            m.put("maxScore", item.getMaxScore());
            m.put("weight", item.getWeight());

            ScoreRecord record = scoreRecordMapper.selectOne(
                    new LambdaQueryWrapper<ScoreRecord>()
                            .eq(ScoreRecord::getProjectId, projectId)
                            .eq(ScoreRecord::getScoreItemId, item.getId())
                            .eq(ScoreRecord::getExpertId, expertId));
            if (record != null) {
                m.put("recordId", record.getId());
                m.put("score", record.getScore());
                m.put("comment", record.getComment());
                m.put("status", record.getStatus());
                m.put("submitTime", record.getSubmitTime());
            } else {
                m.put("recordId", null);
                m.put("score", null);
                m.put("comment", "");
                m.put("status", "DRAFT");
                m.put("submitTime", null);
            }
            return m;
        }).collect(Collectors.toList());
    }

    @Transactional
    public void saveScore(Long projectId, Long expertId, ScoreSubmitRequest request) {
        ReviewProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException("项目不存在");
        }
        if (!"ACTIVE".equals(project.getStatus()) && !"COMPLETED".equals(project.getStatus())) {
            throw new BusinessException("项目当前状态不允许评分");
        }
        if ("COMPLETED".equals(project.getStatus())) {
            boolean hasRejected = scoreRecordMapper.selectCount(
                    new LambdaQueryWrapper<ScoreRecord>()
                            .eq(ScoreRecord::getProjectId, projectId)
                            .eq(ScoreRecord::getExpertId, expertId)
                            .eq(ScoreRecord::getStatus, "REJECTED")) > 0;
            if (!hasRejected) {
                throw new BusinessException("项目当前状态不允许评分");
            }
        }

        ScoreItem item = scoreItemMapper.selectById(request.getScoreItemId());
        if (item == null || !item.getProjectId().equals(projectId)) {
            throw new BusinessException("评分项不存在");
        }

        if (request.getScore().compareTo(BigDecimal.ZERO) < 0 ||
                request.getScore().compareTo(item.getMaxScore()) > 0) {
            throw new BusinessException("评分需在0到" + item.getMaxScore() + "之间");
        }

        ScoreRecord record = scoreRecordMapper.selectOne(
                new LambdaQueryWrapper<ScoreRecord>()
                        .eq(ScoreRecord::getProjectId, projectId)
                        .eq(ScoreRecord::getScoreItemId, request.getScoreItemId())
                        .eq(ScoreRecord::getExpertId, expertId));

        if (record == null) {
            record = new ScoreRecord();
            record.setProjectId(projectId);
            record.setScoreItemId(request.getScoreItemId());
            record.setExpertId(expertId);
            record.setScore(request.getScore());
            record.setComment(request.getComment() != null ? request.getComment() : "");
            record.setStatus("DRAFT");
            scoreRecordMapper.insert(record);
        } else {
            if ("APPROVED".equals(record.getStatus())) {
                throw new BusinessException("该评分已审核通过，无法修改");
            }
            saveHistory(record, request, expertId);
            record.setScore(request.getScore());
            record.setComment(request.getComment() != null ? request.getComment() : "");
            record.setStatus("DRAFT");
            scoreRecordMapper.updateById(record);
        }

        updateExpertProgress(projectId, expertId);
        logger.info("评分保存: projectId={}, scoreItemId={}, expertId={}", projectId, request.getScoreItemId(), expertId);
    }

    @Transactional
    public void submitScores(Long projectId, Long expertId) {
        List<ScoreItem> items = scoreItemMapper.selectList(
                new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, projectId));

        List<ScoreRecord> records = scoreRecordMapper.selectList(
                new LambdaQueryWrapper<ScoreRecord>()
                        .eq(ScoreRecord::getProjectId, projectId)
                        .eq(ScoreRecord::getExpertId, expertId));

        if (records.size() < items.size()) {
            throw new BusinessException("请完成所有评分项后再提交");
        }

        for (ScoreRecord record : records) {
            if (record.getScore() == null) {
                throw new BusinessException("存在未评分的评分项，请先完成评分");
            }
            if ("APPROVED".equals(record.getStatus())) {
                continue;
            }
            record.setStatus("SUBMITTED");
            record.setSubmitTime(LocalDateTime.now());
            scoreRecordMapper.updateById(record);
        }

        ProjectExpert pe = projectExpertMapper.selectOne(
                new LambdaQueryWrapper<ProjectExpert>()
                        .eq(ProjectExpert::getProjectId, projectId)
                        .eq(ProjectExpert::getExpertId, expertId));
        if (pe != null) {
            boolean allApprovedOrSubmitted = records.stream()
                    .allMatch(r -> "APPROVED".equals(r.getStatus()) || "SUBMITTED".equals(r.getStatus()));
            if (allApprovedOrSubmitted) {
                pe.setStatus("COMPLETED");
                pe.setCompleteTime(LocalDateTime.now());
            } else {
                pe.setStatus("IN_PROGRESS");
                pe.setCompleteTime(null);
            }
            projectExpertMapper.updateById(pe);
        }

        checkProjectCompletion(projectId);
        logger.info("评分提交: projectId={}, expertId={}, recordCount={}", projectId, expertId, records.size());
    }

    @Transactional
    public void approveScore(Long recordId, Long operatorId) {
        ScoreRecord record = scoreRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("评分记录不存在");
        }
        record.setStatus("APPROVED");
        scoreRecordMapper.updateById(record);

        SysNotification notification = new SysNotification();
        notification.setUserId(record.getExpertId());
        notification.setTitle("评分已通过");
        notification.setContent("您的评分已通过审核。");
        notification.setType("INFO");
        notification.setIsRead(0);
        notificationMapper.insert(notification);

        logger.info("评分审核通过: recordId={}, operator={}", recordId, operatorId);
    }

    @Transactional
    public void rejectScore(Long recordId, String reason, Long operatorId) {
        ScoreRecord record = scoreRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("评分记录不存在");
        }
        record.setStatus("REJECTED");
        scoreRecordMapper.updateById(record);

        ProjectExpert pe = projectExpertMapper.selectOne(
                new LambdaQueryWrapper<ProjectExpert>()
                        .eq(ProjectExpert::getProjectId, record.getProjectId())
                        .eq(ProjectExpert::getExpertId, record.getExpertId()));
        if (pe != null) {
            pe.setStatus("IN_PROGRESS");
            pe.setCompleteTime(null);
            projectExpertMapper.updateById(pe);
        }

        ReviewProject project = projectMapper.selectById(record.getProjectId());
        if (project != null && "COMPLETED".equals(project.getStatus())) {
            project.setStatus("ACTIVE");
            projectMapper.updateById(project);
        }

        SysNotification notification = new SysNotification();
        notification.setUserId(record.getExpertId());
        notification.setTitle("评分被驳回");
        notification.setContent("您的评分已被驳回，原因：" + (reason != null ? reason : "无") + "。请重新评分。");
        notification.setType("WARNING");
        notification.setIsRead(0);
        notificationMapper.insert(notification);

        logger.info("评分驳回: recordId={}, reason={}, operator={}", recordId, reason, operatorId);
    }

    public List<Map<String, Object>> getProjectScores(Long projectId) {
        List<ScoreRecord> records = scoreRecordMapper.selectList(
                new LambdaQueryWrapper<ScoreRecord>()
                        .eq(ScoreRecord::getProjectId, projectId)
                        .orderByAsc(ScoreRecord::getScoreItemId));

        return records.stream().map(r -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("projectId", r.getProjectId());
            m.put("scoreItemId", r.getScoreItemId());
            m.put("expertId", r.getExpertId());
            m.put("score", r.getScore());
            m.put("comment", r.getComment());
            m.put("status", r.getStatus());
            m.put("submitTime", r.getSubmitTime());

            ScoreItem item = scoreItemMapper.selectById(r.getScoreItemId());
            if (item != null) {
                m.put("scoreItemName", item.getName());
                m.put("maxScore", item.getMaxScore());
            }
            SysUser user = userMapper.selectById(r.getExpertId());
            if (user != null) {
                m.put("expertName", user.getRealName());
            }
            return m;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getScoreHistory(Long recordId) {
        List<ScoreHistory> histories = scoreHistoryMapper.selectList(
                new LambdaQueryWrapper<ScoreHistory>()
                        .eq(ScoreHistory::getScoreRecordId, recordId)
                        .orderByDesc(ScoreHistory::getCreateTime));

        return histories.stream().map(h -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", h.getId());
            m.put("oldScore", h.getOldScore());
            m.put("newScore", h.getNewScore());
            m.put("oldComment", h.getOldComment());
            m.put("newComment", h.getNewComment());
            m.put("changeReason", h.getChangeReason());
            m.put("createTime", h.getCreateTime());
            SysUser operator = userMapper.selectById(h.getOperatorId());
            m.put("operatorName", operator != null ? operator.getRealName() : "");
            return m;
        }).collect(Collectors.toList());
    }

    private void saveHistory(ScoreRecord record, ScoreSubmitRequest request, Long operatorId) {
        if (record.getScore() != null && !record.getScore().equals(request.getScore())) {
            ScoreHistory history = new ScoreHistory();
            history.setScoreRecordId(record.getId());
            history.setOldScore(record.getScore());
            history.setNewScore(request.getScore());
            history.setOldComment(record.getComment());
            history.setNewComment(request.getComment());
            history.setChangeReason("评分修改");
            history.setOperatorId(operatorId);
            scoreHistoryMapper.insert(history);
        }
    }

    private void updateExpertProgress(Long projectId, Long expertId) {
        ProjectExpert pe = projectExpertMapper.selectOne(
                new LambdaQueryWrapper<ProjectExpert>()
                        .eq(ProjectExpert::getProjectId, projectId)
                        .eq(ProjectExpert::getExpertId, expertId));
        if (pe == null) {
            pe = new ProjectExpert();
            pe.setProjectId(projectId);
            pe.setExpertId(expertId);
            pe.setStatus("IN_PROGRESS");
            projectExpertMapper.insert(pe);
        } else if ("PENDING".equals(pe.getStatus())) {
            pe.setStatus("IN_PROGRESS");
            projectExpertMapper.updateById(pe);
        }
    }

    private void checkProjectCompletion(Long projectId) {
        Long totalExperts = projectExpertMapper.selectCount(
                new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getProjectId, projectId));
        Long completedExperts = projectExpertMapper.selectCount(
                new LambdaQueryWrapper<ProjectExpert>()
                        .eq(ProjectExpert::getProjectId, projectId)
                        .eq(ProjectExpert::getStatus, "COMPLETED"));

        if (totalExperts > 0 && totalExperts.equals(completedExperts)) {
            ReviewProject project = projectMapper.selectById(projectId);
            if (project != null) {
                project.setStatus("COMPLETED");
                projectMapper.updateById(project);

                SysNotification notification = new SysNotification();
                notification.setUserId(project.getCreateUserId());
                notification.setTitle("评审已完成");
                notification.setContent("项目\"" + project.getName() + "\"的所有专家已完成评审。");
                notification.setType("INFO");
                notification.setIsRead(0);
                notificationMapper.insert(notification);

                logger.info("项目评审自动完成: projectId={}", projectId);
            }
        }
    }
}
