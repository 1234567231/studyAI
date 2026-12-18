package com.kaoyan.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** question */
@Data
@TableName("question")
public class Question {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long subjectId;
    private Long chapterId;
    private Long knowledgePointId;
    private String type;
    private String source;
    private String sourceDetail;
    private String content;
    private String options;
    private String answer;
    private String analysis;
    private Integer difficulty;
    private Integer verified;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
