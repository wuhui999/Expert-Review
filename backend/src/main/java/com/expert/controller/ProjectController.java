package com.expert.controller;

import com.expert.common.PageResult;
import com.expert.common.Result;
import com.expert.dto.ProjectRequest;
import com.expert.service.ProjectService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public Result<PageResult<Map<String, Object>>> listProjects(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst().orElse("ROLE_USER").replace("ROLE_", "");
        return Result.success(projectService.listProjects(page, size, keyword, status, userId, role));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getProjectById(@PathVariable Long id) {
        return Result.success(projectService.getProjectById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Map<String, Object>> createProject(@Valid @RequestBody ProjectRequest request,
                                                      Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success("项目创建成功", projectService.createProject(request, userId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Map<String, Object>> updateProject(@PathVariable Long id,
                                                      @Valid @RequestBody ProjectRequest request,
                                                      Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success("项目更新成功", projectService.updateProject(id, request, userId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return Result.success("项目删除成功", null);
    }

    @PostMapping("/batch-status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> batchUpdateStatus(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Integer> idInts = (List<Integer>) body.get("ids");
        List<Long> ids = idInts.stream().map(Integer::longValue).collect(java.util.stream.Collectors.toList());
        String status = (String) body.get("status");
        projectService.batchUpdateStatus(ids, status);
        return Result.success("批量操作成功", null);
    }

    @PostMapping("/batch-delete")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> batchDelete(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Integer> idInts = (List<Integer>) body.get("ids");
        List<Long> ids = idInts.stream().map(Integer::longValue).collect(java.util.stream.Collectors.toList());
        projectService.batchDelete(ids);
        return Result.success("批量删除成功", null);
    }

    @PutMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> archiveProject(@PathVariable Long id) {
        projectService.archiveProject(id);
        return Result.success("项目已归档", null);
    }

    @GetMapping("/templates")
    public Result<List<Map<String, Object>>> getTemplates() {
        return Result.success(projectService.getTemplates());
    }

    @PostMapping("/from-template")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Map<String, Object>> createFromTemplate(@RequestBody Map<String, Object> body,
                                                           Authentication auth) {
        Long templateId = Long.valueOf(body.get("templateId").toString());
        String name = (String) body.get("name");
        Long userId = (Long) auth.getPrincipal();
        return Result.success("从模板创建项目成功", projectService.createFromTemplate(templateId, name, userId));
    }
}
