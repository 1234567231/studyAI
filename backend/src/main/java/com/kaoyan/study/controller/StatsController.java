package com.kaoyan.study.controller;

import com.kaoyan.study.common.R;
import com.kaoyan.study.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 学习统计：数字全部由程序按真实记录计算 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {
    private final StatsService statsService;

    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(statsService.overview());
    }

    /** 阶段4：日/周/月报告，range=day|week|month */
    @GetMapping("/report")
    public R<Map<String, Object>> report(@RequestParam(defaultValue = "day") String range) {
        return R.ok(statsService.report(range));
    }
}
