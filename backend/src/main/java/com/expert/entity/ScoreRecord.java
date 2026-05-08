package com.expert.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("score_record")
public class ScoreRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private Long scoreItemId;

    private Long expertId;

    private BigDecimal score;

    private String comment;

    private String status;

    private LocalDateTime submitTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String scoreItemName;

    @TableField(exist = false)
    private String expertName;

    @TableField(exist = false)
    private BigDecimal maxScore;
}
