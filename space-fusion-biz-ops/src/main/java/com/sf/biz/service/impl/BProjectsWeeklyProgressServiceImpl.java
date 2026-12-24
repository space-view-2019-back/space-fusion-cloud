package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BProjectsWeeklyProgressMapper;
import com.sf.biz.model.dto.project.ProjectWeeklyProgressDTO;
import com.sf.biz.model.entity.BProjectsWeeklyProgress;
import com.sf.biz.model.vo.project.ProjectWeeklyProgressVO;
import com.sf.biz.service.IBProjectsWeeklyProgressService;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目周进展 服务实现类
 * </p>
 * <p>以「项目ID + 周期截止日」为唯一标识做幂等写入：同一周期重复提交只覆盖内容，不产生重复行。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProjectsWeeklyProgressServiceImpl
        extends ServiceImpl<BProjectsWeeklyProgressMapper, BProjectsWeeklyProgress>
        implements IBProjectsWeeklyProgressService {

    /**
     * 周期跨度（天）
     * <p>未指定周期起始日时，按「截止日往前 6 天」推算，即含截止日共 7 天</p>
     */
    private static final int PERIOD_SPAN_DAYS = 6;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveWeeklyProgress(Long projectId, String projectNumber, List<ProjectWeeklyProgressDTO> items,
                                  Integer source, LoginUserInfo currentUser) {
        if (Objects.isNull(projectId) || CollectionUtil.isEmpty(items)) {
            return;
        }
        // 同一批次内按周期截止日去重，保留最后一次提交
        Map<LocalDate, ProjectWeeklyProgressDTO> deduped = new LinkedHashMap<>();
        for (ProjectWeeklyProgressDTO item : items) {
            if (Objects.isNull(item) || Objects.isNull(item.getPeriodEndDate())) {
                continue;
            }
            deduped.put(item.getPeriodEndDate(), item);
        }
        if (deduped.isEmpty()) {
            return;
        }

        List<BProjectsWeeklyProgress> existed = lambdaQuery()
                .eq(BProjectsWeeklyProgress::getProjectId, projectId)
                .eq(BProjectsWeeklyProgress::getDelFlag, DeleteFlagEnum.NORMAL)
                .in(BProjectsWeeklyProgress::getPeriodEndDate, deduped.keySet())
                .list();
        Map<LocalDate, BProjectsWeeklyProgress> existedMap = existed.stream()
                .collect(Collectors.toMap(BProjectsWeeklyProgress::getPeriodEndDate, item -> item, (a, b) -> a));

        List<BProjectsWeeklyProgress> toSave = new ArrayList<>();
        int sortNo = 0;
        for (Map.Entry<LocalDate, ProjectWeeklyProgressDTO> entry : deduped.entrySet()) {
            ProjectWeeklyProgressDTO item = entry.getValue();
            if (ObjectUtil.isNull(item.getContent()) || item.getContent().isBlank()) {
                // 无内容的周期不落库
                continue;
            }
            sortNo++;
            LocalDate periodStart = ObjectUtil.isNull(item.getPeriodStartDate())
                    ? item.getPeriodEndDate().minusDays(PERIOD_SPAN_DAYS)
                    : item.getPeriodStartDate();
            BProjectsWeeklyProgress record = existedMap.get(entry.getKey());
            if (ObjectUtil.isNotNull(record)) {
                record.setPeriodStartDate(periodStart);
                record.setContent(item.getContent().trim());
                record.setSortNo(sortNo);
                record.setSource(source);
                record.pushUpdatedInfo(currentUser.getUserId());
                toSave.add(record);
            } else {
                BProjectsWeeklyProgress progress = new BProjectsWeeklyProgress()
                        .setProjectId(projectId)
                        .setProjectNumber(projectNumber)
                        .setPeriodStartDate(periodStart)
                        .setPeriodEndDate(item.getPeriodEndDate())
                        .setContent(item.getContent().trim())
                        .setSortNo(sortNo)
                        .setSource(source);
                progress.pushCreatedInfo(currentUser.getUserId());
                toSave.add(progress);
            }
        }
        if (toSave.isEmpty()) {
            return;
        }
        saveBatch(toSave);
        log.info("保存项目周进展，项目ID: {}, 项目代号: {}, 记录数: {}", projectId, projectNumber, toSave.size());
    }

    @Override
    public List<ProjectWeeklyProgressVO> listByProjectIds(List<Long> projectIds) {
        if (CollectionUtil.isEmpty(projectIds)) {
            return Collections.emptyList();
        }
        List<BProjectsWeeklyProgress> records = lambdaQuery()
                .in(BProjectsWeeklyProgress::getProjectId, projectIds)
                .eq(BProjectsWeeklyProgress::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByAsc(BProjectsWeeklyProgress::getPeriodStartDate)
                .orderByAsc(BProjectsWeeklyProgress::getPeriodEndDate)
                .list();
        if (CollectionUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        return records.stream()
                .map(item -> ProjectWeeklyProgressVO.builder()
                        .id(item.getId())
                        .projectId(item.getProjectId())
                        .projectNumber(item.getProjectNumber())
                        .periodStartDate(item.getPeriodStartDate())
                        .periodEndDate(item.getPeriodEndDate())
                        .content(item.getContent())
                        .sortNo(item.getSortNo())
                        .source(item.getSource())
                        .createdAt(item.getCreatedAt())
                        .createdBy(item.getCreatedBy())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<ProjectWeeklyProgressVO> listByProjectId(Long projectId) {
        if (Objects.isNull(projectId)) {
            return Collections.emptyList();
        }
        List<BProjectsWeeklyProgress> records = lambdaQuery()
                .eq(BProjectsWeeklyProgress::getProjectId, projectId)
                .eq(BProjectsWeeklyProgress::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByAsc(BProjectsWeeklyProgress::getPeriodStartDate)
                .orderByAsc(BProjectsWeeklyProgress::getPeriodEndDate)
                .list();
        if (CollectionUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        return records.stream()
                .map(item -> ProjectWeeklyProgressVO.builder()
                        .id(item.getId())
                        .projectId(item.getProjectId())
                        .projectNumber(item.getProjectNumber())
                        .periodStartDate(item.getPeriodStartDate())
                        .periodEndDate(item.getPeriodEndDate())
                        .content(item.getContent())
                        .sortNo(item.getSortNo())
                        .source(item.getSource())
                        .createdAt(item.getCreatedAt())
                        .createdBy(item.getCreatedBy())
                        .build())
                .collect(Collectors.toList());
    }

}
