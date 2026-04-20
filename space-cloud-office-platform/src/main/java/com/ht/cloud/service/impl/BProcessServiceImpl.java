package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProcessMapper;
import com.ht.cloud.enums.*;
import com.ht.cloud.model.dto.meeting.MeetingCalendarUserInfoDTO;
import com.ht.cloud.model.dto.meeting.MeetingRefInfoDTO;
import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.dto.process.QueryProcessCenterDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.entity.RProcessNode;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.utils.DingDingUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Service
public class BProcessServiceImpl extends ServiceImpl<BProcessMapper, BProcess> implements IBProcessService {

    @Autowired
    private BProcessMapper bProcessMapper;

    /**
     * 流程模板服务
     */
    @Autowired
    private IBProcessTemplateService processTemplateService;

    /**
     * 流程节点服务
     */
    @Autowired
    private IRProcessNodeService processNodeService;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private DingDingUtil dingDingUtil;

    @Autowired
    private IRocketMQService rocketMQService;

    /**
     * @param queryDto
     * @return
     */
    @Override
    public Page<BProcess> listPage(QueryProcessDTO queryDto) {
        return bProcessMapper.listPage(queryDto);
    }

    public CommonResponse<Long> submitProcess(SubmitProcessBO submitProcessBO) {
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
        saveProcessInfo(process, processTemplate.getId(), submitProcessBO.getNodeVos(), loginId, userMaps);
        return CommonResponse.success(process.getId());
    }

    @Override
    public void saveProcessInfo(BProcess process, Long templateId, List<SfProcessNodeVo> validProcessNodeVos, Long loginId) {
        saveProcessInfo(process,templateId,validProcessNodeVos,loginId,new HashMap<>());
    }

    @Override
    public void saveProcessInfo(BProcess process, Long templateId, List<SfProcessNodeVo> validProcessNodeVos, Long loginId, Map<String, List<Long>> userMaps) {
        // 验证模板配置并获取处理后的流程节点
        List<ProcessNodeVo> processNodeVos = processTemplateService.validTemplateConfig(templateId, validProcessNodeVos, loginId,userMaps);
        // 构建流程节点列表
        List<RProcessNode> processNodes = new ArrayList<>();
        processNodeVos.forEach(processNodeVo -> {
            if (StrUtil.isNotBlank(processNodeVo.getConfirmInfo()) && !processNodeVo.isFirstSeq()){
                JSONObject jsonObjectCache = JSONObject.parseObject(processNodeVo.getConfirmInfo());
                String inputKey = jsonObjectCache.getString("key");
                jsonObjectCache.put(inputKey,  process.getCustomParamMap().get(inputKey));
                processNodeVo.setConfirmInfo(jsonObjectCache.toString());
            }
            processNodeVo.getHandleInfos().forEach(handleInfo -> {
                processNodes.add(processNodeVo.tranEty(Boolean.TRUE, process.getId(), handleInfo.getId()));
            });
        });
        processNodes.forEach(processNode -> {
            if (processNode.getSequence() == 1) {
                processNode.setNodeStatus(ProcessStatusEnum.IN_PROGRESS);
            }
        });
        save(process);
        processNodeService.saveBatch(processNodes);
        // 完成第一个节点的审批
        processNodeService.applyNode(ApplyProcessNodeDTO.complete(processNodes.getFirst().getId(), loginId));
    }


    @Override
    public void saveEmptyProcess(BProcess process, Long templateId,  Long loginId, Map<String, List<Long>> userMaps) {
        // 验证模板配置并获取处理后的流程节点
        List<ProcessNodeVo> processNodeVos = processTemplateService.emptyTemplateConfig(templateId,loginId,userMaps);
        // 构建流程节点列表
        List<RProcessNode> processNodes = new ArrayList<>();
        processNodeVos.forEach(processNodeVo -> {
            processNodeVo.getHandleInfos().forEach(handleInfo -> {
                processNodes.add(processNodeVo.tranEty(Boolean.FALSE,process.getId(), handleInfo.getId()));
            });
        });
        processNodes.forEach(processNode -> {
            if (processNode.getSequence() == 1) {
                processNode.setNodeStatus(ProcessStatusEnum.IN_PROGRESS);
            }
        });
        save(process);
        processNodeService.saveBatch(processNodes);
        // 完成第一个节点的审批
        processNodeService.applyNode(ApplyProcessNodeDTO.complete(processNodes.getFirst().getId(), loginId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void cancel(Long dataId, boolean isNeedCancelMeetingData) {
        boolean update = this.lambdaUpdate()
                .eq(BProcess::getId, dataId)
                .set(BProcess::getProcessStatus, ProcessStatusEnum.REVOKED)
                .set(BProcess::getHandleSequence, 0)
                .update();
        if (!update) {
            throw new InvalidParamException("流程取消失败");
        }

        // 查询是否为会议审批
        BProcess process = this.lambdaQuery().eq(BProcess::getId, dataId).one();
        processNodeService.sendCardMessage(process,process.getCreateBy());

        if(TemplateTypeEnum.MEETING.equals(process.getType())){
            // 取消会议状态
            meetingService.cancelMeetingFromProcess(process, isNeedCancelMeetingData);
            // 如果是会议则发送会议钉钉通知
        }
        processNodeService.handleCallBack(process,ProcessStatusEnum.REVOKED);
    }


    @Override
    public BProcess getDetail(Long dataId, Long refId) {
        return bProcessMapper.getDetail(dataId, refId);
    }

    /**
     * 修改流程信息
     */
    public void updateProcessInfo(Long processId, MeetingRefInfoDTO meetingRefInfoDTO
            , boolean isNeedUpdateCalendar, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        BProcess process = this.lambdaQuery().eq(BProcess::getId, processId).one();
        if (Objects.isNull(process)) {
            throw new InvalidParamException("流程不存在");
        }
        // 旧数据
        String refInfoOld = process.getRefInfo();

        String meetingRefInfoDTOJsonString = JacksonUtil.toJsonString(meetingRefInfoDTO);
        process.setRefInfo(meetingRefInfoDTOJsonString);
        // 仅更新对应数据
        boolean update = this.lambdaUpdate().eq(BProcess::getId, process.getId())
                .set(BProcess::getRefInfo, process.getRefInfo())
                .set(BProcess::getSubject, meetingRefInfoDTO.getSubject())
                .update();
        if(!update){
            throw new InvalidParamException("更新流程信息失败！");
        }

        // 是否需要更新日历
        if(isNeedUpdateCalendar) {
            if(MeetingStatusEnum.PROCESS_COMPLETED.equals(meetingRefInfoDTO.getStatus())){
                MeetingCalendarUserInfoDTO meetingCalendarUserInfoDTO = meetingService.makeMeetingCalendarUserInfoDTO(meetingRefInfoDTO, userBasicInfoVoMap);
                List<Integer> warnWayList = JacksonUtil.jsonToList(meetingRefInfoDTO.getWarnWays(), Integer.class);
                if (CollectionUtil.isNotEmpty(warnWayList)) {
                    List<Integer> meetingWarnTimeList = warnWayList.stream().map(warnWay -> Objects.requireNonNull(MeetingWarnWayEnum.getEnum(warnWay)).getValue().intValue()).collect(Collectors.toList());
                    String updateCalendarsEvents = dingDingUtil.updateCalendarsEvents(meetingRefInfoDTO.getWarnDingCalendarId()
                            , meetingCalendarUserInfoDTO.getCreateUserIdDingUnionId()
                            , meetingCalendarUserInfoDTO.getMeetingJoinUserIdUnionList()
                            , meetingWarnTimeList
                            , meetingRefInfoDTO.getStartTime()
                            , meetingRefInfoDTO.getEndTime()
                            , meetingRefInfoDTO.getSubject() + "会议提醒"
                            , meetingRefInfoDTO.getTopic() + " " + meetingRefInfoDTO.getRemark()
                            , meetingRefInfoDTO.getMeetingRoomName() + "（" + meetingRefInfoDTO.getMeetingRoomLocation() + "）");
                    if (Objects.isNull(updateCalendarsEvents)) {
                        throw new InvalidParamException("更新钉钉会议日程失败！");
                    }
                }

                // 发送卡片消息给新增的参会人
                // 反序列化得到新的对象
                MeetingRefInfoDTO meetingProcessRefInfoDTONewJoinUser = JacksonUtil.parseObject(meetingRefInfoDTOJsonString, MeetingRefInfoDTO.class);
                // 不需要发送消息给抄送人
                meetingProcessRefInfoDTONewJoinUser.setApplyCopyUserDingIds(null);
                // 反序列化旧数据
                MeetingRefInfoDTO meetingProcessRefInfoDTOOld = JacksonUtil.parseObject(refInfoOld, MeetingRefInfoDTO.class);
                // 获取新增的参会人DingId
                List<String> updateAddNewMeetingJoinUserDingIdList = meetingProcessRefInfoDTONewJoinUser.getMeetingJoinUserDingIds().stream().filter(id -> !meetingProcessRefInfoDTOOld.getMeetingJoinUserDingIds().contains(id)).collect(Collectors.toList());
                // 更新新的参会人DingId
                meetingProcessRefInfoDTONewJoinUser.setMeetingJoinUserDingIds(updateAddNewMeetingJoinUserDingIdList);
                // 获取新增的参会人UserId
                List<Long> updateAddNewMeetingJoinUserUserIdList = JacksonUtil.jsonToList(meetingProcessRefInfoDTONewJoinUser.getMeetingJoinUserIds(), Long.class).stream().filter(id -> !JacksonUtil.jsonToList(meetingProcessRefInfoDTOOld.getMeetingJoinUserIds(), Long.class).contains(id)).collect(Collectors.toList());
                // 更新新的参会人UserId
                meetingProcessRefInfoDTONewJoinUser.setMeetingJoinUserIds(JacksonUtil.toJsonString(updateAddNewMeetingJoinUserUserIdList));
                // 发送消息给新的参会人
                if(CollectionUtil.isNotEmpty(updateAddNewMeetingJoinUserDingIdList)){
                    meetingService.sendCardMsg(process, meetingProcessRefInfoDTONewJoinUser, MeetingSendCardTypeEnum.INVITE);
                }
            }
        }

    }

    @Override
    public Page<BProcess> centerPage(QueryProcessCenterDTO queryDto) {
        return bProcessMapper.centerPage(queryDto);
    }

    @Override
    public Integer handApplyCount(Long loginId) {
        return bProcessMapper.handApplyCount(loginId);
    }
}
