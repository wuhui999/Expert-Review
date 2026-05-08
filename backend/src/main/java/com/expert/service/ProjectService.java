package com.expert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.expert.common.PageResult;
import com.expert.dto.ProjectRequest;
import com.expert.dto.ScoreItemRequest;
import com.expert.entity.*;
import com.expert.exception.BusinessException;
import com.expert.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    private static final Logger logger = LoggerFactory.getLogger(ProjectService.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ReviewProjectMapper projectMapper;
    private final ScoreItemMapper scoreItemMapper;
    private final ProjectExpertMapper projectExpertMapper;
    private final ScoreRecordMapper scoreRecordMapper;
    private final SysUserMapper userMapper;
    private final SysNotificationMapper notificationMapper;

    public ProjectService(ReviewProjectMapper projectMapper, ScoreItemMapper scoreItemMapper,
                          ProjectExpertMapper projectExpertMapper, ScoreRecordMapper scoreRecordMapper,
                          SysUserMapper userMapper, SysNotificationMapper notificationMapper) {
        this.projectMapper = projectMapper;
        this.scoreItemMapper = scoreItemMapper;
        this.projectExpertMapper = projectExpertMapper;
        this.scoreRecordMapper = scoreRecordMapper;
        this.userMapper = userMapper;
        this.notificationMapper = notificationMapper;
    }

    public PageResult<Map<String, Object>> listProjects(int page, int size, String keyword,
                                                         String status, Long userId, String role) {
        Page<ReviewProject> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<ReviewProject> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(ReviewProject::getIsTemplate, 0);

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(ReviewProject::getName, keyword)
                    .or().like(ReviewProject::getDescription, keyword));
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(ReviewProject::getStatus, status);
        }

        if ("EXPERT".equals(role)) {
            List<Long> projectIds = projectExpertMapper.selectList(
                    new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getExpertId, userId))
                    .stream().map(ProjectExpert::getProjectId).collect(Collectors.toList());
            if (projectIds.isEmpty()) {
                return new PageResult<>(Collections.emptyList(), 0, page, size);
            }
            wrapper.in(ReviewProject::getId, projectIds);
        }

        wrapper.orderByDesc(ReviewProject::getCreateTime);

        Page<ReviewProject> result = projectMapper.selectPage(pageObj, wrapper);
        List<Map<String, Object>> records = result.getRecords().stream()
                .map(this::buildProjectInfo)
                .collect(Collectors.toList());

        return new PageResult<>(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public Map<String, Object> getProjectById(Long id) {
        ReviewProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException("项目不存在");
        }
        Map<String, Object> info = buildProjectInfo(project);

        List<ScoreItem> scoreItems = scoreItemMapper.selectList(
                new LambdaQueryWrapper<ScoreItem>()
                        .eq(ScoreItem::getProjectId, id)
                        .orderByAsc(ScoreItem::getSortOrder));
        info.put("scoreItems", scoreItems);

        List<ProjectExpert> experts = projectExpertMapper.selectList(
                new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getProjectId, id));
        List<Map<String, Object>> expertInfos = experts.stream().map(pe -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", pe.getId());
            m.put("expertId", pe.getExpertId());
            m.put("status", pe.getStatus());
            m.put("assignTime", pe.getAssignTime());
            m.put("completeTime", pe.getCompleteTime());
            SysUser user = userMapper.selectById(pe.getExpertId());
            if (user != null) {
                m.put("expertName", user.getRealName());
                m.put("username", user.getUsername());
            }
            return m;
        }).collect(Collectors.toList());
        info.put("experts", expertInfos);

        return info;
    }

    @Transactional
    public Map<String, Object> createProject(ProjectRequest request, Long userId) {
        ReviewProject project = new ReviewProject();
        project.setName(request.getName());
        project.setDescription(request.getDescription());
        project.setStatus(request.getStatus() != null ? request.getStatus() : "DRAFT");
        project.setCreateUserId(userId);
        project.setTotalScore(request.getTotalScore() != null ? request.getTotalScore() : new BigDecimal("100"));
        project.setIsTemplate(request.getIsTemplate() != null ? request.getIsTemplate() : 0);
        project.setTemplateName(request.getTemplateName() != null ? request.getTemplateName() : "");

        if (StringUtils.hasText(request.getStartTime())) {
            project.setStartTime(LocalDateTime.parse(request.getStartTime(), FORMATTER));
        }
        if (StringUtils.hasText(request.getEndTime())) {
            project.setEndTime(LocalDateTime.parse(request.getEndTime(), FORMATTER));
        }

        projectMapper.insert(project);
        logger.info("项目创建成功: projectId={}, name={}", project.getId(), project.getName());

        if (request.getScoreItems() != null) {
            saveScoreItems(project.getId(), request.getScoreItems());
        }

        if (request.getExpertIds() != null) {
            assignExperts(project.getId(), request.getExpertIds(), project.getName());
        }

        return getProjectById(project.getId());
    }

    @Transactional
    public Map<String, Object> updateProject(Long id, ProjectRequest request, Long userId) {
        ReviewProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException("项目不存在");
        }

        project.setName(request.getName());
        if (request.getDescription() != null) project.setDescription(request.getDescription());
        if (request.getStatus() != null) project.setStatus(request.getStatus());
        if (request.getTotalScore() != null) project.setTotalScore(request.getTotalScore());
        if (request.getIsTemplate() != null) project.setIsTemplate(request.getIsTemplate());
        if (request.getTemplateName() != null) project.setTemplateName(request.getTemplateName());

        if (StringUtils.hasText(request.getStartTime())) {
            project.setStartTime(LocalDateTime.parse(request.getStartTime(), FORMATTER));
        }
        if (StringUtils.hasText(request.getEndTime())) {
            project.setEndTime(LocalDateTime.parse(request.getEndTime(), FORMATTER));
        }

        projectMapper.updateById(project);
        logger.info("项目更新成功: projectId={}", id);

        if (request.getScoreItems() != null) {
            scoreItemMapper.delete(new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, id));
            saveScoreItems(id, request.getScoreItems());
        }

        if ("ACTIVE".equals(project.getStatus())) {
            Long itemCount = scoreItemMapper.selectCount(
                    new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, id));
            if (itemCount == 0) {
                throw new BusinessException("项目没有评分项，无法设为进行中。请先添加评分项。");
            }
        }

        if (request.getExpertIds() != null) {
            projectExpertMapper.delete(new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getProjectId, id));
            assignExperts(id, request.getExpertIds(), project.getName());
        }

        return getProjectById(id);
    }

    @Transactional
    public void deleteProject(Long id) {
        ReviewProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException("项目不存在");
        }

        Long scoreCount = scoreRecordMapper.selectCount(
                new LambdaQueryWrapper<ScoreRecord>()
                        .eq(ScoreRecord::getProjectId, id)
                        .ne(ScoreRecord::getStatus, "DRAFT"));
        if (scoreCount > 0) {
            throw new BusinessException("该项目已有提交的评分记录，无法删除");
        }

        scoreRecordMapper.delete(new LambdaQueryWrapper<ScoreRecord>().eq(ScoreRecord::getProjectId, id));
        projectExpertMapper.delete(new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getProjectId, id));
        scoreItemMapper.delete(new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, id));
        projectMapper.deleteById(id);
        logger.info("项目删除成功: projectId={}", id);
    }

    @Transactional
    public void batchUpdateStatus(List<Long> ids, String status) {
        for (Long id : ids) {
            ReviewProject project = projectMapper.selectById(id);
            if (project != null) {
                if ("ACTIVE".equals(status)) {
                    Long itemCount = scoreItemMapper.selectCount(
                            new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, id));
                    if (itemCount == 0) {
                        throw new BusinessException("项目\"" + project.getName() + "\"没有评分项，无法启动。请先添加评分项。");
                    }
                }
                project.setStatus(status);
                projectMapper.updateById(project);
            }
        }
        logger.info("批量更新项目状态: ids={}, status={}", ids, status);
    }

    @Transactional
    public void batchDelete(List<Long> ids) {
        for (Long id : ids) {
            try {
                deleteProject(id);
            } catch (BusinessException e) {
                throw new BusinessException("项目ID=" + id + ": " + e.getMessage());
            }
        }
    }

    public void archiveProject(Long id) {
        ReviewProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException("项目不存在");
        }
        project.setStatus("ARCHIVED");
        projectMapper.updateById(project);
        logger.info("项目已归档: projectId={}", id);
    }

    @Transactional
    public Map<String, Object> createFromTemplate(Long templateId, String name, Long userId) {
        ReviewProject template = projectMapper.selectById(templateId);
        if (template == null || template.getIsTemplate() != 1) {
            throw new BusinessException("模板不存在");
        }

        ReviewProject project = new ReviewProject();
        project.setName(name);
        project.setDescription(template.getDescription());
        project.setStatus("DRAFT");
        project.setCreateUserId(userId);
        project.setTotalScore(template.getTotalScore());
        project.setIsTemplate(0);
        projectMapper.insert(project);

        List<ScoreItem> templateItems = scoreItemMapper.selectList(
                new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, templateId));
        for (ScoreItem item : templateItems) {
            ScoreItem newItem = new ScoreItem();
            newItem.setProjectId(project.getId());
            newItem.setName(item.getName());
            newItem.setDescription(item.getDescription());
            newItem.setMaxScore(item.getMaxScore());
            newItem.setWeight(item.getWeight());
            newItem.setSortOrder(item.getSortOrder());
            scoreItemMapper.insert(newItem);
        }

        logger.info("从模板创建项目: templateId={}, projectId={}", templateId, project.getId());
        return getProjectById(project.getId());
    }

    public List<Map<String, Object>> getTemplates() {
        List<ReviewProject> templates = projectMapper.selectList(
                new LambdaQueryWrapper<ReviewProject>()
                        .eq(ReviewProject::getIsTemplate, 1)
                        .orderByDesc(ReviewProject::getCreateTime));
        return templates.stream().map(t -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", t.getId());
            m.put("name", t.getTemplateName());
            m.put("description", t.getDescription());
            m.put("totalScore", t.getTotalScore());
            List<ScoreItem> items = scoreItemMapper.selectList(
                    new LambdaQueryWrapper<ScoreItem>()
                            .eq(ScoreItem::getProjectId, t.getId())
                            .orderByAsc(ScoreItem::getSortOrder));
            m.put("scoreItems", items);
            return m;
        }).collect(Collectors.toList());
    }

    private void saveScoreItems(Long projectId, List<ScoreItemRequest> items) {
        int order = 1;
        for (ScoreItemRequest item : items) {
            ScoreItem scoreItem = new ScoreItem();
            scoreItem.setProjectId(projectId);
            scoreItem.setName(item.getName());
            scoreItem.setDescription(item.getDescription() != null ? item.getDescription() : "");
            scoreItem.setMaxScore(item.getMaxScore() != null ? item.getMaxScore() : new BigDecimal("10"));
            scoreItem.setWeight(item.getWeight() != null ? item.getWeight() : new BigDecimal("1"));
            scoreItem.setSortOrder(item.getSortOrder() != null ? item.getSortOrder() : order++);
            scoreItemMapper.insert(scoreItem);
        }
    }

    private void assignExperts(Long projectId, List<Long> expertIds, String projectName) {
        for (Long expertId : expertIds) {
            SysUser expert = userMapper.selectById(expertId);
            if (expert == null || (!"EXPERT".equals(expert.getRole()) && !"ADMIN".equals(expert.getRole()))) {
                continue;
            }
            ProjectExpert pe = new ProjectExpert();
            pe.setProjectId(projectId);
            pe.setExpertId(expertId);
            pe.setStatus("PENDING");
            projectExpertMapper.insert(pe);

            SysNotification notification = new SysNotification();
            notification.setUserId(expertId);
            notification.setTitle("新评审任务");
            notification.setContent("您已被分配到项目\"" + projectName + "\"，请及时完成评审。");
            notification.setType("INFO");
            notification.setIsRead(0);
            notificationMapper.insert(notification);
        }
    }

    private Map<String, Object> buildProjectInfo(ReviewProject project) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", project.getId());
        info.put("name", project.getName());
        info.put("description", project.getDescription());
        info.put("status", project.getStatus());
        info.put("startTime", project.getStartTime());
        info.put("endTime", project.getEndTime());
        info.put("createUserId", project.getCreateUserId());
        info.put("totalScore", project.getTotalScore());
        info.put("isTemplate", project.getIsTemplate());
        info.put("templateName", project.getTemplateName());
        info.put("createTime", project.getCreateTime());
        info.put("updateTime", project.getUpdateTime());

        if (project.getCreateUserId() != null) {
            SysUser creator = userMapper.selectById(project.getCreateUserId());
            info.put("createUserName", creator != null ? creator.getRealName() : "");
        }

        Long expertCount = projectExpertMapper.selectCount(
                new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getProjectId, project.getId()));
        Long completedCount = projectExpertMapper.selectCount(
                new LambdaQueryWrapper<ProjectExpert>()
                        .eq(ProjectExpert::getProjectId, project.getId())
                        .eq(ProjectExpert::getStatus, "COMPLETED"));
        info.put("expertCount", expertCount);
        info.put("completedCount", completedCount);

        return info;
    }
}
