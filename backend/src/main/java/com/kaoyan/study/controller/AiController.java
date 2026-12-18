package com.kaoyan.study.controller;

import com.kaoyan.study.common.R;
import com.kaoyan.study.service.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** AI 助手接口：状态、对话、历史。Key 全程只在服务端。 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final AiService aiService;

    @GetMapping("/status")
    public R<Map<String, Object>> status() {
        return R.ok(aiService.status());
    }

    /** body: {action, question, pointId} */
    @PostMapping("/chat")
    public R<Map<String, Object>> chat(@RequestBody Map<String, Object> body) {
        String action = body.get("action") == null ? "free" : String.valueOf(body.get("action"));
        String question = body.get("question") == null ? "" : String.valueOf(body.get("question"));
        String pointId = body.get("pointId") == null ? null : String.valueOf(body.get("pointId"));
        return R.ok(aiService.chat(action, question, pointId));
    }

    /** 阶段4：基于真实统计生成文字总结，body 直接是统计对象 */
    @PostMapping("/report-summary")
    public R<Map<String, Object>> reportSummary(@RequestBody Map<String, Object> body) {
        return R.ok(aiService.summarizeReport(body));
    }

    @GetMapping("/history")
    public R<List<Map<String, Object>>> history(@RequestParam(defaultValue = "40") int limit) {
        return R.ok(aiService.history(limit));
    }
}
