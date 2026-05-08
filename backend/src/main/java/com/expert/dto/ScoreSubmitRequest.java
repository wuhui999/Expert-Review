package com.expert.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class ScoreSubmitRequest {

    @NotNull(message = "评分项ID不能为空")
    private Long scoreItemId;

    @NotNull(message = "评分不能为空")
    private BigDecimal score;

    private String comment;
}
