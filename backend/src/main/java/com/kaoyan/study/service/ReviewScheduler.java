package com.kaoyan.study.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kaoyan.study.entity.ReviewTask;
import com.kaoyan.study.mapper.ReviewTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 复习调度：每天 21:00 扫描到期知识点，自动生成复习任务（幂等）。
 * 主写入前端状态快照（前端立即可见），并同步写规范化 review_task 表作为流水。
 * 同步失败不影响主流程（阶段3完整迁移后可去掉兼容逻辑）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewScheduler {
    private final StateService stateService;
    private final ReviewTaskMapper reviewTaskMapper;
    private final ObjectMapper om = new ObjectMapper();

    /** 应用启动后跑一次，便于本地立即看到效果；生产环境重复跑也幂等 */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        try { log.info("启动复习扫描，新增 {} 条", generate()); }
        catch (Exception e) { log.warn("启动复习扫描跳过: {}", e.getMessage()); }
    }

    @Scheduled(cron = "${review.scheduler.cron:0 0 21 * * ?}")
    public void scheduled() {
        try { log.info("定时复习扫描，新增 {} 条", generate()); }
        catch (Exception e) { log.error("定时复习扫描失败", e); }
    }

    /** 扫描 next_review_date <= 今天、且尚无待办复习的知识点，生成复习任务 */
    public int generate() {
        JsonNode st = stateService.load();
        if (st == null) return 0;
        JsonNode points = st.path("points");
        JsonNode reviewsNode = st.path("reviews");
        if (!points.isArray() || !reviewsNode.isArray()) return 0;
        ArrayNode reviews = (ArrayNode) reviewsNode;
        String today = LocalDate.now().toString();
        int added = 0;

        for (JsonNode p : points) {
            String pid = p.path("id").asText("");
            String first = p.path("first").asText("");
            String next = p.path("next").asText("");
            if (pid.isEmpty() || first.isEmpty() || next.isEmpty() || next.compareTo(today) > 0) continue;

            boolean exists = false;
            for (JsonNode r : reviews) {
                if (pid.equals(r.path("pointId").asText())
                        && "待复习".equals(r.path("status").asText())
                        && r.path("due").asText("").compareTo(today) <= 0) {
                    exists = true;
                    break;
                }
            }
            if (exists) continue;

            ObjectNode r = om.createObjectNode();
            r.put("id", "r" + UUID.randomUUID().toString().substring(0, 8));
            r.put("pointId", pid);
            r.put("due", today);
            r.put("reason", "系统自动调度（学习后到期）");
            r.put("status", "待复习");
            r.put("result", "");
            r.put("at", "");
            r.put("interval", p.path("interval").asInt(1));
            r.put("ease", p.path("ease").asDouble(2.5));
            reviews.add(r);
            added++;
            writeShadowRow(pid, today, p.path("interval").asInt(1));
        }
        if (added > 0) stateService.save(st);
        return added;
    }

    /** 影子写入规范化表；失败仅记日志，不影响前端状态 */
    private void writeShadowRow(String pid, String today, int interval) {
        try {
            String digits = pid.replaceAll("[^0-9]", "");
            if (digits.isEmpty()) return;
            ReviewTask t = new ReviewTask();
            t.setKnowledgePointId(Long.parseLong(digits));
            t.setReviewDate(LocalDate.parse(today));
            t.setReviewReason("系统自动调度（学习后到期）");
            t.setIntervalStep(interval);
            t.setStatus("PENDING");
            t.setCreatedAt(LocalDateTime.now());
            t.setUpdatedAt(LocalDateTime.now());
            reviewTaskMapper.insert(t);
        } catch (Exception e) {
            log.debug("影子写入 review_task 跳过 {}: {}", pid, e.getMessage());
        }
    }
}
