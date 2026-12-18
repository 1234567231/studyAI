package com.kaoyan.study.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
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

        List<Map<String, Object>> weak = new ArrayList<>();
        List<Map<String, Object>> scored = new ArrayList<>();
        for (JsonNode p : points) {
            if (p.path("first").asText("").isEmpty()) continue;
            int a = 0, n = 0;
            if (p.path("self").asInt(0) > 0) { a += Math.round(p.path("self").asInt() / 5.0 * 100); n++; }
            if (p.path("acc").asInt(0) > 0) { a += p.path("acc").asInt(); n++; }
            if (p.path("recall").asInt(0) > 0) { a += p.path("recall").asInt(); n++; }
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("name", p.path("name").asText(""));
            pm.put("mastery", n == 0 ? 0 : Math.round(a * 1.0 / n));
            scored.add(pm);
        }
        scored.sort(Comparator.comparingInt(x -> (Integer) x.get("mastery")));
        weak.addAll(scored.subList(0, Math.min(3, scored.size())));
        m.put("weakPoints", weak);
        return m;
    }
}
