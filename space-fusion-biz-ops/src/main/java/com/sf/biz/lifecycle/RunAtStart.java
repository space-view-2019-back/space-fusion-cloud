package com.sf.biz.lifecycle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.constant.SfBizDictGlobalConstant;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RDataProcess;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.vo.third.ThirdModelVo;
import com.sf.biz.service.*;
import com.sf.biz.service.feign.SpaceFusionProductionPlanningFeignService;
import com.sf.biz.util.DingDingUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import com.taobao.api.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IBDingProcessInstancesService dingProcessInstancesService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private SpaceFusionProductionPlanningFeignService spaceFusionProductionPlanningFeignService;


    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IBDataVersionService dataVersionService;

    @Autowired
    private IRDataProcessService processService;

    @Override
    public void run(ApplicationArguments args) throws ApiException {
        log.info("应用启动完成，钉钉流程定时任务已启用");
        log.info("脚本1：每5分钟同步钉钉流程实例列表");
        log.info("脚本2：每3分钟更新钉钉流程实例状态");
        log.info("脚本3：定时同步型号信息");
//        syncProcessInstances();
        syncModelInfo();
//        syncAllProcessInstances();
    }

    /**
     * 脚本1：定时获取钉钉流程实例列表
     * 每5分钟执行一次，爬取钉钉流程实例列表并入库
     */
    @Scheduled(fixedRate = 5 * 60 * 1000) // 5分钟
    public void syncProcessInstances() {
        syncProcessInstances(LocalDateTime.now());
    }

    private void syncAllProcessInstances() {
        LocalDateTime localDate = LocalDateTimeUtil.parse("2025-01-01 00:00:00", DatePattern.NORM_DATETIME_PATTERN);
        while (localDate.getYear() < 2026) {
            syncProcessInstances(localDate);
            localDate = localDate.plusMonths(1);
        }
    }

    private void syncProcessInstances(LocalDateTime endTime) {
        LocalDateTime startTime = endTime.minusDays(3);
        log.info("开始同步钉钉流程实例列表... {} 至 {}",startTime,endTime);
        Map<String, String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class, String.class);
        processCodeMap.forEach((processName, processCode) -> {
            try {
                syncProcessInstances(processName, processCode, startTime, endTime);
            } catch (Exception e) {
                log.error("同步钉钉流程实例列表失败: {}", e.getMessage(), e);
            }
        });
    }

    @Scheduled(cron = "0 30 9 * * ?")
    public void syncModelInfo() {
        log.info("开始同步型号信息...");
        Page<VueSelectVO> page = new Page<>(1, 1000);
        try {
            CommonResponse<List<ThirdModelVo>> retInfo = spaceFusionProductionPlanningFeignService.modelList(page);
            if (retInfo.isStatus()) {
                Set<Long> dataIds = projectsService.lambdaQuery()
                        .eq(BProjects::isFromSync, true).list().stream().map(BProjects::getId).collect(Collectors.toSet());
                List<BProjects> projectsList = retInfo.getInfo().stream()
                        .filter(item -> !dataIds.contains(item.getId())).map(ThirdModelVo::transEty).toList();
                if (CollectionUtil.isNotEmpty(projectsList)) {
                    projectsService.saveBatch(projectsList);
                    dataVersionService.saveBatch( projectsList.stream().map(item-> BDataVersion.createVersionEty(item,item.getVersionId(),DataVersionEnum.PROJECT_INFO,item.getId())).toList());
                    processService.saveBatch(projectsList.stream().map(item-> RDataProcess.createCompletedEty(item.getRequestId(),item.getId())).toList());
                }
            }
        } catch (Exception e) {
           throw new InvalidParamException(e.getMessage());
        }
    }

    /**
     * 脚本2：定时更新钉钉流程明细
     * 每3分钟执行一次，更新已完成状态的流程实例
     */
    @Scheduled(fixedRate = 6 * 60 * 1000) // 3分钟
    public void updateProcessInstances() {
        try {
            log.info("开始更新钉钉流程实例状态...");
            // 查询所有未完成的流程实例
            List<BDingProcessInstances> incompleteInstances = dingProcessInstancesService.lambdaQuery()
                    .eq(BDingProcessInstances::getStatus, DingDingUtil.PROCESS_STATUS_RUNNING).list();
            if (CollectionUtil.isEmpty(incompleteInstances)) {
                log.info("没有需要更新的流程实例");
                return;
            }
            log.info("发现 {} 个需要更新的流程实例", incompleteInstances.size());
            // 逐个更新流程实例状态
            for (BDingProcessInstances instance : incompleteInstances) {
                try {
                    dingProcessInstancesService.updateProcessInstanceStatus(instance);
                } catch (Exception e) {
                    log.error("更新流程实例 {} 状态失败: {}", instance.getProcessInstanceId(), e.getMessage(), e);
                }
            }

            log.info("流程实例状态更新完成");

        } catch (Exception e) {
            log.error("更新钉钉流程实例状态失败: {}", e.getMessage(), e);
        }
    }

    public void syncProcessInstances(String processName, String processCode, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("获取【{}】 {} 至 {} 的实例 ", processName, startTime,endTime);
        // 调用钉钉API获取流程实例列表
        List<String> processInstanceIds = DingDingUtil.dingUtil.getWorkflowList(processCode, startTime, endTime);

        if (CollectionUtil.isEmpty(processInstanceIds)) {
            log.info("未获取到【{}】新的流程实例", processName);
            return;
        }
        log.info("{} 获取到【{}】 个流程实例ID", processName, processInstanceIds.size());
        // 批量检查已存在的实例ID
        List<String> existingIds = dingProcessInstancesService.listObjs(
                new LambdaQueryWrapper<BDingProcessInstances>()
                        .select(BDingProcessInstances::getProcessInstanceId)
                        .in(BDingProcessInstances::getProcessInstanceId, processInstanceIds),
                obj -> (String) obj
        );
        // 过滤出不存在的实例ID
        List<String> newInstanceIds = processInstanceIds.stream()
                .filter(id -> !existingIds.contains(id))
                .toList();

        if (CollectionUtil.isEmpty(newInstanceIds)) {
            log.info("所有流程实例已存在，无需重复入库");
            return;
        }
        log.info("【{}】发现 {} 个新的流程实例，开始获取详情并入库", processName, newInstanceIds.size());
        // 逐个获取流程实例详情并入库
        for (String instanceId : newInstanceIds) {
            try {
                syncProcessInstanceDetail(processCode, instanceId);
            } catch (Exception e) {
                log.error("同步流程实例 {} 失败: {}", instanceId, e.getMessage(), e);
            }
        }
        log.info("【{}】流程实例同步完成", processName);
    }

    /**
     * 同步单个流程实例详情
     *
     * @param instanceId 流程实例ID
     */
    private void syncProcessInstanceDetail(String processCode, String instanceId) {
        try {
            // 调用钉钉API获取流程实例详情
            var processDetail = DingDingUtil.dingUtil.getProcessInstance(instanceId);
            if (processDetail == null) {
                log.warn("获取流程实例 {} 详情失败", instanceId);
                return;
            }
            // 保存到数据库
            dingProcessInstancesService.saveData(processCode, instanceId, processDetail);
            log.info("成功同步流程实例: {} - {}", instanceId, processDetail.getTitle());
        } catch (Exception e) {
            log.error("同步流程实例详情失败: {}", instanceId, e);
        }
    }


}
