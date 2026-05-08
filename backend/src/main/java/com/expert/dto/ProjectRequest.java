package com.expert.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.List;

@Data
public class ProjectRequest {

    @NotBlank(message = "项目名称不能为空")
    private String name;

    private String description;

    private String status;

    private String startTime;

    private String endTime;

    private BigDecimal totalScore;

    private Integer isTemplate;

    private String templateName;

    private List<ScoreItemRequest> scoreItems;

    private List<Long> expertIds;
}
