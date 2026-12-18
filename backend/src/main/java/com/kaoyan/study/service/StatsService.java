package com.kaoyan.study.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.*;

/** 学习统计：所有数字由程序按真实记录计算，不由 AI 生成 */
@Service
@RequiredArgsConstructor
public class StatsService {
    private final StateService stateService;

    public Map<String, Object> overview() {
        Map<String, Object> m = new LinkedHashMap<>();
        JsonNode st = stateService.load();
        if (st == null) {
            m.put("empty", true);
            m.put("todayMinutes", 0);
            m.put("streak", 0);
            m.put("taskDone", 0);
            m.put("taskTotal", 0);
            m.put("dueReviews", 0);
            m.put("subjects", List.of());
            m.put("weakPoints", List.of());
            return m;
        }
        String today = LocalDate.now().toString();
        JsonNode records = st.path("records");
        JsonNode tasks = st.path("tasks");
        JsonNode points = st.path("points");
        JsonNode reviews = st.path("reviews");

        int minutes = 0;
        int allMinutes = 0;
        Set<String> days = new HashSet<>();
        for (JsonNode r : records) {
            String date = r.path("date").asText("");
            int mins = r.path("minutes").asInt(0);
            days.add(date);
            allMinutes += mins;
            if (today.equals(date)) minutes += mins;
        }
        int streak = 0;
        LocalDate d = LocalDate.now();
        if (!days.contains(d.toString())) d = d.minusDays(1);
        while (days.contains(d.toString())) { streak++; d = d.minusDays(1); }

        int done = 0, total = 0;
        for (JsonNode t : tasks) {
            if (!today.equals(t.path("date").asText(""))) continue;
            total++;
            if ("已完成".equals(t.path("status").asText(""))) done++;
        }
        int due = 0;
        for (JsonNode r : reviews) {
            if ("待复习".equals(r.path("status").asText("")) && r.path("due").asText("").compareTo(today) <= 0) due++;
        }
        m.put("empty", false);
        m.put("todayMinutes", minutes);
        m.put("streak", streak);
        m.put("taskDone", done);
        m.put("taskTotal", total);
        m.put("dueReviews", due);
        m.put("totalHours", Math.round(allMinutes / 60.0));

        List<Map<String, Object>> subs = new ArrayList<>();
        for (JsonNode s : st.path("subjects")) {
            String name = s.path("name").asText("");
            int cnt = 0, studied = 0;
            for (JsonNode p : points) {
                if (name.equals(p.path("subject").asText(""))) {
                    cnt++;
                    if (!p.path("first").asText("").isEmpty()) studied++;
                }
            }
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("name", name);
            sm.put("total", cnt);
            sm.put("studied", studied);
            sm.put("pct", cnt == 0 ? 0 : Math.round(studied * 100.0 / cnt));
            subs.add(sm);
        }
        m.put("subjects", subs);
        m.put("weakPoints", weakPoints(points, 3));
        return m;
    }

    /**
     * 阶段4：日/周/月报告聚合。所有数字基于 records/tasks/reviews/points/wrongs 真实记录计算。
     * range = day（近7天）/ week（近8周）/ month（近6月）
     */
    public Map<String, Object> report(String range) {
        String r = (range == null || !(range.equals("week") || range.equals("month"))) ? "day" : range;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("range", r);
        JsonNode st = stateService.load();
        if (st == null) {
            m.put("empty", true);
            m.put("summary", new LinkedHashMap<String, Object>());
            m.put("trend", List.of());
            m.put("subjectDist", List.of());
            m.put("masteryDist", List.of());
            m.put("weakPoints", List.of());
            m.put("wrongReasons", List.of());
            return m;
        }
        m.put("empty", false);

        JsonNode records = st.path("records"), tasks = st.path("tasks");
        JsonNode points = st.path("points"), reviews = st.path("reviews"), wrongs = st.path("wrongs");
        LocalDate today = LocalDate.now();
        LocalDate start = r.equals("month") ? today.minusMonths(5).withDayOfMonth(1)
            : r.equals("week") ? today.minusWeeks(7).with(WeekFields.ISO.dayOfWeek(), 1)
            : today.minusDays(6);
        String startS = start.toString(), todayS = today.toString();

        // 区间内的真实统计
        int totalMinutes = 0, newPoints = 0, reviewsDone = 0, taskDone = 0, taskTotal = 0;
        Set<String> activeDays = new HashSet<>();
        for (JsonNode rec : records) {
            String date = rec.path("date").asText("");
            if (date.compareTo(startS) < 0 || date.compareTo(todayS) > 0) continue;
            int mins = rec.path("minutes").asInt(0);
            totalMinutes += mins;
            if (mins > 0) activeDays.add(date);
        }
        for (JsonNode p : points) {
            String first = p.path("first").asText("");
            if (!first.isEmpty() && first.compareTo(startS) >= 0 && first.compareTo(todayS) <= 0) newPoints++;
        }
        for (JsonNode rv : reviews) {
            if (!"已完成".equals(rv.path("status").asText(""))) continue;
            String at = rv.path("at").asText("");
            if (!at.isEmpty() && at.compareTo(startS) >= 0 && at.compareTo(todayS) <= 0) reviewsDone++;
        }
        for (JsonNode t : tasks) {
            String date = t.path("date").asText("");
            if (date.compareTo(startS) < 0 || date.compareTo(todayS) > 0) continue;
            taskTotal++;
            if ("已完成".equals(t.path("status").asText(""))) taskDone++;
        }

        // 平均正确率：已学且答过题的知识点 acc 均值（由程序按真实答题记录算）
        int accSum = 0, accN = 0;
        for (JsonNode p : points) {
            int acc = p.path("acc").asInt(0);
            if (p.path("first").asText("").isEmpty() || acc <= 0) continue;
            accSum += acc; accN++;
        }
        int units = r.equals("month") ? 6 : r.equals("week") ? 8 : 7;
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalMinutes", totalMinutes);
        summary.put("activeDays", activeDays.size());
        summary.put("avgPerUnit", units == 0 ? 0 : Math.round(totalMinutes * 1.0 / units));
        summary.put("unitLabel", r.equals("month") ? "月均分钟" : r.equals("week") ? "周均分钟" : "日均分钟");
        summary.put("newPoints", newPoints);
        summary.put("reviewsDone", reviewsDone);
        summary.put("taskDone", taskDone);
        summary.put("taskTotal", taskTotal);
        summary.put("accuracy", accN == 0 ? 0 : Math.round(accSum * 1.0 / accN));
        m.put("summary", summary);

        // 趋势：按日 / 周 / 月桶聚合分钟
        Map<String, Integer> buckets = new LinkedHashMap<>();
        if (r.equals("month")) {
            for (int i = 5; i >= 0; i--) {
                YearMonth ym = YearMonth.from(today).minusMonths(i);
                buckets.put(ym.toString(), 0);
            }
            for (JsonNode rec : records) {
                String date = rec.path("date").asText("");
                if (date.isEmpty()) continue;
                String key = date.substring(0, 7);
                if (buckets.containsKey(key)) buckets.merge(key, rec.path("minutes").asInt(0), Integer::sum);
            }
        } else if (r.equals("week")) {
            List<String> keys = new ArrayList<>();
            for (int i = 7; i >= 0; i--) {
                LocalDate w = today.minusWeeks(i).with(WeekFields.ISO.dayOfWeek(), 1);
                keys.add(w.toString());
            }
            for (String k : keys) buckets.put(k, 0);
            for (JsonNode rec : records) {
                String date = rec.path("date").asText("");
                if (date.isEmpty()) continue;
                LocalDate d = LocalDate.parse(date).with(WeekFields.ISO.dayOfWeek(), 1);
                String key = d.toString();
                if (buckets.containsKey(key)) buckets.merge(key, rec.path("minutes").asInt(0), Integer::sum);
            }
        } else {
            for (int i = 6; i >= 0; i--) buckets.put(today.minusDays(i).toString(), 0);
            for (JsonNode rec : records) {
                String date = rec.path("date").asText("");
                if (buckets.containsKey(date)) buckets.merge(date, rec.path("minutes").asInt(0), Integer::sum);
            }
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        for (Map.Entry<String, Integer> e : buckets.entrySet()) {
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("key", e.getKey());
            String label = r.equals("month") ? (Integer.parseInt(e.getKey().substring(5, 7))) + "月"
                : e.getKey().substring(5);
            t.put("label", label);
            t.put("minutes", e.getValue());
            trend.add(t);
        }
        m.put("trend", trend);

        // 科目分布：按 records 归属科目汇总分钟（pointId 优先，否则按标题关键字）
        Map<String, Integer> subjMin = new LinkedHashMap<>();
        Map<String, String> pointSubject = new HashMap<>();
        for (JsonNode p : points) pointSubject.put(p.path("id").asText(""), p.path("subject").asText(""));
        for (JsonNode rec : records) {
            String date = rec.path("date").asText("");
            if (date.compareTo(startS) < 0 || date.compareTo(todayS) > 0) continue;
            String subj = pointSubject.get(rec.path("pointId").asText(""));
            if (subj == null || subj.isEmpty()) subj = guessSubject(rec.path("title").asText(""));
            subjMin.merge(subj, rec.path("minutes").asInt(0), Integer::sum);
        }
        List<Map<String, Object>> subjectDist = new ArrayList<>();
        for (Map.Entry<String, Integer> e : subjMin.entrySet()) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("name", e.getKey()); s.put("minutes", e.getValue());
            subjectDist.add(s);
        }
        subjectDist.sort(Comparator.comparingInt((Map<String, Object> x) -> (Integer) x.get("minutes")).reversed());
        m.put("subjectDist", subjectDist);

        // 掌握度分布分档
        int[] dist = new int[4]; // 学习中/待巩固/基本掌握/熟练掌握
        for (JsonNode p : points) {
            if (p.path("first").asText("").isEmpty()) continue;
            int score = masteryOf(p);
            dist[score < 45 ? 0 : score < 70 ? 1 : score < 85 ? 2 : 3]++;
        }
        String[] labels = {"学习中", "待巩固", "基本掌握", "熟练掌握"};
        List<Map<String, Object>> masteryDist = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("label", labels[i]); x.put("count", dist[i]);
            masteryDist.add(x);
        }
        m.put("masteryDist", masteryDist);
        m.put("weakPoints", weakPoints(points, 5));

        // 高频错因
        Map<String, Integer> reasons = new LinkedHashMap<>();
        for (JsonNode w : wrongs) {
            String rs = w.path("reason").asText("未填写");
            reasons.merge(rs, 1, Integer::sum);
        }
        List<Map<String, Object>> wrongReasons = new ArrayList<>();
        for (Map.Entry<String, Integer> e : reasons.entrySet()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("reason", e.getKey()); x.put("count", e.getValue());
            wrongReasons.add(x);
        }
        wrongReasons.sort(Comparator.comparingInt((Map<String, Object> x) -> (Integer) x.get("count")).reversed());
        m.put("wrongReasons", wrongReasons);
        return m;
    }

    /** 综合掌握度：自评/5 + 正确率 + 主动回忆 三项均值（与前端 mastery 一致） */
    private int masteryOf(JsonNode p) {
        int a = 0, n = 0;
        int self = p.path("self").asInt(0), acc = p.path("acc").asInt(0), recall = p.path("recall").asInt(0);
        if (self > 0) { a += (int) Math.round(self / 5.0 * 100); n++; }
        if (acc > 0) { a += acc; n++; }
        if (recall > 0) { a += recall; n++; }
        return n == 0 ? 0 : (int) Math.round(a * 1.0 / n);
    }

    private List<Map<String, Object>> weakPoints(JsonNode points, int limit) {
        List<Map<String, Object>> scored = new ArrayList<>();
        for (JsonNode p : points) {
            if (p.path("first").asText("").isEmpty()) continue;
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("name", p.path("name").asText(""));
            pm.put("subject", p.path("subject").asText(""));
            pm.put("mastery", masteryOf(p));
            scored.add(pm);
        }
        scored.sort(Comparator.comparingInt(x -> (Integer) x.get("mastery")));
        return new ArrayList<>(scored.subList(0, Math.min(limit, scored.size())));
    }

    private String guessSubject(String title) {
        if (title.contains("数学") || title.contains("高数") || title.contains("线代")) return "数学二";
        if (title.contains("英语") || title.contains("真题阅读")) return "英语二";
        if (title.contains("政治")) return "政治";
        if (title.contains("408") || title.contains("数据结构")) return "408";
        return "其他";
    }
}
