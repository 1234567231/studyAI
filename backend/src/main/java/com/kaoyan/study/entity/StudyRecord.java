package com.kaoyan.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;

/** study_record */
@Data
@TableName("study_record")
public class StudyRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private Long knowledgePointId;
    private Long subjectId;
    private LocalDate studyDate;
    private Integer durationMinutes;
    private String content;
    private Integer selfRating;
    private String completionStatus;
    private LocalDateTime createdAt;
}
