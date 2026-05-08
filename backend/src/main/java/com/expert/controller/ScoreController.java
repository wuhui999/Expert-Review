package com.expert.controller;

import com.expert.common.Result;
import com.expert.dto.ScoreSubmitRequest;
import com.expert.service.ScoreService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    private final ScoreService scoreService;

    public ScoreController(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    @GetMapping("/board/{projectId}")
    public Result<List<Map<String, Object>>> getScoreBoard(@PathVariable Long projectId,
                                                            Authentication auth) {
        Long expertId = (Long) auth.getPrincipal();
        return Result.success(scoreService.getScoreBoard(projectId, expertId));
    }

    @PostMapping("/save/{projectId}")
    @PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
    public Result<Void> saveScore(@PathVariable Long projectId,
                                   @Valid @RequestBody ScoreSubmitRequest request,
                                   Authentication auth) {
        Long expertId = (Long) auth.getPrincipal();
        scoreService.saveScore(projectId, expertId, request);
        return Result.success("评分保存成功", null);
    }

    @PostMapping("/submit/{projectId}")
    @PreAuthorize("hasAnyRole('EXPERT', 'ADMIN')")
    public Result<Void> submitScores(@PathVariable Long projectId, Authentication auth) {
        Long expertId = (Long) auth.getPrincipal();
        scoreService.submitScores(projectId, expertId);
        return Result.success("评分提交成功", null);
    }

    @GetMapping("/project/{projectId}")
    public Result<List<Map<String, Object>>> getProjectScores(@PathVariable Long projectId) {
        return Result.success(scoreService.getProjectScores(projectId));
    }

    @PutMapping("/{recordId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> approveScore(@PathVariable Long recordId, Authentication auth) {
        Long operatorId = (Long) auth.getPrincipal();
        scoreService.approveScore(recordId, operatorId);
        return Result.success("评分审核通过", null);
    }

    @PutMapping("/{recordId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> rejectScore(@PathVariable Long recordId,
                                     @RequestBody(required = false) Map<String, String> body,
                                     Authentication auth) {
        Long operatorId = (Long) auth.getPrincipal();
        String reason = body != null ? body.get("reason") : "";
        scoreService.rejectScore(recordId, reason, operatorId);
        return Result.success("评分已驳回", null);
    }

    @GetMapping("/history/{recordId}")
    public Result<List<Map<String, Object>>> getScoreHistory(@PathVariable Long recordId) {
        return Result.success(scoreService.getScoreHistory(recordId));
    }
}
