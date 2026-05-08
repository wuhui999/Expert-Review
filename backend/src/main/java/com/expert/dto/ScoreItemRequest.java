package com.expert.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;

@Data
public class ScoreItemRequest {

    private Long id;

    @NotBlank(message = "评分项名称不能为空")
    private String name;

    private String description;

    private BigDecimal maxScore;

    private BigDecimal weight;

    private Integer sortOrder;
}
