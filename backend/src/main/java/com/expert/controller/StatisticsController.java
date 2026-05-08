package com.expert.controller;

import com.expert.common.Result;
import com.expert.service.StatisticsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> getDashboardStats() {
        return Result.success(statisticsService.getDashboardStats());
    }

    @GetMapping("/project/{projectId}")
    public Result<Map<String, Object>> getProjectStatistics(@PathVariable Long projectId) {
        return Result.success(statisticsService.getProjectStatistics(projectId));
    }

    @GetMapping("/overall")
    public Result<Map<String, Object>> getOverallStatistics() {
        return Result.success(statisticsService.getOverallStatistics());
    }

    @GetMapping("/expert-workload")
    public Result<List<Map<String, Object>>> getExpertWorkload() {
        return Result.success(statisticsService.getExpertWorkload());
    }

    @GetMapping("/scoring-alerts")
    public Result<List<Map<String, Object>>> getScoringAlerts() {
        return Result.success(statisticsService.getScoringAlerts());
    }
}
