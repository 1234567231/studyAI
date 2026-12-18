package com.kaoyan.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** ai_conversation */
@Data
@TableName("ai_conversation")
public class AiConversation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long subjectId;
    private Long knowledgePointId;
    private String context;
    private String role;
    private String content;
    private String quickAction;
    private LocalDateTime createdAt;
}
