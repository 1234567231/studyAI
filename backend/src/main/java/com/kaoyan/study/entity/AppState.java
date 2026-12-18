package com.kaoyan.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/** app_state */
@Data
@TableName("app_state")
public class AppState {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String stateKey;
    private String payload;
    private LocalDateTime updatedAt;
}
