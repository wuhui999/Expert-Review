package com.expert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.expert.entity.*;
import com.expert.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatisticsService {

    private static final Logger logger = LoggerFactory.getLogger(StatisticsService.class);

    private final ReviewProjectMapper projectMapper;
    private final ScoreItemMapper scoreItemMapper;
    private final ScoreRecordMapper scoreRecordMapper;
    private final ProjectExpertMapper projectExpertMapper;
    private final SysUserMapper userMapper;

    public StatisticsService(ReviewProjectMapper projectMapper, ScoreItemMapper scoreItemMapper,
                             ScoreRecordMapper scoreRecordMapper, ProjectExpertMapper projectExpertMapper,
                             SysUserMapper userMapper) {
        this.projectMapper = projectMapper;
        this.scoreItemMapper = scoreItemMapper;
        this.scoreRecordMapper = scoreRecordMapper;
        this.projectExpertMapper = projectExpertMapper;
        this.userMapper = userMapper;
    }

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalProjects = projectMapper.selectCount(
                new LambdaQueryWrapper<ReviewProject>().eq(ReviewProject::getIsTemplate, 0));
        long activeProjects = projectMapper.selectCount(
                new LambdaQueryWrapper<ReviewProject>()
                        .eq(ReviewProject::getIsTemplate, 0)
                        .eq(ReviewProject::getStatus, "ACTIVE"));
        long completedProjects = projectMapper.selectCount(
                new LambdaQueryWrapper<ReviewProject>()
                        .eq(ReviewProject::getIsTemplate, 0)
                        .eq(ReviewProject::getStatus, "COMPLETED"));
        long totalExperts = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "EXPERT"));
        long totalUsers = userMapper.selectCount(null);
        long pendingReviews = projectExpertMapper.selectCount(
                new LambdaQueryWrapper<ProjectExpert>().ne(ProjectExpert::getStatus, "COMPLETED"));

        stats.put("totalProjects", totalProjects);
        stats.put("activeProjects", activeProjects);
        stats.put("completedProjects", completedProjects);
        stats.put("totalExperts", totalExperts);
        stats.put("totalUsers", totalUsers);
        stats.put("pendingReviews", pendingReviews);

        return stats;
    }

    public Map<String, Object> getProjectStatistics(Long projectId) {
        Map<String, Object> stats = new HashMap<>();

        ReviewProject project = projectMapper.selectById(projectId);
        if (project == null) {
            return stats;
        }
        stats.put("projectName", project.getName());
        stats.put("projectStatus", project.getStatus());

        List<ScoreItem> items = scoreItemMapper.selectList(
                new LambdaQueryWrapper<ScoreItem>()
                        .eq(ScoreItem::getProjectId, projectId)
                        .orderByAsc(ScoreItem::getSortOrder));

        List<ScoreRecord> records = scoreRecordMapper.selectList(
                new LambdaQueryWrapper<ScoreRecord>()
                        .eq(ScoreRecord::getProjectId, projectId)
                        .in(ScoreRecord::getStatus, "SUBMITTED", "APPROVED"));

        List<Map<String, Object>> itemStats = new ArrayList<>();
        for (ScoreItem item : items) {
            Map<String, Object> itemStat = new HashMap<>();
            itemStat.put("name", item.getName());
            itemStat.put("maxScore", item.getMaxScore());

            List<BigDecimal> scores = records.stream()
                    .filter(r -> r.getScoreItemId().equals(item.getId()) && r.getScore() != null)
                    .map(ScoreRecord::getScore)
                    .collect(Collectors.toList());

            if (!scores.isEmpty()) {
                BigDecimal sum = scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal avg = sum.divide(new BigDecimal(scores.size()), 2, RoundingMode.HALF_UP);
                BigDecimal max = scores.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                BigDecimal min = scores.stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

                itemStat.put("avgScore", avg);
                itemStat.put("maxScoreValue", max);
                itemStat.put("minScore", min);
                itemStat.put("count", scores.size());
            } else {
                itemStat.put("avgScore", BigDecimal.ZERO);
                itemStat.put("maxScoreValue", BigDecimal.ZERO);
                itemStat.put("minScore", BigDecimal.ZERO);
                itemStat.put("count", 0);
            }
            itemStats.add(itemStat);
        }
        stats.put("itemStats", itemStats);

        List<ProjectExpert> experts = projectExpertMapper.selectList(
                new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getProjectId, projectId));
        List<Map<String, Object>> expertStats = new ArrayList<>();
        for (ProjectExpert pe : experts) {
            Map<String, Object> expertStat = new HashMap<>();
            SysUser user = userMapper.selectById(pe.getExpertId());
            expertStat.put("expertName", user != null ? user.getRealName() : "未知");
            expertStat.put("status", pe.getStatus());

            BigDecimal totalScore = records.stream()
                    .filter(r -> r.getExpertId().equals(pe.getExpertId()) && r.getScore() != null)
                    .map(ScoreRecord::getScore)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            expertStat.put("totalScore", totalScore);
            expertStats.add(expertStat);
        }
        stats.put("expertStats", expertStats);

        long totalExperts = experts.size();
        long completed = experts.stream().filter(e -> "COMPLETED".equals(e.getStatus())).count();
        stats.put("totalExperts", totalExperts);
        stats.put("completedExperts", completed);
        stats.put("progressRate", totalExperts > 0 ? (completed * 100 / totalExperts) : 0);

        return stats;
    }

    public Map<String, Object> getOverallStatistics() {
        Map<String, Object> stats = new HashMap<>();

        List<ReviewProject> projects = projectMapper.selectList(
                new LambdaQueryWrapper<ReviewProject>().eq(ReviewProject::getIsTemplate, 0));

        Map<String, Long> statusCount = projects.stream()
                .collect(Collectors.groupingBy(ReviewProject::getStatus, Collectors.counting()));
        stats.put("projectStatusDistribution", statusCount);

        List<Map<String, Object>> projectScores = new ArrayList<>();
        for (ReviewProject project : projects) {
            if ("COMPLETED".equals(project.getStatus()) || "ACTIVE".equals(project.getStatus())) {
                List<ScoreRecord> records = scoreRecordMapper.selectList(
                        new LambdaQueryWrapper<ScoreRecord>()
                                .eq(ScoreRecord::getProjectId, project.getId())
                                .in(ScoreRecord::getStatus, "SUBMITTED", "APPROVED"));

                if (!records.isEmpty()) {
                    Map<String, Object> ps = new HashMap<>();
                    ps.put("projectName", project.getName());
                    ps.put("projectId", project.getId());

                    BigDecimal totalAvg = BigDecimal.ZERO;
                    List<ScoreItem> items = scoreItemMapper.selectList(
                            new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, project.getId()));

                    Set<Long> expertIds = records.stream()
                            .map(ScoreRecord::getExpertId)
                            .collect(Collectors.toSet());

                    if (!expertIds.isEmpty()) {
                        for (Long expertId : expertIds) {
                            BigDecimal expertTotal = records.stream()
                                    .filter(r -> r.getExpertId().equals(expertId) && r.getScore() != null)
                                    .map(ScoreRecord::getScore)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                            totalAvg = totalAvg.add(expertTotal);
                        }
                        totalAvg = totalAvg.divide(new BigDecimal(expertIds.size()), 2, RoundingMode.HALF_UP);
                    }

                    ps.put("avgTotalScore", totalAvg);
                    ps.put("expertCount", expertIds.size());
                    projectScores.add(ps);
                }
            }
        }
        stats.put("projectScores", projectScores);

        return stats;
    }

    public List<Map<String, Object>> getExpertWorkload() {
        List<SysUser> experts = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getRole, "EXPERT"));

        return experts.stream().map(expert -> {
            Map<String, Object> m = new HashMap<>();
            m.put("expertName", expert.getRealName());
            m.put("expertId", expert.getId());

            long total = projectExpertMapper.selectCount(
                    new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getExpertId, expert.getId()));
            long completed = projectExpertMapper.selectCount(
                    new LambdaQueryWrapper<ProjectExpert>()
                            .eq(ProjectExpert::getExpertId, expert.getId())
                            .eq(ProjectExpert::getStatus, "COMPLETED"));
            long pending = projectExpertMapper.selectCount(
                    new LambdaQueryWrapper<ProjectExpert>()
                            .eq(ProjectExpert::getExpertId, expert.getId())
                            .ne(ProjectExpert::getStatus, "COMPLETED"));

            m.put("totalProjects", total);
            m.put("completedProjects", completed);
            m.put("pendingProjects", pending);
            m.put("completionRate", total > 0 ? (completed * 100 / total) : 0);
            return m;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getScoringAlerts() {
        List<Map<String, Object>> alerts = new ArrayList<>();

        // 1. Overdue projects (ACTIVE with end_time in the past)
        List<ReviewProject> activeProjects = projectMapper.selectList(
                new LambdaQueryWrapper<ReviewProject>()
                        .eq(ReviewProject::getStatus, "ACTIVE")
                        .eq(ReviewProject::getIsTemplate, 0));
        for (ReviewProject p : activeProjects) {
            if (p.getEndTime() != null && p.getEndTime().isBefore(java.time.LocalDateTime.now())) {
                Map<String, Object> alert = new HashMap<>();
                alert.put("type", "OVERDUE");
                alert.put("level", "ERROR");
                alert.put("title", "项目已超期");
                alert.put("message", "项目\"" + p.getName() + "\"已超过截止时间，仍有未完成的评审。");
                alert.put("projectId", p.getId());
                alert.put("projectName", p.getName());
                alerts.add(alert);
            }

            // 2. Low completion rate projects
            long totalExperts = projectExpertMapper.selectCount(
                    new LambdaQueryWrapper<ProjectExpert>().eq(ProjectExpert::getProjectId, p.getId()));
            long completedExperts = projectExpertMapper.selectCount(
                    new LambdaQueryWrapper<ProjectExpert>()
                            .eq(ProjectExpert::getProjectId, p.getId())
                            .eq(ProjectExpert::getStatus, "COMPLETED"));
            long pendingExperts = projectExpertMapper.selectCount(
                    new LambdaQueryWrapper<ProjectExpert>()
                            .eq(ProjectExpert::getProjectId, p.getId())
                            .eq(ProjectExpert::getStatus, "PENDING"));

            if (totalExperts > 0 && pendingExperts == totalExperts) {
                Map<String, Object> alert = new HashMap<>();
                alert.put("type", "NO_PROGRESS");
                alert.put("level", "WARNING");
                alert.put("title", "评审无进展");
                alert.put("message", "项目\"" + p.getName() + "\"的所有专家(" + totalExperts + "人)均未开始评审。");
                alert.put("projectId", p.getId());
                alert.put("projectName", p.getName());
                alerts.add(alert);
            }
        }

        // 3. Rejected scores needing resubmission
        long rejectedCount = scoreRecordMapper.selectCount(
                new LambdaQueryWrapper<ScoreRecord>().eq(ScoreRecord::getStatus, "REJECTED"));
        if (rejectedCount > 0) {
            Map<String, Object> alert = new HashMap<>();
            alert.put("type", "REJECTED");
            alert.put("level", "WARNING");
            alert.put("title", "存在被驳回的评分");
            alert.put("message", "当前有 " + rejectedCount + " 条评分被驳回，等待专家重新提交。");
            alerts.add(alert);
        }

        // 4. Score deviation detection - same project, experts score difference > 30%
        for (ReviewProject p : activeProjects) {
            List<ScoreItem> items = scoreItemMapper.selectList(
                    new LambdaQueryWrapper<ScoreItem>().eq(ScoreItem::getProjectId, p.getId()));
            for (ScoreItem item : items) {
                List<ScoreRecord> records = scoreRecordMapper.selectList(
                        new LambdaQueryWrapper<ScoreRecord>()
                                .eq(ScoreRecord::getProjectId, p.getId())
                                .eq(ScoreRecord::getScoreItemId, item.getId())
                                .in(ScoreRecord::getStatus, "SUBMITTED", "APPROVED")
                                .isNotNull(ScoreRecord::getScore));
                if (records.size() >= 2) {
                    BigDecimal max = records.stream().map(ScoreRecord::getScore).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    BigDecimal min = records.stream().map(ScoreRecord::getScore).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    if (item.getMaxScore().compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal diffRate = max.subtract(min).divide(item.getMaxScore(), 2, RoundingMode.HALF_UP);
                        if (diffRate.compareTo(new BigDecimal("0.30")) > 0) {
                            Map<String, Object> alert = new HashMap<>();
                            alert.put("type", "SCORE_DEVIATION");
                            alert.put("level", "WARNING");
                            alert.put("title", "评分偏差较大");
                            alert.put("message", "项目\"" + p.getName() + "\"的评分项\"" + item.getName() + "\"中专家评分偏差超过30%（最高" + max + "分，最低" + min + "分）。");
                            alert.put("projectId", p.getId());
                            alert.put("projectName", p.getName());
                            alerts.add(alert);
                        }
                    }
                }
            }
        }

        return alerts;
    }
}
