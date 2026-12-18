package com.kaoyan.study.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kaoyan.study.common.BizException;
import com.kaoyan.study.entity.AppState;
import com.kaoyan.study.mapper.AppStateMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 前端状态快照服务（阶段2过渡层）。
 * 前端保持全部交互逻辑，状态整体存 JSON；关闭网页数据不丢。
 * 后续阶段可平滑拆到 11 张规范化表。
 */
@Service
@RequiredArgsConstructor
public class StateService {
    private static final String KEY = "main";
    private final AppStateMapper mapper;
    private final ObjectMapper om = new ObjectMapper();

    /** 读取状态；库里没有返回 null（前端据此用本地种子初始化并回写） */
    public JsonNode load() {
        AppState s = mapper.selectOne(new LambdaQueryWrapper<AppState>().eq(AppState::getStateKey, KEY));
        if (s == null) return null;
        try {
            return om.readTree(s.getPayload());
        } catch (Exception e) {
            throw new BizException("状态数据格式异常，请检查备份");
        }
    }

    /** 覆盖保存状态（完整快照） */
    public void save(JsonNode payload) {
        if (payload == null) throw new BizException("状态内容为空");
        String json = payload.toString();
        AppState s = mapper.selectOne(new LambdaQueryWrapper<AppState>().eq(AppState::getStateKey, KEY));
        if (s == null) {
            AppState n = new AppState();
            n.setStateKey(KEY);
            n.setPayload(json);
            n.setUpdatedAt(LocalDateTime.now());
            mapper.insert(n);
        } else {
            s.setPayload(json);
            s.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(s);
        }
    }
}
