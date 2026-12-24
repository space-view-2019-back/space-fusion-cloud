package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.biz.model.enums.ProjectWeeklyProgressSourceEnum;
import com.sf.biz.model.vo.project.ProjectProgressLatestVO;
import com.sf.biz.model.vo.project.ProjectProgressVO;
import com.sf.biz.model.vo.project.ProjectWeeklyProgressVO;
import com.sf.biz.service.IBProjectsProgressService;
import com.sf.biz.service.IBProjectsWeeklyProgressService;
import com.sf.biz.service.IProjectProgressTimelineService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目进展时间线 服务实现类
 * </p>
 * <p>合并「导入的周进展」与「手工填报的进展」两类数据，输出统一的进展列表。</p>
 * <p>合并逻辑单独成服务，避免在周进展服务内注入填报服务造成
 * 「填报服务 → 项目服务 → 周进展服务」的循环依赖。</p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectProgressTimelineServiceImpl implements IProjectProgressTimelineService {

    private final IBProjectsWeeklyProgressService weeklyProgressService;

    private final IBProjectsProgressService projectsProgressService;

    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 时间线排序：周期起始日升序 → 来源升序（导入在前）→ 创建时间升序
     */
    private static final Comparator<ProjectProgressVO> TIMELINE_COMPARATOR = Comparator
            .comparing(ProjectProgressVO::getPeriodStartDate, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(item -> Objects.isNull(item.getSource()) ? Integer.MAX_VALUE : item.getSource())
            .thenComparing(ProjectProgressVO::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));

    @Override
    public List<ProjectProgressVO> listTimelineByProjectId(Long projectId) {
        if (Objects.isNull(projectId)) {
            return Collections.emptyList();
        }
        List<ProjectProgressVO> timeline = mergeTimeline(
                weeklyProgressService.listByProjectId(projectId),
                projectsProgressService.listByProjectId(projectId));
        fillCreatorNames(timeline);
        return timeline;
    }

    @Override
    public List<ProjectProgressLatestVO> listLatestByProjectIds(List<Long> projectIds) {
        if (CollectionUtil.isEmpty(projectIds)) {
            return Collections.emptyList();
        }
        List<ProjectProgressVO> timeline = mergeTimeline(
                weeklyProgressService.listByProjectIds(projectIds),
                projectsProgressService.listByProjectIds(projectIds));
        // 时间线已升序排列，同一项目后写入的即为更晚的记录，最后一次写入即为最近一期
        Map<Long, ProjectProgressVO> latestMap = new LinkedHashMap<>();
        for (ProjectProgressVO item : timeline) {
            if (Objects.isNull(item.getProjectId())) {
                continue;
            }
            latestMap.put(item.getProjectId(), item);
        }
        return latestMap.values().stream()
                .map(this::transLatestVO)
                .collect(Collectors.toList());
    }

    /**
     * 合并两类进展数据并按时间线排序
     * <p>导入的周进展内容落在 {@code content}，手工填报记录的内容落在 {@code currentProgress}，
     * 周期取填报日。</p>
     */
    private List<ProjectProgressVO> mergeTimeline(List<ProjectWeeklyProgressVO> weeklyList,
                                                   List<ProjectProgressVO> reportList) {
        List<ProjectProgressVO> timeline = new ArrayList<>();
        // 导入的周进展：内容落在 content，周区间为模板动态列的周期
        for (ProjectWeeklyProgressVO weekly : weeklyList) {
            if (Objects.isNull(weekly)) {
                continue;
            }
            timeline.add(ProjectProgressVO.builder()
                    .id(weekly.getId())
                    .projectId(weekly.getProjectId())
                    .projectNumber(weekly.getProjectNumber())
                    .content(weekly.getContent())
                    .periodStartDate(weekly.getPeriodStartDate())
                    .periodEndDate(weekly.getPeriodEndDate())
                    .source(weekly.getSource())
                    .createdAt(weekly.getCreatedAt())
                    .createdBy(weekly.getCreatedBy())
                    .createdByName(weekly.getCreatedByName())
                    .build());
        }
        // 手工填报记录：周期取填报日，进展内容取「当期进展」，「下期计划」单独带出
        for (ProjectProgressVO report : reportList) {
            if (Objects.isNull(report) || Objects.isNull(report.getCreatedAt())) {
                continue;
            }
            LocalDate reportDate = report.getCreatedAt().toLocalDate();
            timeline.add(ProjectProgressVO.builder()
                    .id(report.getId())
                    .projectId(report.getProjectId())
                    .projectNumber(report.getProjectNumber())
                    .currentProgress(report.getCurrentProgress())
                    .nextPlan(report.getNextPlan())
                    .content(report.getCurrentProgress())
                    .periodStartDate(reportDate)
                    .periodEndDate(reportDate)
                    .source(ProjectWeeklyProgressSourceEnum.MANUAL.getCode())
                    .createdAt(report.getCreatedAt())
                    .createdBy(report.getCreatedBy())
                    .createdByName(report.getCreatedByName())
                    .build());
        }
        timeline.sort(TIMELINE_COMPARATOR);
        return timeline;
    }

    /**
     * 转「最近一期进展」VO
     * <p>进展内容统一落在 {@code currentProgress}：导入记录取周进展内容，手工记录取当期进展。</p>
     */
    private ProjectProgressLatestVO transLatestVO(ProjectProgressVO item) {
        String progressText = Objects.isNull(item.getCurrentProgress())
                ? item.getContent()
                : item.getCurrentProgress();
        return ProjectProgressLatestVO.builder()
                .projectId(item.getProjectId())
                .currentProgress(progressText)
                .nextPlan(item.getNextPlan())
                .periodStartDate(item.getPeriodStartDate())
                .periodEndDate(item.getPeriodEndDate())
                .source(item.getSource())
                .createdAt(item.getCreatedAt())
                .build();
    }

    /**
     * 回填创建人姓名，失败时降级为空
     * <p>导入的周进展也要补名字，故此处统一回填（填报记录在来源服务内已回填过一次）。</p>
     */
    private void fillCreatorNames(List<ProjectProgressVO> timeline) {
        try {
            Map<Long, UserBasicInfoVo> userMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
            if (Objects.isNull(userMap) || userMap.isEmpty()) {
                return;
            }
            timeline.forEach(item -> {
                if (!Objects.isNull(item.getCreatedByName())) {
                    return;
                }
                UserBasicInfoVo user = userMap.get(item.getCreatedBy());
                if (Objects.nonNull(user)) {
                    item.setCreatedByName(user.getNickname());
                }
            });
        } catch (Exception e) {
            log.warn("获取人员基础信息失败，进展创建人姓名降级处理", e);
        }
    }

}
