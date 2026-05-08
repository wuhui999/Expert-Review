package com.expert.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("review_project")
public class ReviewProject {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private String status;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Long createUserId;

    private Integer isTemplate;

    private String templateName;

    private BigDecimal totalScore;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String createUserName;

    @TableField(exist = false)
    private Integer expertCount;

    @TableField(exist = false)
    private Integer completedCount;
}
