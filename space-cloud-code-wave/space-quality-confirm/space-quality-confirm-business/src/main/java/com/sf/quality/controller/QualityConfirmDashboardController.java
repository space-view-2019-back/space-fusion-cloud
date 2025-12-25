package com.sf.quality.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.api.form.WaveProcessApi;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.form.model.vo.WaveProcessDataVO;
import com.sf.quality.model.dto.stat.QualityConfirmModelImplementationStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmOnlineModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmToBeCheckStatDTO;
import com.sf.quality.model.enums.ProcessPlanExecutionNodeStatusEnum;
import com.sf.quality.model.enums.ProcessPlanNodeApprovalStatusEnum;
import com.sf.quality.model.vo.stat.QualityConfirmModelImplementationStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmModelImplementationStatVO;
import com.sf.quality.model.vo.stat.QualityConfirmModelStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmModelStatVO;
import com.sf.quality.model.vo.stat.QualityConfirmOnlineModelStatMainVO;
import com.sf.quality.model.vo.stat.QualityConfirmOnlineModelStatVO;
import com.sf.quality.model.vo.stat.QualityConfirmToBeCheckStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmToBeCheckStatVO;
import com.sf.quality.service.IBWaveProcessPlanExecutionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 质量确认系统仪表盘
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/qualityConfirm/dashboard")
@RequiredArgsConstructor
@SatPermission(apiDesc = "质量确认系统仪表盘")
public class QualityConfirmDashboardController {

    @Autowired
    private IBWaveProcessPlanExecutionService waveProcessPlanExecutionService;

    @Autowired
    private WaveProcessApi waveProcessApi;

    /**
     * 线上型号情况统计
     */
    @PostMapping("/onlineModelStat")
    @SatPermission(apiDesc = "线上型号情况统计")
    public CommonResponse<QualityConfirmOnlineModelStatMainVO> onlineModelStat(@RequestBody @Valid QualityConfirmOnlineModelStatDTO dto) {
        List<QualityConfirmOnlineModelStatVO> qualityConfirmOnlineModelStatVOList = waveProcessPlanExecutionService.onlineModelStat(dto);
        QualityConfirmOnlineModelStatMainVO qualityConfirmOnlineModelStatMainVO = new QualityConfirmOnlineModelStatMainVO();
        qualityConfirmOnlineModelStatMainVO.setVoList(qualityConfirmOnlineModelStatVOList);
        if(CollectionUtil.isNotEmpty(qualityConfirmOnlineModelStatVOList)) {
            qualityConfirmOnlineModelStatMainVO.setTotalTableCount(qualityConfirmOnlineModelStatVOList.stream().mapToLong(QualityConfirmOnlineModelStatVO::getTargetTableCount).sum());
        }
        return CommonResponse.success(qualityConfirmOnlineModelStatMainVO);
    }

    /**
     * 型号情况统计
     */
    @PostMapping("/modelStat")
    @SatPermission(apiDesc = "型号情况统计")
    public CommonResponse<List<QualityConfirmModelStatVO>> modelStat(@RequestBody @Valid QualityConfirmModelStatDTO dto) {
        List<QualityConfirmModelStatOriginDataVO> originDataList = waveProcessPlanExecutionService.modelStat(dto);
        if(CollectionUtil.isEmpty(originDataList)){
            return CommonResponse.success();
        }
        // processPlanId对应processPlanName的Map
        Map<Long, String> processPlanIdNameMap = originDataList.stream()
            .collect(Collectors.toMap(
                QualityConfirmModelStatOriginDataVO::getProcessPlanDefinitionId,
                QualityConfirmModelStatOriginDataVO::getProcessPlanName,
                (existing, replacement) -> existing // 如果有重复键，保留第一个值
            ));
        // processPlanExecutionId对应executionTitle的Map
        Map<Long, String> processPlanExecutionIdTitleMap = originDataList.stream()
                .collect(Collectors.toMap(
                        QualityConfirmModelStatOriginDataVO::getProcessPlanExecutionId,
                        QualityConfirmModelStatOriginDataVO::getExecutionTitle,
                        (existing, replacement) -> existing // 如果有重复键，保留第一个值
                ));
        // 获取所有是SUBMIT_SUCCESS但是whetherStartProcess是true的流程id
        List<Long> submitProcessIdList = originDataList.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.TRUE.equals(originData.getWhetherStartProcess())).map(QualityConfirmModelStatOriginDataVO::getWaveProcessId).distinct().collect(Collectors.toList());
        // 查询流程状态
        Map<Long, WaveProcessDataVO> waveProcessDataVOMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(submitProcessIdList)){
            try {
                CommonResponse<List<WaveProcessDataVO>> queryProcessByIdListResp = waveProcessApi.queryProcessByIdList(submitProcessIdList);
                if (queryProcessByIdListResp.isStatus() && CollectionUtil.isNotEmpty(queryProcessByIdListResp.getInfo())) {
                    waveProcessDataVOMap.putAll(
                            queryProcessByIdListResp.getInfo().stream()
                                    .collect(Collectors.toMap(WaveProcessDataVO::getId, vo -> vo))
                    );
                }
            } catch (Exception e) {
                log.error("查询流程状态失败", e);
                throw new InvalidParamException("查询流程状态失败");
            }
        }

        List<QualityConfirmModelStatVO> qualityConfirmModelStatVOList = new ArrayList<>();
        // processPlanId_processPlanExecutionId对应QualityConfirmModelStatOriginDataVOList的Map
        Map<String, List<QualityConfirmModelStatOriginDataVO>> processPlanIdProcessPlanExecutionIdMap = originDataList.stream().collect(Collectors.groupingBy(originData -> originData.getProcessPlanDefinitionId() + "_" + originData.getProcessPlanExecutionId()));
        processPlanIdProcessPlanExecutionIdMap.forEach((processPlanIdProcessPlanExecutionId, originDataListIn) -> {
            // 计算planExecutionNodeStatus是RELEASE_SUCCESS的数量
            long onlyReleaseCollectingCount= originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.RELEASE_SUCCESS.equals(originData.getPlanExecutionNodeStatus())).count();
            // 计算planExecutionNodeStatus是SUBMIT_SUCCESS但是whetherStartProcess是false并且targetFormDataMainId是null的数量
//            long onlyTableButNotSubmit = originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.FALSE.equals(originData.getWhetherStartProcess()) && originData.getTargetFormDataMainId() == null).count();
            // 计算planExecutionNodeStatus是SUBMIT_SUCCESS但是whetherStartProcess是false并且targetFormDataMainId不是null的数量
            long onlyTableButSubmit = originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.FALSE.equals(originData.getWhetherStartProcess()) && originData.getTargetFormDataMainId() != null).count();

            long allCompletedCount = 0L;
            long allCollectingCount = 0L;
            // 原子类Long
            AtomicLong completedCountAtomicProcess = new AtomicLong();
            AtomicLong collectingCountAtomicProcess = new AtomicLong();
            originDataListIn.forEach(originData -> {
                // 开启了流程：需要检查流程状态
                if (ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) &&
                        Boolean.TRUE.equals(originData.getWhetherStartProcess()) && originData.getWaveProcessId() != null) {
                    WaveProcessDataVO waveProcessDataVO = waveProcessDataVOMap.get(originData.getWaveProcessId());
                    if (waveProcessDataVO != null) {
                        if(SfProcessStatusEnum.COMPLETED.equals(waveProcessDataVO.getProcessStatus())){
                            completedCountAtomicProcess.incrementAndGet();
                        }else{
                            collectingCountAtomicProcess.incrementAndGet();
                        }
                    }
                }
            });
            allCompletedCount = onlyTableButSubmit + completedCountAtomicProcess.get();
            allCollectingCount = onlyReleaseCollectingCount + collectingCountAtomicProcess.get();
            // 组装QualityConfirmModelStatVO
            QualityConfirmModelStatVO qualityConfirmModelStatVO = new QualityConfirmModelStatVO();
            String[] splitId = processPlanIdProcessPlanExecutionId.split("_");
            qualityConfirmModelStatVO.setProcessPlanId(Long.valueOf(splitId[0]));
            qualityConfirmModelStatVO.setProcessPlanName(processPlanIdNameMap.get(Long.valueOf(splitId[0])));
            qualityConfirmModelStatVO.setProcessPlanExecutionId(Long.valueOf(splitId[1]));
            qualityConfirmModelStatVO.setExecutionTitle(processPlanExecutionIdTitleMap.get(Long.valueOf(splitId[1])));
            qualityConfirmModelStatVO.setCollectingFormCount(allCollectingCount);
            qualityConfirmModelStatVO.setCompletedFormCount(allCompletedCount);
            qualityConfirmModelStatVOList.add(qualityConfirmModelStatVO);
        });
        return CommonResponse.success(qualityConfirmModelStatVOList);
    }

    /**
     * 待检查统计
     * @param dto
     * @return
     */
    @PostMapping("/toBeCheckStat")
    @SatPermission(apiDesc = "待检查统计")
    public CommonResponse<List<QualityConfirmToBeCheckStatVO>> toBeCheckStat(@RequestBody @Valid QualityConfirmToBeCheckStatDTO dto){
        List<QualityConfirmToBeCheckStatOriginDataVO> originDataList = waveProcessPlanExecutionService.toBeCheckStat(dto);
        if(CollectionUtil.isEmpty(originDataList)){
            return CommonResponse.success();
        }
        // processPlanId对应processPlanName的Map
        Map<Long, String> processPlanIdNameMap = originDataList.stream()
                .collect(Collectors.toMap(
                        QualityConfirmToBeCheckStatOriginDataVO::getProcessPlanDefinitionId,
                        QualityConfirmToBeCheckStatOriginDataVO::getProcessPlanName,
                        (existing, replacement) -> existing // 如果有重复键，保留第一个值
                ));
        // processPlanExecutionId对应executionTitle的Map
        Map<Long, String> processPlanExecutionIdTitleMap = originDataList.stream()
                .collect(Collectors.toMap(
                        QualityConfirmToBeCheckStatOriginDataVO::getProcessPlanExecutionId,
                        QualityConfirmToBeCheckStatOriginDataVO::getExecutionTitle,
                        (existing, replacement) -> existing // 如果有重复键，保留第一个值
                ));
        // 获取所有是SUBMIT_SUCCESS但是whetherStartProcess是true的流程id
        List<Long> submitProcessIdList = originDataList.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.TRUE.equals(originData.getWhetherStartProcess())).map(QualityConfirmToBeCheckStatOriginDataVO::getWaveProcessId).distinct().collect(Collectors.toList());
        // 查询流程状态
        Map<Long, WaveProcessDataVO> waveProcessDataVOMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(submitProcessIdList)){
            try {
                CommonResponse<List<WaveProcessDataVO>> queryProcessByIdListResp = waveProcessApi.queryProcessByIdList(submitProcessIdList);
                if (queryProcessByIdListResp.isStatus() && CollectionUtil.isNotEmpty(queryProcessByIdListResp.getInfo())) {
                    waveProcessDataVOMap.putAll(
                            queryProcessByIdListResp.getInfo().stream()
                                    .collect(Collectors.toMap(WaveProcessDataVO::getId, vo -> vo))
                    );
                }
            } catch (Exception e) {
                log.error("查询流程状态失败", e);
                throw new InvalidParamException("查询流程状态失败");
            }
        }

        List<QualityConfirmToBeCheckStatVO> qualityConfirmModelStatVOList = new ArrayList<>();
        // processPlanId_processPlanExecutionId对应QualityConfirmModelStatOriginDataVOList的Map
        Map<String, List<QualityConfirmToBeCheckStatOriginDataVO>> processPlanIdProcessPlanExecutionIdMap = originDataList.stream().collect(Collectors.groupingBy(originData -> originData.getProcessPlanDefinitionId() + "_" + originData.getProcessPlanExecutionId()));
        processPlanIdProcessPlanExecutionIdMap.forEach((processPlanIdProcessPlanExecutionId, originDataListIn) -> {
            // 计算planExecutionNodeStatus是RELEASE_SUCCESS的数量
            long onlyReleaseCollectingCount= originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.RELEASE_SUCCESS.equals(originData.getPlanExecutionNodeStatus())).count();
            // 计算planExecutionNodeStatus是SUBMIT_SUCCESS但是whetherStartProcess是false并且targetFormDataMainId是null的数量
//            long onlyTableButNotSubmit = originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.FALSE.equals(originData.getWhetherStartProcess()) && originData.getTargetFormDataMainId() == null).count();
            // 计算planExecutionNodeStatus是SUBMIT_SUCCESS但是whetherStartProcess是false并且targetFormDataMainId不是null的数量
            long onlyTableButSubmit = originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.FALSE.equals(originData.getWhetherStartProcess()) && originData.getTargetFormDataMainId() != null).count();

            long allCompletedCount = 0L;
            long allCollectingCount = 0L;
            // 原子类Long
            AtomicLong completedCountAtomicProcess = new AtomicLong();
            AtomicLong collectingCountAtomicProcess = new AtomicLong();
            originDataListIn.forEach(originData -> {
                // 开启了流程：需要检查流程状态
                if (ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) &&
                        Boolean.TRUE.equals(originData.getWhetherStartProcess()) && originData.getWaveProcessId() != null) {
                    WaveProcessDataVO waveProcessDataVO = waveProcessDataVOMap.get(originData.getWaveProcessId());
                    if (waveProcessDataVO != null) {
                        if(SfProcessStatusEnum.COMPLETED.equals(waveProcessDataVO.getProcessStatus())){
                            completedCountAtomicProcess.incrementAndGet();
                        }else{
                            collectingCountAtomicProcess.incrementAndGet();
                        }
                    }
                }
            });
            allCompletedCount = onlyTableButSubmit + completedCountAtomicProcess.get();
            allCollectingCount = onlyReleaseCollectingCount + collectingCountAtomicProcess.get();
            // 组装QualityConfirmModelStatVO
            QualityConfirmToBeCheckStatVO qualityConfirmToBeCheckStatVO = new QualityConfirmToBeCheckStatVO();
            String[] splitId = processPlanIdProcessPlanExecutionId.split("_");
            qualityConfirmToBeCheckStatVO.setProcessPlanId(Long.valueOf(splitId[0]));
            qualityConfirmToBeCheckStatVO.setProcessPlanName(processPlanIdNameMap.get(Long.valueOf(splitId[0])));
            qualityConfirmToBeCheckStatVO.setProcessPlanExecutionId(Long.valueOf(splitId[1]));
            qualityConfirmToBeCheckStatVO.setExecutionTitle(processPlanExecutionIdTitleMap.get(Long.valueOf(splitId[1])));
            qualityConfirmToBeCheckStatVO.setCollectingFormCount(allCollectingCount);
            qualityConfirmToBeCheckStatVO.setCompletedFormCount(allCompletedCount);
            qualityConfirmToBeCheckStatVO.setApprovalStatus(allCompletedCount == originDataListIn.size() ? ProcessPlanNodeApprovalStatusEnum.COMPLETED : ProcessPlanNodeApprovalStatusEnum.NOT_APPROVED);

            qualityConfirmModelStatVOList.add(qualityConfirmToBeCheckStatVO);
        });
        return CommonResponse.success(qualityConfirmModelStatVOList);
    }

    /**
     * 型号实施情况统计
     */
    @PostMapping("/modelImplementationStat")
    @SatPermission(apiDesc = "型号实施情况统计")
    public CommonResponse<List<QualityConfirmModelImplementationStatVO>> modelImplementationStat(@RequestBody @Valid QualityConfirmModelImplementationStatDTO dto) {
        List<QualityConfirmModelImplementationStatOriginDataVO> originDataList = waveProcessPlanExecutionService.modelImplementationStat(dto);
        if(CollectionUtil.isEmpty(originDataList)){
            return CommonResponse.success();
        }
        // processPlanId对应processPlanName的Map
        Map<Long, String> processPlanIdNameMap = originDataList.stream()
                .collect(Collectors.toMap(
                        QualityConfirmModelImplementationStatOriginDataVO::getProcessPlanDefinitionId,
                        QualityConfirmModelImplementationStatOriginDataVO::getProcessPlanName,
                        (existing, replacement) -> existing // 如果有重复键，保留第一个值
                ));
        // processPlanExecutionId对应executionTitle的Map
        Map<Long, String> processPlanExecutionIdTitleMap = originDataList.stream()
                .collect(Collectors.toMap(
                        QualityConfirmModelImplementationStatOriginDataVO::getProcessPlanExecutionId,
                        QualityConfirmModelImplementationStatOriginDataVO::getExecutionTitle,
                        (existing, replacement) -> existing // 如果有重复键，保留第一个值
                ));
        // 获取所有是SUBMIT_SUCCESS但是whetherStartProcess是true的流程id
        List<Long> submitProcessIdList = originDataList.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.TRUE.equals(originData.getWhetherStartProcess())).map(QualityConfirmModelImplementationStatOriginDataVO::getWaveProcessId).distinct().collect(Collectors.toList());
        // 查询流程状态
        Map<Long, WaveProcessDataVO> waveProcessDataVOMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(submitProcessIdList)){
            try {
                CommonResponse<List<WaveProcessDataVO>> queryProcessByIdListResp = waveProcessApi.queryProcessByIdList(submitProcessIdList);
                if (queryProcessByIdListResp.isStatus() && CollectionUtil.isNotEmpty(queryProcessByIdListResp.getInfo())) {
                    waveProcessDataVOMap.putAll(
                            queryProcessByIdListResp.getInfo().stream()
                                    .collect(Collectors.toMap(WaveProcessDataVO::getId, vo -> vo))
                    );
                }
            } catch (Exception e) {
                log.error("查询流程状态失败", e);
                throw new InvalidParamException("查询流程状态失败");
            }
        }

        List<QualityConfirmModelImplementationStatVO> qualityConfirmModelImplementationStatVOList = new ArrayList<>();
        // processPlanId_processPlanExecutionId对应QualityConfirmModelStatOriginDataVOList的Map
        Map<String, List<QualityConfirmModelImplementationStatOriginDataVO>> processPlanIdProcessPlanExecutionIdMap = originDataList.stream().collect(Collectors.groupingBy(originData -> originData.getProcessPlanDefinitionId() + "_" + originData.getProcessPlanExecutionId()));
        processPlanIdProcessPlanExecutionIdMap.forEach((processPlanIdProcessPlanExecutionId, originDataListIn) -> {
            // 计算planExecutionNodeStatus是RELEASE_SUCCESS的数量
            long onlyReleaseCollectingCount= originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.RELEASE_SUCCESS.equals(originData.getPlanExecutionNodeStatus())).count();
            // 计算planExecutionNodeStatus是SUBMIT_SUCCESS但是whetherStartProcess是false并且targetFormDataMainId是null的数量
//            long onlyTableButNotSubmit = originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.FALSE.equals(originData.getWhetherStartProcess()) && originData.getTargetFormDataMainId() == null).count();
            // 计算planExecutionNodeStatus是SUBMIT_SUCCESS但是whetherStartProcess是false并且targetFormDataMainId不是null的数量
            long onlyTableButSubmit = originDataListIn.stream().filter(originData -> ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) && Boolean.FALSE.equals(originData.getWhetherStartProcess()) && originData.getTargetFormDataMainId() != null).count();

            long allCompletedCount = 0L;
            long allCollectingCount = 0L;
            // 原子类Long
            AtomicLong completedCountAtomicProcess = new AtomicLong();
            AtomicLong collectingCountAtomicProcess = new AtomicLong();
            originDataListIn.forEach(originData -> {
                // 开启了流程：需要检查流程状态
                if (ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus()) &&
                        Boolean.TRUE.equals(originData.getWhetherStartProcess()) && originData.getWaveProcessId() != null) {
                    WaveProcessDataVO waveProcessDataVO = waveProcessDataVOMap.get(originData.getWaveProcessId());
                    if (waveProcessDataVO != null) {
                        if(SfProcessStatusEnum.COMPLETED.equals(waveProcessDataVO.getProcessStatus())){
                            completedCountAtomicProcess.incrementAndGet();
                        }else{
                            collectingCountAtomicProcess.incrementAndGet();
                        }
                    }
                }
            });
            allCompletedCount = onlyTableButSubmit + completedCountAtomicProcess.get();
            allCollectingCount = onlyReleaseCollectingCount + collectingCountAtomicProcess.get();
            // 组装QualityConfirmModelStatVO
            QualityConfirmModelImplementationStatVO qualityConfirmModelImplementationStatVO = new QualityConfirmModelImplementationStatVO();
            String[] splitId = processPlanIdProcessPlanExecutionId.split("_");
            qualityConfirmModelImplementationStatVO.setProcessPlanId(Long.valueOf(splitId[0]));
            qualityConfirmModelImplementationStatVO.setProcessPlanName(processPlanIdNameMap.get(Long.valueOf(splitId[0])));
            qualityConfirmModelImplementationStatVO.setProcessPlanExecutionId(Long.valueOf(splitId[1]));
            qualityConfirmModelImplementationStatVO.setExecutionTitle(processPlanExecutionIdTitleMap.get(Long.valueOf(splitId[1])));
            qualityConfirmModelImplementationStatVO.setCollectingFormCount(allCollectingCount);
            qualityConfirmModelImplementationStatVO.setCompletedFormCount(allCompletedCount);
            qualityConfirmModelImplementationStatVO.setTotalFormCount(Long.valueOf(originDataListIn.size()));
            qualityConfirmModelImplementationStatVO.setApprovalStatus(allCompletedCount == originDataListIn.size() ? ProcessPlanNodeApprovalStatusEnum.COMPLETED : ProcessPlanNodeApprovalStatusEnum.NOT_APPROVED);

            // 计算节点总数
            long totalNodeCount = originDataListIn.stream().map(QualityConfirmModelImplementationStatOriginDataVO::getProcessPlanNodeId).distinct().count();
            // 计算已完成的节点数
            long completedNodeCount = originDataListIn.stream()
                    .filter(originData -> {
                        if (ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus())
                                && Boolean.FALSE.equals(originData.getWhetherStartProcess()) && originData.getTargetFormDataMainId() != null) {
                            return true;
                        }
                        if (ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(originData.getPlanExecutionNodeStatus())
                                && Boolean.TRUE.equals(originData.getWhetherStartProcess())
                                && originData.getWaveProcessId() != null) {
                            WaveProcessDataVO waveProcessDataVO = waveProcessDataVOMap.get(originData.getWaveProcessId());
                            return waveProcessDataVO != null && SfProcessStatusEnum.COMPLETED.equals(waveProcessDataVO.getProcessStatus());
                        }
                        return false;
                    })
                    .map(QualityConfirmModelImplementationStatOriginDataVO::getProcessPlanNodeId)
                    .distinct()
                    .count();
            qualityConfirmModelImplementationStatVO.setTotalNodeCount(totalNodeCount);
            qualityConfirmModelImplementationStatVO.setCompletedNodeCount(completedNodeCount);
            qualityConfirmModelImplementationStatVOList.add(qualityConfirmModelImplementationStatVO);
        });
        return CommonResponse.success(qualityConfirmModelImplementationStatVOList);
    }

}
