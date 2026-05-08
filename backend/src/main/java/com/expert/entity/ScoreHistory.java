package com.expert.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("score_history")
public class ScoreHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long scoreRecordId;

    private BigDecimal oldScore;

    private BigDecimal newScore;

    private String oldComment;

    private String newComment;

    private String changeReason;

    private Long operatorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String operatorName;
}
