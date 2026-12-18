package com.kaoyan.study.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kaoyan.study.config.AiProperties;
import com.kaoyan.study.entity.AiConversation;
import com.kaoyan.study.mapper.AiConversationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 学习助手服务（阶段3）。
 * - 服务端统一封装大模型调用，Key 只从环境变量读，绝不进前端/代码库/日志。
 * - 严格上下文装配：把当前科目/章节/知识点/掌握度/相关错题拼进 prompt，不让 AI 空谈。
 * - AI 只做讲解/出题/分析/文字总结；统计数字由程序算，不让 AI 编造。
 * - 未配置 Key 或调用失败时返回友好提示，普通学习功能完全不受影响。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {
    private final AiProperties props;
    private final StateService stateService;
    private final AiConversationMapper conversationMapper;
    private final ObjectMapper om = new ObjectMapper();

    /** 快捷动作对应的系统指令片段 */
    private static final Map<String, String> ACTIONS = Map.ofEntries(
        Map.entry("explain", "讲解当前知识点：讲清概念、原理、适用条件与易错点，给出1个典型例子。"),
        Map.entry("quiz", "针对当前知识点出3道练习题（选择题/简答题搭配），先只给题目不要给答案，末尾提示用户作答后再要解析。题目要贴合考研408真题风格。"),
        Map.entry("check", "通过提问检查用户是否真正掌握当前知识点：连续问3个由浅入深的问题，每问一次停下来等用户回答，不要一次全问完。"),
        Map.entry("compare", "列出当前知识点最容易混淆的2-3组概念，逐一对比它们的区别与联系。"),
        Map.entry("wrongTrain", "根据下方相关错题，分析用户的错误原因，指出薄弱点，并出2道针对性的变式题。"),
        Map.entry("summarize", "总结当前知识点所在章节的重点框架、核心考点与常见命题方式。"),
        Map.entry("reportSummary", "根据下方【学习报告真实统计】写一段学习总结：先客观陈述数据反映的情况，再给出具体可执行的下一步建议。语气平和克制，不夸张鼓励。严禁改动、编造或推算任何数字，只引用给定数字。"),
        Map.entry("free", "回答用户关于当前知识点的具体问题。")
    );

    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("configured", props.configured());
        m.put("provider", "DeepSeek（OpenAI 兼容）");
        m.put("model", props.getModel());
        m.put("hint", props.configured()
            ? "AI 助手已就绪"
            : "未配置 API Key：在服务端设置环境变量 AI_API_KEY 后重启即可启用，其余功能照常使用");
        return m;
    }

    /** 主对话入口 */
    public Map<String, Object> chat(String action, String question, String pointId) {
        Map<String, Object> res = new LinkedHashMap<>();
        if (!props.configured()) {
            res.put("answer", UNCONFIGURED);
            res.put("degraded", true);
            return res;
        }
        String ctx = buildContext(pointId);
        String sys = buildSystemPrompt(action);
        try {
            String answer = callModel(sys, ctx, question == null ? "" : question);
            res.put("answer", answer);
            res.put("degraded", false);
            saveConversation(action, pointId, question, answer);
            return res;
        } catch (Exception e) {
            log.warn("AI 调用失败: {}", e.getMessage());
            res.put("answer", "AI 暂时不可用（" + shortMsg(e) + "）。学习记录、复习、错题等功能不受影响，请稍后再试。");
            res.put("degraded", true);
            return res;
        }
    }

    /**
     * 阶段4：学习报告文字总结。数字全部来自前端按真实记录算好传来的 stats，
     * AI 只在数字之上写文字建议，绝不参与计算、编造或改动数字。
     */
    public Map<String, Object> summarizeReport(Map<String, Object> stats) {
        Map<String, Object> res = new LinkedHashMap<>();
        if (!props.configured()) {
            res.put("answer", UNCONFIGURED);
            res.put("degraded", true);
            return res;
        }
        String dataJson;
        try { dataJson = om.writeValueAsString(stats == null ? Map.of() : stats); }
        catch (Exception e) { dataJson = "{}"; }
        String sys = ACTIONS.get("reportSummary")
            + "\n\n【重要】下面的统计数字由系统程序根据用户真实学习记录计算，你只能原样引用，"
            + "不得自行加减、推算、估计或编造任何数字；不确定的项就不要提。";
        try {
            String answer = callModel(sys, "【学习报告真实统计（程序计算）】\n" + dataJson, "请基于以上真实数据写学习总结。");
            res.put("answer", answer);
            res.put("degraded", false);
            saveConversation("reportSummary", null, "生成学习报告文字总结", answer);
        } catch (Exception e) {
            log.warn("报告总结 AI 调用失败: {}", e.getMessage());
            res.put("answer", "AI 总结暂时不可用（" + shortMsg(e) + "）。所有统计数字仍可正常查看，不影响学习功能。");
            res.put("degraded", true);
        }
        return res;
    }

    /** 装配上下文：科目 / 章节 / 知识点档案 / 掌握度 / 相关错题 / 薄弱点 */
    private String buildContext(String pointId) {
        JsonNode state = stateService.load();
        if (state == null) return "（当前暂无学习记录，用户刚开始使用系统）";
        StringBuilder sb = new StringBuilder();
        sb.append("【考研目标】22408：数学二、英语二、政治、408；2027 年考研。\n");

        JsonNode points = state.path("points");
        JsonNode target = null;
        if (pointId != null && points.isArray()) {
            for (JsonNode p : points) {
                if (pointId.equals(p.path("id").asText())) { target = p; break; }
            }
        }
        if (target != null) {
            sb.append("【当前知识点】").append(target.path("name").asText(""))
              .append("｜科目：").append(target.path("subject").asText(""))
              .append("｜章节：").append(target.path("chapter").asText("")).append("\n");
            String content = target.path("content").asText("");
            if (!content.isEmpty()) sb.append("【知识点内容】").append(content).append("\n");
            int self = target.path("self").asInt(0), acc = target.path("acc").asInt(0), recall = target.path("recall").asInt(0);
            sb.append("【用户自评/正确率/主动回忆】").append(self).append("/5, ").append(acc).append("%, ").append(recall).append("%\n");

            JsonNode wrongs = state.path("wrongs");
            if (wrongs.isArray()) {
                List<String> rel = new ArrayList<>();
                for (JsonNode w : wrongs) {
                    if (pointId.equals(w.path("pointId").asText(""))) {
                        rel.add(w.path("q").asText("") + "（错因：" + w.path("reason").asText("未填写") + "，错" + w.path("count").asInt(1) + "次）");
                    }
                }
                if (!rel.isEmpty()) sb.append("【相关错题】\n");
                for (String r : rel) sb.append("- ").append(r).append("\n");
            }
        } else {
            JsonNode first = points.isArray() && points.size() > 0 ? points.get(0) : null;
            if (first != null) sb.append("【用户正在学习的知识点】").append(first.path("name").asText("")).append("\n");
        }
        sb.append("【说明】以上掌握度数据由程序根据用户自评、答题正确率、主动回忆与复习结果加权计算，请你只据此组织讲解，不要自行编造或修改任何统计数字。");
        return sb.toString();
    }

    private String buildSystemPrompt(String action) {
        String task = ACTIONS.getOrDefault(action == null ? "free" : action, ACTIONS.get("free"));
        return "你是考研 22408 的专属学习助手，面向个人备考者（数学二只考高数+线代、不考概率论；英语二；政治；408）。"
            + "回答准确、简洁、有条理，使用中文，以教材/考试大纲/历年真题为依据；不确定的内容明确说明，不要杜撰。"
            + "你生成的内容和题目仅供学习参考，需用户核查纠错。所有统计数字来自系统，不要编造。\n"
            + "【本次任务】" + task
            + "\n\n以下是当前学习上下文，回答时务必结合它：";
    }

    private String callModel(String system, String context, String question) throws Exception {
        ObjectNode body = om.createObjectNode();
        body.put("model", props.getModel());
        ArrayNode msgs = body.putArray("messages");
        ObjectNode m1 = msgs.addObject(); m1.put("role", "system"); m1.put("content", system);
        ObjectNode m2 = msgs.addObject(); m2.put("role", "user");
        m2.put("content", context + "\n\n【用户问题】" + (question.isEmpty() ? "请按本次任务要求回答" : question));
        body.put("stream", false);
        if (props.isThinkingDisabled()) {
            ObjectNode thinking = body.putObject("thinking");
            thinking.put("type", "disabled");
        }
        String url = props.getBaseUrl().replaceAll("/$", "") + "/chat/completions";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(props.getTimeoutSeconds()))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + props.getApiKey())
            .POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(body)))
            .build();
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            throw new IllegalStateException("HTTP " + resp.statusCode() + " " + brief(resp.body()));
        }
        JsonNode root = om.readTree(resp.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.asText().isEmpty()) {
            throw new IllegalStateException("返回内容为空: " + brief(resp.body()));
        }
        return content.asText();
    }

    private void saveConversation(String action, String pointId, String question, String answer) {
        try {
            String ctx = pointId == null ? "" : ("pointId=" + pointId);
            AiConversation q = new AiConversation();
            q.setRole("user"); q.setContent(question == null ? "" : question);
            q.setQuickAction(action); q.setContext(ctx); q.setCreatedAt(LocalDateTime.now());
            conversationMapper.insert(q);
            AiConversation a = new AiConversation();
            a.setRole("assistant"); a.setContent(answer);
            a.setQuickAction(action); a.setContext(ctx); a.setCreatedAt(LocalDateTime.now());
            conversationMapper.insert(a);
        } catch (Exception e) {
            log.warn("AI 对话入库失败（不影响回答）: {}", e.getMessage());
        }
    }

    public List<Map<String, Object>> history(int limit) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            List<AiConversation> list = conversationMapper.selectList(
                new LambdaQueryWrapper<AiConversation>().orderByDesc(AiConversation::getId).last("limit " + Math.max(1, Math.min(limit, 200))));
            for (AiConversation c : list) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("role", c.getRole()); m.put("content", c.getContent());
                m.put("quickAction", c.getQuickAction()); m.put("time", c.getCreatedAt());
                out.add(m);
            }
        } catch (Exception e) {
            log.warn("读取 AI 历史失败: {}", e.getMessage());
        }
        return out;
    }

    private static final String UNCONFIGURED = "AI 助手尚未启用：需要在服务端配置 API Key（环境变量 AI_API_KEY）后重启系统。"
        + "这不影响记录学习、复习调度、错题与统计等全部功能。你也可以直接用网页版/App 的 DeepSeek 或通义千问免费提问。";

    private String shortMsg(Exception e) {
        String s = e.getMessage();
        return s == null ? "未知错误" : (s.length() > 80 ? s.substring(0, 80) : s);
    }
    private String brief(String s) {
        return s == null ? "" : (s.length() > 160 ? s.substring(0, 160) : s);
    }
}
