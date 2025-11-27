package com.sf.schedule.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.schedule.model.dto.DynamicFormConfigDTO;
import com.sf.schedule.model.dto.QueryWaveProcessCenterDTO;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.form.model.dto.process.RollbackProcessNodeDTO;
import com.sf.form.model.dto.process.TransferProcessNodeDTO;
import com.sf.schedule.model.entity.BWaveProcess;
import com.sf.schedule.model.entity.BWaveProcessNode;
import com.sf.schedule.model.entity.DynamicFormMetadata;
import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import com.sf.form.model.vo.WaveProcessDataVO;
import com.sf.schedule.model.vo.WaveProcessDetailVO;
import com.sf.schedule.model.vo.WaveProcessNodeDetailVo;
import com.sf.schedule.model.vo.WaveProcessVO;
import com.sf.schedule.model.vo.WaveUserInfoVo;
import com.sf.schedule.service.IBWaveProcessNodeService;
import com.sf.schedule.service.IBWaveProcessService;
import com.sf.schedule.service.IDynamicDataService;
import com.sf.schedule.service.feign.SpaceFusionBasicFeignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * Wave流程控制器
 * 提供流程相关的API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/wave-process")
@SatPermission(apiDesc = "Wave流程控制器")
@RequiredArgsConstructor
public class WaveProcessController {

    @Autowired
    private final IBWaveProcessService waveProcessService;

    @Autowired
    private final IBWaveProcessNodeService waveProcessNodeService;

    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private final IDynamicDataService dynamicDataService;

    /**
     * 提交流程
     * 将前端筛选过的节点转换为流程和节点数据并保存
     *
     * @param submitDTO 流程提交数据
     * @return 流程ID
     */
/*    @PostMapping("/submit")
    public CommonResponse<Long> submitProcess(@RequestBody BWaveProcessSubmitDTO submitDTO) {
        log.info("接收到流程提交请求，标题：{}", submitDTO.getTitle());

        Long processId = waveProcessService.submitProcess(submitDTO);
        
        return CommonResponse.success(processId);
    }*/

    /**
     * 发起审批节点
     *
     * @param applyProcessNodeDTO 审批节点请求参数，包含节点ID和处理信息
     * @return 处理结果
     */
    @SatPermission(apiDesc = "发起审批节点")
    @PostMapping("/applyNode")
    public CommonResponse<String> applyNode(@RequestBody @Valid ApplyProcessNodeDTO applyProcessNodeDTO) {
        applyProcessNodeDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        // 开启审批，调用方式
        // waveProcessService.applyNode(ApplyProcessNodeDTO.complete(processNodes.getFirst().getId(), loginId));
        return waveProcessNodeService.applyNode(applyProcessNodeDTO);
    }

    /**
     * 节点转交
     */
    @SatPermission(apiDesc = "节点转交")
    @PostMapping("/transferNode")
    public CommonResponse<String> transferNode(@RequestBody @Valid TransferProcessNodeDTO transferProcessNodeDTO) {
        transferProcessNodeDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        return waveProcessNodeService.transferNode(transferProcessNodeDTO);
    }

    /**
     * 节点回退
     */
    @SatPermission(apiDesc = "节点回退")
    @PostMapping("/rollbackNode")
    public CommonResponse<String> rollbackNode(@RequestBody @Valid RollbackProcessNodeDTO rollbackProcessNodeDTO) {
        rollbackProcessNodeDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        return waveProcessNodeService.rollbackNode(rollbackProcessNodeDTO);
    }


    /**
     * 更新流程状态
     *
     * @param processId 流程ID
     * @param status 状态
     * @param handleSequence 处理节点序号
     * @return 操作结果
     */
/*    @PutMapping("/{processId}/status")
    public CommonResponse<Void> updateProcessStatus(@PathVariable Long processId, 
                                                   @RequestParam SfProcessStatusEnum status,
                                                   @RequestParam(required = false) Integer handleSequence) {
        log.info("更新流程状态，流程ID：{}，状态：{}，处理节点序号：{}", processId, status, handleSequence);
        
        waveProcessService.updateProcessStatus(processId, status, handleSequence);
        
        return CommonResponse.success();
    }*/

    /**
     * 审批中心
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页后的流程信息列表
     */
    @SatPermission(apiDesc = "审批中心-分页")
    @PostMapping("/centerPage")
    public CommonResponse<Page<WaveProcessVO>> centerPage(@RequestBody @Valid QueryWaveProcessCenterDTO queryDto) {
        queryDto.setLoginId(SpaceFusionStpUtil.getLoginId());
        // 获取用户基本信息映射，用于填充处理人详情
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        Page<WaveProcessVO> processPage = waveProcessService.centerPage(queryDto);
        processPage.getRecords().forEach(process -> {
            process.setSubmitUser(userBasicInfoVoMap.get(process.getCreateBy()));
            process.setCreateBy(null);
            process.setCardDataDTOS(JacksonUtil.jsonToList(process.getCardData(), CustomCardDataDTO.class));
            process.setCardData(null);
        });
        return CommonResponse.success(processPage);
    }

    /**
     * 待审批统计
     *
     * @return 分页后的流程信息列表
     */
    @SatPermission(apiDesc = "待审批统计",type = ApiTypeEnum.PUBLIC_API)
    @GetMapping("/handApplyCount")
    public CommonResponse<Integer> handApplyCount() {
        return CommonResponse.success(waveProcessService.handApplyCount(SpaceFusionStpUtil.getLoginId()));
    }

    /**
     * 获取流程详情
     * 包含流程基本信息、引用信息和所有节点的处理记录
     *
     * @param dataId 流程ID
     * @return 返回流程详情，包括：
     * - 流程引用信息（根据流程类型反序列化）
     * - 流程类型
     * - 节点处理记录列表，每个节点包含：
     * - 节点基本信息
     * - 处理人信息及处理时间
     */
    @SatPermission(apiDesc = "流程详情")
    @PostMapping("/detail")
    public CommonResponse<WaveProcessDetailVO> detail(@RequestParam(required = false) Long dataId, @RequestParam(required = false) Long refId) {
        // 获取流程基本信息
        BWaveProcess process =  waveProcessService.getDetail(dataId,refId);
        if (ObjectUtil.isNull(process)) {
            return CommonResponse.success(new WaveProcessDetailVO(
                    null
            ));
        }
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 初始化节点列表
        List<WaveProcessNodeDetailVo> nodeVoList = new ArrayList<>();

        boolean isCancel = SfProcessStatusEnum.REVOKED.equals(process.getProcessStatus()) ;
        // 获取用户基本信息映射，用于填充处理人详情
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        AtomicReference<Long> applyNode = new AtomicReference<>();
        AtomicReference<String> applyDesignNode = new AtomicReference<>();
        // 查询并组装节点处理记录
        waveProcessNodeService.lambdaQuery()
                .eq(BWaveProcessNode::getProcessId, process.getId())
                .orderByAsc(BWaveProcessNode::getSequence)  // 按节点序号升序排列
                .list()
                .stream()
                .collect(Collectors.groupingBy(BWaveProcessNode::getSequence))  // 按序号分组
                .forEach((seq, nodeList) -> {
                    // 生成节点VO对象
                    WaveProcessNodeDetailVo processNodeVo = WaveProcessNodeDetailVo.generateVO(nodeList.getFirst());
                    if(processNodeVo.getApplyType().equals(SfNodeApplyEnum.AND_APPLY)){
                        if(nodeList.stream().anyMatch(infoVo -> infoVo.getApprovalStatus().equals(SfProcessStatusEnum.REJECTED))){
                            nodeList.removeIf(infoVo -> !infoVo.getApprovalStatus().isOperate());
                            processNodeVo.setApprovalStatus(SfProcessStatusEnum.REJECTED);
                        }
                    }
                    //如果是或签，则需要判断是否已经处理过，如果已经处理过，则不显示该节点
                    if(processNodeVo.getApplyType().equals(SfNodeApplyEnum.OR_APPLY)){
                        if(nodeList.stream().anyMatch(infoVo -> infoVo.getApprovalStatus().isOperate())){
                            nodeList.removeIf(infoVo -> !infoVo.getApprovalStatus().isOperate());
                            processNodeVo.setApprovalStatus(nodeList.getFirst().getApprovalStatus());
                        }
                    }

                    // 填充每个处理人的信息
                    nodeList.forEach(processNode -> {
                        WaveUserInfoVo basicInfoVo = WaveUserInfoVo.copy(userBasicInfoVoMap.get(processNode.getUserId()));
                        basicInfoVo.setDescription(processNode.getDescription());
                        basicInfoVo.setHandleTime(processNode.getUpdateAt());  // 设置处理时间
                        basicInfoVo.setNodeId(processNode.getId());
                        processNodeVo.getHandleInfos().add(basicInfoVo);
                        if (SfProcessStatusEnum.IN_PROGRESS.equals(processNode.getApprovalStatus())) {
                            if(isCancel){
                                processNodeVo.setApprovalStatus(SfProcessStatusEnum.UN_START);
                                processNode.setApprovalStatus(SfProcessStatusEnum.UN_START);
                            }else if(loginId.equals(processNode.getUserId())){
                                applyNode.set(processNode.getId());
                                applyDesignNode.set(processNode.getCacheNodeId());
                            }
                        }
                        basicInfoVo.setNodeStatus(processNode.getApprovalStatus());
                    });
                    // 将处理记录按时间和处理人名称排序
                    processNodeVo.getHandleInfos().sort(Comparator.comparing(WaveUserInfoVo::getHandleTime, Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(WaveUserInfoVo::getNickname));
                    nodeVoList.add(processNodeVo);
                });

        // 获取流程引用信息
        Map<String, Object> refInfoMap = JacksonUtil.jsonToMap(process.getRefInfo(), String.class, Object.class);

        // 使用DynamicDataServiceImpl的parseFormConfig方法解析formMetadata
        if (ProcessBusTypeEnum.LOW_CODE_BUSINESS.equals(process.getBusType())) {
            // 将formMetadata转换为DynamicFormConfigDTO
            Object formMetadataObj = refInfoMap.get("formMetadata");
            DynamicFormMetadata dynamicFormMetadata = JacksonUtil.parseObject(
                    JacksonUtil.toJsonString(formMetadataObj),
                    DynamicFormMetadata.class
            );
            String formConfig = dynamicFormMetadata.getFormConfig();
            DynamicFormConfigDTO formConfigDTO = dynamicDataService.parseFormConfig(formConfig);
            Object subDataList = refInfoMap.get("subDataList");
            Object mainData = refInfoMap.get("mainData");
            // 转换mainData为Map<String, Object>
            Map<String, Object> mainDataMap = JacksonUtil.parseObject(
                    JacksonUtil.toJsonString(mainData),
                    Map.class
            );

            // 转换subDataList为Map<String, List<Map<String, Object>>>
            Map<String, List<Map<String, Object>>> subDataListMap = JacksonUtil.parseObject(
                    JacksonUtil.toJsonString(subDataList),
                    Map.class
            );
            Map<String, Object> mainDataMapResult = dynamicDataService.filterDeletedFieldData(mainDataMap, formConfigDTO, true);
            Map<String, List<Map<String, Object>>> subDataListMapResult = dynamicDataService.filterDeletedFieldSubData(subDataListMap, formConfigDTO);

            refInfoMap.put("mainData", mainDataMapResult);
            refInfoMap.put("subDataList", subDataListMapResult);
            refInfoMap.put("formMetadata", dynamicFormMetadata);
        }

        // 构造并返回流程详情VO
        // 将流程引用信息根据流程类型反序列化为对应的类
        return CommonResponse.success(new WaveProcessDetailVO(
                refInfoMap,
                nodeVoList, applyNode.get(), process.getProcessStatus()
                , userBasicInfoVoMap.get(process.getCreateBy())
                , applyDesignNode.get()
        ));
    }

    /**
     * 节点催办
     * 向指定节点的处理人发送催办通知
     *
     * @param nodeId 需要催办的节点ID
     * @return 催办结果
     */
    @SatPermission(apiDesc = "节点催一催")
    @PostMapping("/urgeNode")
    public CommonResponse<Integer> urgeNode(@RequestParam Long nodeId) {
        // 获取节点信息
        BWaveProcessNode processNode = waveProcessNodeService.getById(nodeId);
        // 验证节点是否存在且状态是否允许催办
        if (ObjectUtil.isNull(processNode)
                || processNode.getApprovalStatus().unHandle()) {
            return CommonResponse.errorID();
        }
        // 发送催办消息
        waveProcessNodeService.sendCardMessage(processNode.getProcessId(), processNode.getUserId());
        return CommonResponse.success();
    }

    /**
     * 按照流程idList查询流程信息
     */
    @SatPermission(apiDesc = "按照流程idList查询流程信息", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/queryProcessByIdList")
    public CommonResponse<List<WaveProcessDataVO>> queryProcessByIdList(@RequestBody List<Long> processIdList) {
        if(CollectionUtil.isEmpty(processIdList)){
            return CommonResponse.success(Collections.emptyList());
        }
        List<WaveProcessDataVO> processDataVOList = waveProcessService.lambdaQuery()
                .in(BWaveProcess::getId, processIdList)
                .select(BWaveProcess::getId, BWaveProcess::getProcessStatus)
                .list()
                .stream()
                .map(process -> new WaveProcessDataVO(process.getId(), process.getProcessStatus()))
                .collect(Collectors.toList());
        return CommonResponse.success(processDataVOList);
    }

    /**
     * 取消流程
     */
    @SatPermission(apiDesc = "取消流程")
    @PostMapping("/cancelProcess")
    public CommonResponse<?> cancelProcess(@RequestParam Long processId) {
        return waveProcessService.cancelProcess(processId);
    }

}
