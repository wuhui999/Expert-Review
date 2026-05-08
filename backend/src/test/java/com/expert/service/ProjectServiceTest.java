package com.expert.service;

import com.expert.dto.ProjectRequest;
import com.expert.dto.ScoreItemRequest;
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

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProjectServiceTest {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long adminId;
    private Long expertId;

    @BeforeEach
    void setUp() {
        SysUser admin = new SysUser();
        admin.setUsername("testadmin");
        admin.setPassword(passwordEncoder.encode("123456"));
        admin.setRealName("测试管理员");
        admin.setRole("ADMIN");
        admin.setStatus(1);
        admin.setEmail("");
        admin.setPhone("");
        admin.setAvatar("");
        userMapper.insert(admin);
        adminId = admin.getId();

        SysUser expert = new SysUser();
        expert.setUsername("testexpert");
        expert.setPassword(passwordEncoder.encode("123456"));
        expert.setRealName("测试专家");
        expert.setRole("EXPERT");
        expert.setStatus(1);
        expert.setEmail("");
        expert.setPhone("");
        expert.setAvatar("");
        userMapper.insert(expert);
        expertId = expert.getId();
    }

    @Test
    void testCreateProject() {
        ProjectRequest request = new ProjectRequest();
        request.setName("测试项目");
        request.setDescription("测试项目描述");
        request.setTotalScore(new BigDecimal("100"));

        Map<String, Object> result = projectService.createProject(request, adminId);

        assertNotNull(result);
        assertEquals("测试项目", result.get("name"));
        assertEquals("DRAFT", result.get("status"));
    }

    @Test
    void testCreateProjectWithScoreItems() {
        ScoreItemRequest item1 = new ScoreItemRequest();
        item1.setName("创新性");
        item1.setMaxScore(new BigDecimal("50"));

        ScoreItemRequest item2 = new ScoreItemRequest();
        item2.setName("可行性");
        item2.setMaxScore(new BigDecimal("50"));

        ProjectRequest request = new ProjectRequest();
        request.setName("带评分项的项目");
        request.setScoreItems(Arrays.asList(item1, item2));

        Map<String, Object> result = projectService.createProject(request, adminId);
        assertNotNull(result);
        List<?> scoreItems = (List<?>) result.get("scoreItems");
        assertEquals(2, scoreItems.size());
    }

    @Test
    void testCreateProjectWithExperts() {
        ProjectRequest request = new ProjectRequest();
        request.setName("分配专家的项目");
        request.setExpertIds(Arrays.asList(expertId));

        Map<String, Object> result = projectService.createProject(request, adminId);
        List<?> experts = (List<?>) result.get("experts");
        assertEquals(1, experts.size());
    }

    @Test
    void testDeleteProject() {
        ProjectRequest request = new ProjectRequest();
        request.setName("待删除项目");
        Map<String, Object> project = projectService.createProject(request, adminId);
        Long projectId = ((Number) project.get("id")).longValue();

        assertDoesNotThrow(() -> projectService.deleteProject(projectId));
    }

    @Test
    void testBatchUpdateStatusWithoutScoreItems() {
        ProjectRequest request = new ProjectRequest();
        request.setName("无评分项项目");
        Map<String, Object> project = projectService.createProject(request, adminId);
        Long projectId = ((Number) project.get("id")).longValue();

        assertThrows(BusinessException.class, () ->
            projectService.batchUpdateStatus(Arrays.asList(projectId), "ACTIVE"));
    }

    @Test
    void testBatchUpdateStatusWithScoreItems() {
        ScoreItemRequest item = new ScoreItemRequest();
        item.setName("评分项");
        item.setMaxScore(new BigDecimal("100"));

        ProjectRequest request = new ProjectRequest();
        request.setName("有评分项项目");
        request.setScoreItems(Arrays.asList(item));

        Map<String, Object> project = projectService.createProject(request, adminId);
        Long projectId = ((Number) project.get("id")).longValue();

        assertDoesNotThrow(() ->
            projectService.batchUpdateStatus(Arrays.asList(projectId), "ACTIVE"));
    }

    @Test
    void testArchiveProject() {
        ProjectRequest request = new ProjectRequest();
        request.setName("待归档项目");
        Map<String, Object> project = projectService.createProject(request, adminId);
        Long projectId = ((Number) project.get("id")).longValue();

        assertDoesNotThrow(() -> projectService.archiveProject(projectId));
        Map<String, Object> archived = projectService.getProjectById(projectId);
        assertEquals("ARCHIVED", archived.get("status"));
    }

    @Test
    void testListProjects() {
        ProjectRequest request = new ProjectRequest();
        request.setName("列表测试项目");
        projectService.createProject(request, adminId);

        var result = projectService.listProjects(1, 10, null, null, adminId, "ADMIN");
        assertNotNull(result);
        assertTrue(result.getTotal() > 0);
    }
}
