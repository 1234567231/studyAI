package com.kaoyan.study.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kaoyan.study.common.R;
import com.kaoyan.study.entity.Chapter;
import com.kaoyan.study.entity.KnowledgePoint;
import com.kaoyan.study.entity.Subject;
import com.kaoyan.study.mapper.ChapterMapper;
import com.kaoyan.study.mapper.KnowledgePointMapper;
import com.kaoyan.study.mapper.SubjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 科目/章节/知识点：规范化表接口（阶段3前端将逐步从状态快照迁到这里） */
@RestController
@RequestMapping("/api/meta")
@RequiredArgsConstructor
public class MetaController {
    private final SubjectMapper subjectMapper;
    private final ChapterMapper chapterMapper;
    private final KnowledgePointMapper pointMapper;

    @GetMapping("/subjects")
    public R<List<Subject>> subjects() {
        return R.ok(subjectMapper.selectList(new LambdaQueryWrapper<Subject>().orderByAsc(Subject::getSortOrder)));
    }

    @GetMapping("/chapters")
    public R<List<Chapter>> chapters(@RequestParam(required = false) Long subjectId) {
        LambdaQueryWrapper<Chapter> q = new LambdaQueryWrapper<>();
        if (subjectId != null) q.eq(Chapter::getSubjectId, subjectId);
        q.orderByAsc(Chapter::getSortOrder);
        return R.ok(chapterMapper.selectList(q));
    }

    @GetMapping("/points")
    public R<List<KnowledgePoint>> points(@RequestParam(required = false) Long subjectId,
                                          @RequestParam(required = false) Long chapterId) {
        LambdaQueryWrapper<KnowledgePoint> q = new LambdaQueryWrapper<>();
        if (subjectId != null) q.eq(KnowledgePoint::getSubjectId, subjectId);
        if (chapterId != null) q.eq(KnowledgePoint::getChapterId, chapterId);
        return R.ok(pointMapper.selectList(q));
    }

    @PostMapping("/points")
    public R<?> addPoint(@RequestBody KnowledgePoint p) {
        pointMapper.insert(p);
        return R.ok(p);
    }

    @PutMapping("/points/{id}")
    public R<?> updatePoint(@PathVariable Long id, @RequestBody KnowledgePoint p) {
        p.setId(id);
        pointMapper.updateById(p);
        return R.ok(p);
    }
}
