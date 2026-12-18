package com.kaoyan.study.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.kaoyan.study.common.R;
import com.kaoyan.study.service.ReviewScheduler;
import com.kaoyan.study.service.StateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 前端状态快照接口：阶段2前端对接主通道 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StateController {
    private final StateService stateService;
    private final ReviewScheduler reviewScheduler;

    /** 读取完整状态；null 表示首次使用，前端应回传本地种子 */
    @GetMapping("/state")
    public R<JsonNode> get() {
        return R.ok(stateService.load());
    }

    /** 覆盖保存完整状态 */
    @PostMapping("/state")
    public R<?> save(@RequestBody JsonNode payload) {
        stateService.save(payload);
        return R.ok(Map.of("saved", true));
    }

    /** 手动触发复习到期扫描（前端可调用，定时任务是同一逻辑） */
    @PostMapping("/review/generate")
    public R<?> generateReviews() {
        return R.ok(Map.of("created", reviewScheduler.generate()));
    }
}
