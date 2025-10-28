package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.dto.process.QueryProcessCenterDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.dto.process.RestCallDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.ProcessNodeDetailVo;
import com.ht.cloud.model.vo.ProcessVo;
import com.ht.cloud.model.vo.UserInfoVo;
import com.ht.cloud.model.vo.ding.DingProcessVo;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 审批流程管理控制器
 * 处理流程审批相关的请求，包括发起审批、查询、取消和删除等操作
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "流程管理")
@RequestMapping("/process")
public class ProcessController {
    /**
     * 流程服务
     */
    @Autowired
    private IBProcessService processService;
    /**
     * 流程节点服务
     */
    @Autowired
    private IRProcessNodeService processNodeService;


    @Autowired
    private IBProcessTemplateService processTemplateService;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 发起审批节点
     *
     * @param applyProcessNodeDTO 审批节点请求参数，包含节点ID和处理信息
     * @return 处理结果
     */
    @SatPermission(apiDesc = "发起审批")
    @PostMapping("/applyNode")
    public CommonResponse<?> applyNode(@RequestBody @Valid ApplyProcessNodeDTO applyProcessNodeDTO) {
        processNodeService.applyNode(applyProcessNodeDTO);
        return CommonResponse.success();
    }


    /**
     * 分页查询流程信息
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页后的流程信息列表
     */
    @SatPermission(apiDesc = "公文查询-分页")
    @PostMapping("/listPage")
    public CommonResponse<Page<BProcess>> listPage(@RequestBody @Valid QueryProcessDTO queryDto) {
        if (ObjectUtil.isNotNull(queryDto.getTemplateType())) {
            BProcessTemplate processTemplate = processTemplateService.lambdaQuery().eq(BProcessTemplate::getSystemId, queryDto.getSystemId())
                    .eq(BProcessTemplate::getType, queryDto.getTemplateType()).last(SfCoreSystemGlobalConstant.LAST_ONE).one();
            if (ObjectUtil.isNull(processTemplate)) {
                return CommonResponse.errorID();
            }
            queryDto.setTemplateId(processTemplate.getId());
        }
        if (ObjectUtil.isNull(queryDto.getTemplateId())) {
            return CommonResponse.error("模板参数异常");
        }
        queryDto.setLoginId(SpaceFusionStpUtil.getLoginId());
        // 获取用户基本信息映射，用于填充处理人详情
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        Page<BProcess> processPage = processService.listPage(queryDto);
        processPage.getRecords().forEach(process -> {
            process.setSubmitUser(userBasicInfoVoMap.get(process.getCreateBy()));
            process.setCreateBy(null);
        });
        return CommonResponse.success(processPage);
    }

    /**
     * 取消流程
     * 将流程状态更新为已撤销，并重置处理序号
     *
     * @param dataId 流程ID
     * @return 处理结果
     */
    @SatPermission(apiDesc = "流程取消")
    @PostMapping("/cancel")
    public CommonResponse<?> cancel(@RequestParam Long dataId) {
        //限定本人取消
        long count = processService.lambdaQuery()
                .eq(BProcess::getId, dataId)
                .eq(BProcess::getCreateBy, SpaceFusionStpUtil.getLoginId())
                .notIn(BProcess::getProcessStatus, Arrays.asList(ProcessStatusEnum.REVOKED,ProcessStatusEnum.REJECTED) )
                .count();
        if (count != 1) {
            return CommonResponse.errorID();
        }
        // 需要撤销会议数据
        processService.cancel(dataId, Boolean.TRUE);
        return CommonResponse.success();
    }


    @SatPermission(apiDesc = "test")
    @PostMapping("/test")
    public CommonResponse<?> test(@RequestParam Long dataId,@RequestParam ProcessStatusEnum status) {
        processNodeService.handleCallBack(processService.getById(dataId),status);
        return CommonResponse.success();
    }

    /**
     * 删除流程
     * 同时删除流程主表和节点表中的相关数据
     *
     * @param dataId 流程ID
     * @return 处理结果
     */
    @SatPermission(apiDesc = "流程删除")
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestParam Long dataId) {
        processService.lambdaUpdate().eq(BProcess::getId, dataId).remove();
        processNodeService.lambdaUpdate().eq(RProcessNode::getId, dataId).remove();
        // TODO: 发送钉钉卡片通知
        return CommonResponse.success();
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
    public CommonResponse<ProcessVo> detail(@RequestParam(required = false) Long dataId, @RequestParam(required = false) Long refId) {
        // 获取流程基本信息
        BProcess process =  processService.getDetail(dataId,refId);
        if (ObjectUtil.isNull(process)) {
            BMeeting bMeeting =  meetingService.lambdaQuery()
                    .and(item ->
                            item.eq(BMeeting::getId, dataId).or().eq(BMeeting::getId, refId)
                    )  .last(SfCoreSystemGlobalConstant.LAST_ONE).one();
            return CommonResponse.success(new ProcessVo(
                    bMeeting,
                    TemplateTypeEnum.MEETING
            ));
        }
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 初始化节点列表
        List<ProcessNodeDetailVo> nodeVoList = new ArrayList<>();

        boolean isCancel = ProcessStatusEnum.REVOKED.equals(process.getProcessStatus()) ;
        // 获取用户基本信息映射，用于填充处理人详情
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        AtomicReference<Long> applyNode = new AtomicReference<>();
        // 查询并组装节点处理记录
        processNodeService.lambdaQuery()
                .eq(RProcessNode::getProcessId, process.getId())
                .orderByAsc(RProcessNode::getSequence)  // 按节点序号升序排列
                .list()
                .stream()
                .collect(Collectors.groupingBy(RProcessNode::getSequence))  // 按序号分组
                .forEach((seq, nodeList) -> {
                    // 生成节点VO对象
                    ProcessNodeDetailVo processNodeVo = ProcessNodeDetailVo.generateVO(nodeList.getFirst());
                    if(processNodeVo.getApplyType().equals(SfNodeApplyEnum.AND_APPLY)){
                        if(nodeList.stream().anyMatch(infoVo -> infoVo.getNodeStatus().equals(ProcessStatusEnum.REJECTED))){
                            nodeList.removeIf(infoVo -> !infoVo.getNodeStatus().isOperate());
                            processNodeVo.setNodeStatus(ProcessStatusEnum.REJECTED);
                        }
                    }
                    //如果是或签，则需要判断是否已经处理过，如果已经处理过，则不显示该节点
                    if(processNodeVo.getApplyType().equals(SfNodeApplyEnum.OR_APPLY)){
                        if(nodeList.stream().anyMatch(infoVo -> infoVo.getNodeStatus().isOperate())){
                            nodeList.removeIf(infoVo -> !infoVo.getNodeStatus().isOperate());
                            processNodeVo.setNodeStatus(nodeList.getFirst().getNodeStatus());
                        }
                    }

                    // 填充每个处理人的信息
                    nodeList.forEach(processNode -> {
                        UserInfoVo basicInfoVo = UserInfoVo.copy(userBasicInfoVoMap.get(processNode.getHandleBy()));
                        basicInfoVo.setDescription(processNode.getDescription());
                        basicInfoVo.setHandleTime(processNode.getHandleAt());  // 设置处理时间
                        basicInfoVo.setNodeId(processNode.getId());
                        processNodeVo.getHandleInfos().add(basicInfoVo);
                        if (ProcessStatusEnum.IN_PROGRESS.equals(processNode.getNodeStatus())) {
                            if(isCancel){
                                processNodeVo.setNodeStatus(ProcessStatusEnum.UN_START);
                                processNode.setNodeStatus(ProcessStatusEnum.UN_START);
                            }else if(loginId.equals(processNode.getHandleBy())){
                                applyNode.set(processNode.getId());
                            }
                        }
                        basicInfoVo.setNodeStatus(processNode.getNodeStatus());
                    });
                    // 将处理记录按时间和处理人名称排序
                    processNodeVo.getHandleInfos().sort(Comparator.comparing(UserInfoVo::getHandleTime, Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(UserInfoVo::getNickname));
                    nodeVoList.add(processNodeVo);
                });
        // 构造并返回流程详情VO
        // 将流程引用信息根据流程类型反序列化为对应的类

        return CommonResponse.success(new ProcessVo(
                JacksonUtil.jsonToMap(process.getRefInfo(), String.class,Object.class),
                process.getType(),
                processTemplateService.getById(process.getTemplateId()).getSubType(),
                nodeVoList, applyNode.get(), process.getProcessStatus()
                , userBasicInfoVoMap.get(process.getCreateBy())
        ));
    }

    /**
     * 获取待处理流程统计
     * 统计当前用户在指定系统中需要处理的流程数量
     *
     * @param systemDTO 系统查询参数（系统ID、当前用户ID）
     * @return 待处理的流程总数
     */
    @SatPermission(apiDesc = "待处理统计")
    @PostMapping("/handleWaitCount")
    public CommonResponse<Integer> handleWaitCount(@RequestBody @Valid QuerySystemDTO systemDTO) {
        return CommonResponse.success(processNodeService.handleWaitCount(systemDTO));
    }

    /**
     * 获取已处理流程统计
     * 统计当前用户在指定系统中需要处理的流程数量
     *
     * @param systemDTO 系统查询参数（系统ID、当前用户ID）
     * @return 待处理的流程总数
     */
    @SatPermission(apiDesc = "已处理统计")
    @PostMapping("/handleCompleteCount")
    public CommonResponse<Integer> handleCompleteCount(@RequestBody @Valid QuerySystemDTO systemDTO) {
        return CommonResponse.success(processNodeService.handleCompleteCount(systemDTO));
    }


    /**
     * 获取抄送流程统计
     * 统计当前用户在指定系统中被抄送的流程数量
     *
     * @param systemDTO 系统查询参数（系统ID、当前用户ID）
     * @return 被抄送的流程总数
     */
    @SatPermission(apiDesc = "抄送统计")
    @PostMapping("/handleCcCount")
    public CommonResponse<Integer> handleCcCount(@RequestBody @Valid QuerySystemDTO systemDTO) {
        return CommonResponse.success(processNodeService.handleCcCount(systemDTO));
    }

    @SatPermission(apiDesc = "auth", type = ApiTypeEnum.WHITE_API)
    @PostMapping("/auth")
    public DingProcessVo auth(@RequestBody Map<String, Object> dingJsonMap) {
        log.info("Process Auth ===>>>  {}", dingJsonMap);
        String outTrackId = dingJsonMap.get("outTrackId").toString();
        BProcess process = processService.getById(Long.valueOf(outTrackId));
        // String.format("{\"outTrackId\":\"%s\",\"cardOptions\":{\"updatePrivateDataByKey\":true},\"userPrivateData\":{\"cardParamMap\":\"%s\"}}"
        //         , outTrackId, process.generateCardParamMap());
        DingProcessVo processVo = DingProcessVo.makeVo(outTrackId, process.generateCardParamMap());
        log.info("Process Ret ===>>>  {}", JacksonUtil.toJsonString(processVo));
        return processVo;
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
        RProcessNode processNode = processNodeService.getById(nodeId);
        // 验证节点是否存在且状态是否允许催办
        if (ObjectUtil.isNull(processNode)
                || processNode.getNodeStatus().unHandle()) {
            return CommonResponse.errorID();
        }
        // 发送催办消息
        processNodeService.sendCardMessage(processNode.getProcessId(), processNode.getHandleBy());
        return CommonResponse.success();
    }


    @SatPermission(apiDesc = "发起审批", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/submit")
    public CommonResponse<Long> submit(@RequestBody @Valid SubmitProcessBO submitProcessBO) {
        TemplateTypeEnum templateTypeEnum = TemplateTypeEnum.getEnum(submitProcessBO.getTemplateType());
        if (ObjectUtil.isNull(templateTypeEnum)) {
            return CommonResponse.error("模板类型错误！！！");
        }
        // 验证节点信息
        EntityValidateUtil.valid(submitProcessBO.getNodeVos());
        // 获取并验证流程模板
        BProcessTemplate processTemplate = processTemplateService.getById(submitProcessBO.getNodeVos().getFirst().getTemplateId());
        if (ObjectUtil.isNull(processTemplate)) {
            return CommonResponse.errorID();
        }
        // 获取当前登录用户ID
        Long loginId = submitProcessBO.getLoginId();
        // 创建流程实体
        BProcess process = BProcess.makeCallProcess(submitProcessBO, loginId);
        process.putProcessTemplate(processTemplate);
        Map<String, List<Long>> userMaps = submitProcessBO.getUserMaps();
        if(userMaps == null) {userMaps = new HashMap<>();}
        processService.saveProcessInfo(process, processTemplate.getId(), submitProcessBO.getNodeVos(), loginId, userMaps);
        return CommonResponse.success(process.getId());
    }

    /**
     * 审批中心
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页后的流程信息列表
     */
    @SatPermission(apiDesc = "审批中心-分页",type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("/centerPage")
    public CommonResponse<Page<BProcess>> centerPage(@RequestBody @Valid QueryProcessCenterDTO queryDto) {
        queryDto.setLoginId(SpaceFusionStpUtil.getLoginId());
        Map<Long,BProcessTemplate> templateMap =  processTemplateService.list().stream().collect(Collectors.toMap(BProcessTemplate::getId, Function.identity()));
        // 获取用户基本信息映射，用于填充处理人详情
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        Page<BProcess> processPage = processService.centerPage(queryDto);
        processPage.getRecords().forEach(process -> {
            process.setSubmitUser(userBasicInfoVoMap.get(process.getCreateBy()));
            process.setCreateBy(null);
            BProcessTemplate template =  templateMap.get(process.getTemplateId());
            if(ObjectUtil.isNotNull(template)) {
                process.setTitle(template.getDescription());
                process.setSystemName(template.getSystemName());
            }
            process.setCardDataDTOS(JacksonUtil.jsonToList(process.getCardData(), CustomCardDataDTO.class));
            process.setCardData(null);
        });
        return CommonResponse.success(processPage);
    }

    @SatPermission(apiDesc = "重新发送推掉",type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("/restCallData")
    public CommonResponse<Boolean> restCallData(@RequestBody @Valid RestCallDTO restCallDTO) {
        processService.lambdaQuery()
                .in(BProcess::getRefId, Arrays.stream(restCallDTO.getDefIds().split(",")).map(Long::valueOf).toList())
                .isNotNull(BProcess::getCallbackInfo)
                .list().forEach(process -> {
            log.info("restCallData {} ",process.getId());
            processNodeService.handleCallBack(process,process.getProcessStatus());
        });
        return CommonResponse.success();
    }

    /**
     * 待审批统计
     *
     * @return 分页后的流程信息列表
     */
    @SatPermission(apiDesc = "待审批统计",type = ApiTypeEnum.PUBLIC_API)
    @GetMapping("/handApplyCount")
    public CommonResponse<Integer> handApplyCount() {
        return CommonResponse.success(processService.handApplyCount(SpaceFusionStpUtil.getLoginId()));
    }

}