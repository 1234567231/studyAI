package com.kaoyan.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;

/** knowledge_point */
@Data
@TableName("knowledge_point")
public class KnowledgePoint {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long subjectId;
    private Long chapterId;
    private String name;
    private String content;
    private String relatedIds;
    private String source;
    private String studyStatus;
    private BigDecimal masteryScore;
    private Integer selfRating;
    private LocalDateTime firstStudiedAt;
    private LocalDateTime lastStudiedAt;
    private LocalDateTime lastReviewedAt;
    private LocalDate nextReviewDate;
    private Integer intervalDays;
    private BigDecimal easeFactor;
    private Integer reviewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
