package com.ht.cloud.timer;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ht.cloud.enums.ExamRecordStatusEnum;
import com.ht.cloud.enums.ExamTaskNotifyChannelEnum;
import com.ht.cloud.enums.ExamTaskNotifyStatusEnum;
import com.ht.cloud.enums.ExamTaskNotifyTypeEnum;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoExtDTO;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.entity.BExamTaskNotify;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.BUserKpi;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailReviewToRemindVo;
import com.ht.cloud.service.IBExamRecordService;
import com.ht.cloud.service.IBExamTaskNotifyService;
import com.ht.cloud.service.IBExamTaskService;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.ht.cloud.service.IBKpiExamineRangeService;
import com.ht.cloud.service.IBUserKpiService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
@Slf4j
public class KpiTimer {

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBKpiExaminePlanService kpiExaminePlanService;

    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Autowired
    private IBUserKpiService userKpiService;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IRUserKpiDetailService userKpiDetailService;


    /**
     * 每分钟查询需要发布的计划，严格幂等
     */
    @Scheduled(cron = "0 * * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void checkAndPublishKpiExaminePlan() {
        // 只查未通知且到点的
        LambdaQueryWrapper<BKpiExaminePlan> query = new LambdaQueryWrapper<BKpiExaminePlan>()
                .eq(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.UNPUBLISHED)
                .le(BKpiExaminePlan::getPushTime, LocalDateTime.now());
        List<BKpiExaminePlan> kpiExaminePlanList = kpiExaminePlanService.list(query);
        if (CollectionUtil.isEmpty(kpiExaminePlanList)) {
            return;
        }

        // 获取用户钉钉id
        CommonResponse<Map<Long, UserBasicInfoVo>> userMapResp = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userMap = userMapResp.getInfo();

        List<Long> planIdList = kpiExaminePlanList.stream().map(BKpiExaminePlan::getId).toList();

        List<BKpiExamineRange> kpiExamineRangeList = kpiExamineRangeService.lambdaQuery().in(BKpiExamineRange::getExamPlanId, planIdList).list();
        Map<Long, List<BKpiExamineRange>> kpiExamineRangeMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(kpiExamineRangeList)){
            // 转换成 planId kpiExamineRangeList group map
            kpiExamineRangeMap.putAll(kpiExamineRangeList.stream().collect(Collectors.groupingBy(BKpiExamineRange::getExamPlanId)));
        }

        // 获取部门对应用户数据
        List<KpiExamPlanRangeInfoExtDTO> kpiExamPlanRangeInfoDTOList = kpiExamineRangeList.stream().map(range -> {
            String assignInfo = range.getAssignInfo();
            // 反序列化
            List<KpiExamPlanRangeInfoExtDTO> kpiExamPlanRangeInfoDTOIn = JacksonUtil.jsonToList(assignInfo, KpiExamPlanRangeInfoExtDTO.class);
            return kpiExamPlanRangeInfoDTOIn;
        }).flatMap(List::stream).toList();
        List<Long> deptIds = kpiExamPlanRangeInfoDTOList.stream().filter(kpiExamPlanRangeInfoDTO -> !kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).flatMap(List::stream).toList();
        CommonResponse<Map<Long, List<UserBasicInfoVo>>> deptIdEmployeesInfo = spaceFusionBasicFeignService.getDeptIdEmployeesInfo(deptIds);
        Map<Long, List<UserBasicInfoVo>> deptUserMap = deptIdEmployeesInfo.getInfo();

        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().in(BKpiExamineProcess::getExamPlanId, planIdList).list();
        Map<Long, List<BKpiExamineProcess>> kpiExamineProcessMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(kpiExamineProcessList)){
            // 转换成 planId kpiExamineProcessList group map
            kpiExamineProcessMap.putAll(kpiExamineProcessList.stream().collect(Collectors.groupingBy(BKpiExamineProcess::getExamPlanId)));
        }

        for (BKpiExaminePlan kpiExaminePlan : kpiExaminePlanList) {
            // 幂等控制：先原子性更新为处理中，防止并发重复处理
            LambdaUpdateWrapper<BKpiExaminePlan> updateWrapper = new LambdaUpdateWrapper<BKpiExaminePlan>()
                    .eq(BKpiExaminePlan::getId, kpiExaminePlan.getId())
                    .eq(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.UNPUBLISHED)
                    .set(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.RELEASING); // 先占位为处理中
            boolean locked = kpiExaminePlanService.update(updateWrapper);
            if (!locked) {
                // 已被其他任务处理
                continue;
            }
            try {
                userKpiService.makeUserData(kpiExaminePlan, kpiExamineRangeMap, kpiExamineProcessMap, deptUserMap, userMap);
                updatePublish(kpiExaminePlan, true, "发布处理成功");
            } catch (InvalidParamException e){
                updatePublish(kpiExaminePlan, false, e.getMessage());
            } catch (Exception e) {
                log.error("处理发布异常：{}", e.getMessage());
                updatePublish(kpiExaminePlan, false, "处理数据异常，请查看日志！");
            }
        }
    }

    private void updatePublish(BKpiExaminePlan kpiExaminePlan, boolean success, String remark) {
        LambdaUpdateWrapper<BKpiExaminePlan> finishWrapper = new LambdaUpdateWrapper<BKpiExaminePlan>()
                .eq(BKpiExaminePlan::getId, kpiExaminePlan.getId())
                .eq(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.RELEASING)
                .set(BKpiExaminePlan::getPushStatus, success ? KpiExaminePlanStatusEnum.PUBLISHED : KpiExaminePlanStatusEnum.RELEASE_FAILED)
                .set(BKpiExaminePlan::getSystemRemark, remark);
        kpiExaminePlanService.update(finishWrapper);
    }


    /**
     * 每个月的10号和20号的早上10点提醒复核
     */
    @Scheduled(cron = "0 0 10 10,20 * ?")
    public void remindReview() {
        LocalDateTime now = LocalDateTime.now();
        if(now.getDayOfMonth() != 10 && now.getDayOfMonth() != 20) {
            return;
        }
        List<KpiUserKpiDetailReviewToRemindVo> list = userKpiDetailService.listReviewToRemind();
        
        // 将所有的planOwnerIds转换成planOwnerIdList，然后统计每个planOwnerId对应的记录数量
        Map<Long, Integer> planOwnerIdCountMap = new HashMap<>();
        for (KpiUserKpiDetailReviewToRemindVo vo : list) {
            if (StrUtil.isNotBlank(vo.getPlanOwnerIds())) {
                // 使用JacksonUtil将planOwnerIds字符串转换为List<Long>
                List<Long> planOwnerIdList = JacksonUtil.jsonToList(vo.getPlanOwnerIds(), Long.class);
                if (CollectionUtil.isNotEmpty(planOwnerIdList)) {
                    // 统计每个planOwnerId的数量
                    for (Long planOwnerId : planOwnerIdList) {
                        planOwnerIdCountMap.put(planOwnerId, planOwnerIdCountMap.getOrDefault(planOwnerId, 0) + 1);
                    }
                }
            }
        }
        log.info("提醒复核统计结果：{}", planOwnerIdCountMap);
        
        // 异步发送卡片消息
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            for (Map.Entry<Long, Integer> entry : planOwnerIdCountMap.entrySet()) {
                Long planOwnerId = entry.getKey();
                Integer count = entry.getValue();
                try {
                    // 为每个planOwnerId单独发送通知，传入包含该用户ID的列表和对应的数量
                    userKpiService.sendKpiNotifyCardReview(Arrays.asList(planOwnerId), count);
                    log.info("已发送KPI复核提醒卡片给用户ID: {}, 待复核数量: {}", planOwnerId, count);
                } catch (Exception e) {
                    log.error("发送KPI复核提醒卡片失败，用户ID: {}, 错误信息: {}", planOwnerId, e.getMessage(), e);
                }
            }
        });
    }

} 