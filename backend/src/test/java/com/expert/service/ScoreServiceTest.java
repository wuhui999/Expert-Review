package com.expert.service;

import com.expert.dto.ScoreSubmitRequest;
import com.expert.entity.*;
import com.expert.exception.BusinessException;
import com.expert.mapper.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ScoreServiceTest {

    @Autowired
    private ScoreService scoreService;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private ReviewProjectMapper projectMapper;

    @Autowired
    private ScoreItemMapper scoreItemMapper;

    @Autowired
    private ProjectExpertMapper projectExpertMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long expertId;
    private Long adminId;
    private Long projectId;
    private Long scoreItemId;

    @BeforeEach
    void setUp() {
        SysUser admin = new SysUser();
        admin.setUsername("scoreadmin");
        admin.setPassword(passwordEncoder.encode("123456"));
        admin.setRealName("评分管理员");
        admin.setRole("ADMIN");
        admin.setStatus(1);
        admin.setEmail("");
        admin.setPhone("");
        admin.setAvatar("");
        userMapper.insert(admin);
        adminId = admin.getId();

        SysUser expert = new SysUser();
        expert.setUsername("scoreexpert");
        expert.setPassword(passwordEncoder.encode("123456"));
        expert.setRealName("评分专家");
        expert.setRole("EXPERT");
        expert.setStatus(1);
        expert.setEmail("");
        expert.setPhone("");
        expert.setAvatar("");
        userMapper.insert(expert);
        expertId = expert.getId();

        ReviewProject project = new ReviewProject();
        project.setName("评分测试项目");
        project.setStatus("ACTIVE");
        project.setCreateUserId(adminId);
        project.setTotalScore(new BigDecimal("100"));
        project.setIsTemplate(0);
        project.setTemplateName("");
        projectMapper.insert(project);
        projectId = project.getId();

        ScoreItem item = new ScoreItem();
        item.setProjectId(projectId);
        item.setName("测试评分项");
        item.setMaxScore(new BigDecimal("100"));
        item.setWeight(new BigDecimal("1"));
        item.setSortOrder(1);
        item.setDescription("");
        scoreItemMapper.insert(item);
        scoreItemId = item.getId();

        ProjectExpert pe = new ProjectExpert();
        pe.setProjectId(projectId);
        pe.setExpertId(expertId);
        pe.setStatus("PENDING");
        projectExpertMapper.insert(pe);
    }

    @Test
    void testGetScoreBoard() {
        List<Map<String, Object>> board = scoreService.getScoreBoard(projectId, expertId);
        assertNotNull(board);
        assertEquals(1, board.size());
        assertEquals("测试评分项", board.get(0).get("name"));
        assertEquals("DRAFT", board.get(0).get("status"));
    }

    @Test
    void testSaveScore() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        request.setScoreItemId(scoreItemId);
        request.setScore(new BigDecimal("85"));
        request.setComment("测试评语");

        assertDoesNotThrow(() -> scoreService.saveScore(projectId, expertId, request));

        List<Map<String, Object>> board = scoreService.getScoreBoard(projectId, expertId);
        assertEquals(new BigDecimal("85.00"), board.get(0).get("score"));
    }

    @Test
    void testSaveScoreExceedsMax() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        request.setScoreItemId(scoreItemId);
        request.setScore(new BigDecimal("150"));

        assertThrows(BusinessException.class, () ->
            scoreService.saveScore(projectId, expertId, request));
    }

    @Test
    void testSubmitScores() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        request.setScoreItemId(scoreItemId);
        request.setScore(new BigDecimal("90"));
        request.setComment("提交测试");
        scoreService.saveScore(projectId, expertId, request);

        assertDoesNotThrow(() -> scoreService.submitScores(projectId, expertId));

        List<Map<String, Object>> board = scoreService.getScoreBoard(projectId, expertId);
        assertEquals("SUBMITTED", board.get(0).get("status"));
    }

    @Test
    void testApproveScore() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        request.setScoreItemId(scoreItemId);
        request.setScore(new BigDecimal("88"));
        request.setComment("审核测试");
        scoreService.saveScore(projectId, expertId, request);
        scoreService.submitScores(projectId, expertId);

        List<Map<String, Object>> scores = scoreService.getProjectScores(projectId);
        Long recordId = ((Number) scores.get(0).get("id")).longValue();

        assertDoesNotThrow(() -> scoreService.approveScore(recordId, adminId));
    }

    @Test
    void testRejectScore() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        request.setScoreItemId(scoreItemId);
        request.setScore(new BigDecimal("30"));
        request.setComment("驳回测试");
        scoreService.saveScore(projectId, expertId, request);
        scoreService.submitScores(projectId, expertId);

        List<Map<String, Object>> scores = scoreService.getProjectScores(projectId);
        Long recordId = ((Number) scores.get(0).get("id")).longValue();

        assertDoesNotThrow(() -> scoreService.rejectScore(recordId, "评分过低，请重新评估", adminId));
    }

    @Test
    void testGetProjectScores() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        request.setScoreItemId(scoreItemId);
        request.setScore(new BigDecimal("75"));
        request.setComment("查询测试");
        scoreService.saveScore(projectId, expertId, request);

        List<Map<String, Object>> scores = scoreService.getProjectScores(projectId);
        assertNotNull(scores);
        assertEquals(1, scores.size());
    }

    @Test
    void testAdminCanScore() {
        ScoreSubmitRequest request = new ScoreSubmitRequest();
        request.setScoreItemId(scoreItemId);
        request.setScore(new BigDecimal("92"));
        request.setComment("管理员评分");

        assertDoesNotThrow(() -> scoreService.saveScore(projectId, adminId, request));
    }
}
