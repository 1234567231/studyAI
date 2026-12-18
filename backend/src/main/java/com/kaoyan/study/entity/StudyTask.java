package com.kaoyan.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;

/** study_task */
@Data
@TableName("study_task")
public class StudyTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long subjectId;
    private Long chapterId;
    private Long knowledgePointId;
    private String title;
    private LocalDate planDate;
    private Integer plannedMinutes;
    private Integer actualMinutes;
    private String status;
    private String source;
    private String aiReason;
    private Integer confirmedByUser;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
