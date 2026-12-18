package com.kaoyan.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** wrong_question */
@Data
@TableName("wrong_question")
public class WrongQuestion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long questionId;
    private Long knowledgePointId;
    private Integer wrongCount;
    private String errorReason;
    private String note;
    private LocalDateTime lastWrongAt;
    private Integer isResolved;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
