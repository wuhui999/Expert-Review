package com.expert.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("project_expert")
public class ProjectExpert {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private Long expertId;

    private String status;

    private LocalDateTime assignTime;

    private LocalDateTime completeTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String expertName;

    @TableField(exist = false)
    private String projectName;
}
