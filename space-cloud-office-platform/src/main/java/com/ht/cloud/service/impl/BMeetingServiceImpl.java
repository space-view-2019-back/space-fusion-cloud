package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingRoomLimitTimeTypeEnum;
import com.ht.cloud.enums.MeetingSendCardTypeEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingStatusShowEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.dto.meeting.MeetingCalendarUserInfoDTO;
import com.ht.cloud.model.dto.meeting.MeetingRefInfoDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingExportToSendDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingJoinUserConflictDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomUseDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDraftDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingProcessDTO;
import com.ht.cloud.model.dto.meeting.StartMeetingProcessDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.dao.mapper.BMeetingMapper;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.entity.RMeetingJoinUser;
import com.ht.cloud.model.vo.meeting.MeetingConflictVo;
import com.ht.cloud.model.vo.meeting.MeetingExportToSendVo;
import com.ht.cloud.model.vo.meeting.MeetingJoinUserConflictDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingJoinUserConflictVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomUseInfoVo;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRMeetingJoinUserService;
import com.ht.cloud.service.IRMeetingWarnTimeService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.CompareListUtil;
import com.ht.cloud.utils.DingDingUtil;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 会议表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@Service
public class BMeetingServiceImpl extends ServiceImpl<BMeetingMapper, BMeeting> implements IBMeetingService {

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRMeetingJoinUserService meetingJoinUserService;

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 流程模板服务
     */
    @Autowired
    private IBProcessTemplateService processTemplateService;

    /**
     * 流程服务
     */
    @Autowired
    private IBProcessService processService;

    @Autowired
    private IBMeetingRoomService meetingRoomService;

    @Autowired
    private DingDingUtil dingDingUtil;

    @Autowired
    private BMeetingMapper meetingMapper;

    @Autowired
    private IRMeetingWarnTimeService meetingWarnTimeService;

    @Override
    public CommonResponse<?> saveDraft(SaveMeetingDraftDTO saveMeetingDraftDTO, Long loginId) {

        // 判断是否为创建
        boolean isCreate = Objects.isNull(saveMeetingDraftDTO.getId());

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        // 检查时间
        CommonResponse<?> checkTimeResponse = checkTime(saveMeetingDraftDTO.getStartTime(), saveMeetingDraftDTO.getEndTime(), saveMeetingDraftDTO.getMeetingRoomId(), saveMeetingDraftDTO.getId());
        if(!checkTimeResponse.isStatus()){
            return checkTimeResponse;
        }

        // lambdaQuery查出来并且是未删除的数据
        BMeetingRoom bMeetingRoom = meetingRoomService.lambdaQuery().eq(BMeetingRoom::getId, saveMeetingDraftDTO.getMeetingRoomId()).eq(BMeetingRoom::getDeleteFlag, false).one();
        if(Objects.isNull(bMeetingRoom)){
            return CommonResponse.validateError("会议室不存在！请检查会议室是否已被删除！");
        }

        // 校验时间窗口，没有限制不校验，近一周则校验这周内，超过这周内不行，近两周就校验这周+下周
        CommonResponse<?> checkTimeWindowResponse = checkTimeWindow(saveMeetingDraftDTO.getStartTime(), saveMeetingDraftDTO.getEndTime(), bMeetingRoom.getLimitTimeType(), bMeetingRoom.getApplyUserIds());
        if(!checkTimeWindowResponse.isStatus()){
            return checkTimeWindowResponse;
        }

        // 检测锁会
        CommonResponse<?> lockMeetingOpt = getLockMeetingOpt(bMeetingRoom, loginId);
        if(!lockMeetingOpt.isStatus()){
            return lockMeetingOpt;
        }

        if(CollectionUtil.isNotEmpty(saveMeetingDraftDTO.getCollaboratorUserIdList())){
            CommonResponse<Object> exist = checkUserExist(saveMeetingDraftDTO.getCollaboratorUserIdList(), userBasicInfoVoMap, "协作人");
            if (!exist.isStatus()) return exist;
        }

        if(!isCreate){
            BMeeting bMeetingOld = this.getById(saveMeetingDraftDTO.getId());
            if(!MeetingStatusEnum.SUBMIT.equals(bMeetingOld.getStatus())){
                return CommonResponse.validateError("当前会议不是草稿状态！");
            }
            // 判断当前用户是否有权限修改
            CommonResponse<?> checkAllowUpdateUser = checkAllowUpdateUser(saveMeetingDraftDTO.getCollaboratorUserIdList(), loginId, bMeetingOld);
            if (!checkAllowUpdateUser.isStatus()) return checkAllowUpdateUser;
        }

        if(StrUtil.isBlank(saveMeetingDraftDTO.getSubject())){
            return CommonResponse.validateError("会议主题必填！");
        }

        if(CollectionUtil.isEmpty(saveMeetingDraftDTO.getCollaboratorUserIdList())){
            return CommonResponse.validateError("会议协作人必填！");
        }

        // 转换数据
        saveMeetingDraftDTO.transEty();

        if(isCreate){
            saveMeetingDraftDTO.setCreateUserId(loginId);
            saveMeetingDraftDTO.setCreateTime(LocalDateTime.now());
        } else {
            saveMeetingDraftDTO.setUpdateUserId(loginId);
            saveMeetingDraftDTO.setUpdateTime(LocalDateTime.now());
        }
        saveMeetingDraftDTO.setStatus(MeetingStatusEnum.SUBMIT);

        // 向下转型
        BMeeting meeting = saveMeetingDraftDTO;

        if(isCreate){
            boolean save = this.save(meeting);
            if(!save){
                return CommonResponse.validateError("保存失败！");
            }
        } else {
            boolean update = this.lambdaUpdate().eq(BMeeting::getId, meeting.getId()).eq(BMeeting::getStatus, MeetingStatusEnum.SUBMIT).update(meeting);
            if(!update){
                return CommonResponse.validateError("更新失败！");
            }
        }
        return CommonResponse.success();
    }

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> saveMeeting(SaveMeetingDTO saveMeetingDTO, Long loginId){

        // 校验基础参数
        CommonResponse<?> valid = saveMeetingDTO.valid();
        if(!valid.isStatus()){
            return valid;
        }

        // 检查时间
        CommonResponse<?> checkTimeResponse = checkTime(saveMeetingDTO.getStartTime(), saveMeetingDTO.getEndTime(), saveMeetingDTO.getMeetingRoomId(), saveMeetingDTO.getId());
        if(!checkTimeResponse.isStatus()){
            return checkTimeResponse;
        }

        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        // 校验主持人，参会人，抄送人
        CommonResponse<?> checkUserResponse = checkUser(saveMeetingDTO, userBasicInfoVoMap);
        if(!checkUserResponse.isStatus()){
            return checkUserResponse;
        }

        List<MeetingWarnWayEnum> warnWayList = saveMeetingDTO.getWarnWayList();
        if(CollectionUtil.isNotEmpty(saveMeetingDTO.getWarnWayList())){
            // 校验方式不能重复
            if(warnWayList.size() != warnWayList.stream().map(MeetingWarnWayEnum::getType).distinct().count()){
                return CommonResponse.validateError("提醒时机不能重复！");
            }
        }


        // lambdaQuery查出来并且是未删除的数据
        BMeetingRoom bMeetingRoom = meetingRoomService.lambdaQuery().eq(BMeetingRoom::getId, saveMeetingDTO.getMeetingRoomId()).eq(BMeetingRoom::getDeleteFlag, false).one();
        if(Objects.isNull(bMeetingRoom)){
            return CommonResponse.validateError("会议室不存在！请检查会议室是否已被删除！");
        }

        // 校验时间窗口，没有限制不校验，近一周则校验这周内，超过这周内不行，近两周就校验这周+下周
        CommonResponse<?> checkTimeWindowResponse = checkTimeWindow(saveMeetingDTO.getStartTime(), saveMeetingDTO.getEndTime(), bMeetingRoom.getLimitTimeType(), bMeetingRoom.getApplyUserIds());
        if(!checkTimeWindowResponse.isStatus()){
            return checkTimeWindowResponse;
        }


        // 检测锁会
        CommonResponse<?> lockMeetingOpt = getLockMeetingOpt(bMeetingRoom, loginId);
        if(!lockMeetingOpt.isStatus()){
            return lockMeetingOpt;
        }

        // 需要发起流程，则校验流程信息
        if(bMeetingRoom.getNeedApply()){
            if(Objects.isNull(saveMeetingDTO.getProcessDTO())){
                return CommonResponse.validateError("流程信息不能为空！");
            }
            // 手动校验流程DTO
//            EntityValidateUtil.valid(saveMeetingDTO.getProcessDTO());
            // 校验流程中节点的处理人id是否重复
            saveMeetingDTO.getProcessDTO().getNodeVos().forEach(nodeVo -> {
                List<UserBasicInfoVo> handleInfos = nodeVo.getHandleInfos();
                // 检验handleInfos的id是否重复
                if(CollectionUtil.isNotEmpty(handleInfos)){
                    List<Long> handleInfoIds = handleInfos.stream().map(UserBasicInfoVo::getId).collect(Collectors.toList());
                    if(handleInfoIds.size() != handleInfoIds.stream().distinct().count()){
                        throw new InvalidParamException("流程节点处理人id不能重复！");
                    }
                }
            });
        }

        // 判断是否为创建
        boolean isCreate = Objects.isNull(saveMeetingDTO.getId());

        // 是否取消会议
        boolean isNeedCancelMeeting = false;

        // 是否需要更新日历，但是取消会议优先级比更新日历高
        boolean isNeedUpdateCalendar = false;


        BMeeting bMeetingOld = null;
        // 更新的情况
        if(!isCreate){
            bMeetingOld = this.getById(saveMeetingDTO.getId());
/*            if(bMeetingOld.getStatus().isDone()){
                return CommonResponse.validateError("当前会议是撤销或者审批拒绝状态，不能修改！");
            }*/
            // 判断当前用户是否有权限修改
            CommonResponse<?> checkAllowUpdateUser = checkAllowUpdateUser(saveMeetingDTO.getCollaboratorUserIdList(), loginId, bMeetingOld);
            if (!checkAllowUpdateUser.isStatus()) return checkAllowUpdateUser;
            // 如果会议室变更或者开始或结束时间或者是否内网视频变更都需要先撤销会议
            if(bMeetingOld.getMeetingRoomId().longValue() != saveMeetingDTO.getMeetingRoomId().longValue() ||
                    !bMeetingOld.getStartTime().equals(saveMeetingDTO.getStartTime()) ||
                    !bMeetingOld.getEndTime().equals(saveMeetingDTO.getEndTime()) ||
                    !bMeetingOld.getWhetherVideo().equals(saveMeetingDTO.getWhetherVideo())){
                isNeedCancelMeeting = true;
            }
            // 参会人变更，会议名称变更，会议议题变更，会议备注变更，需要更新钉钉日历
            String meetingJoinUserIds = bMeetingOld.getMeetingJoinUserIds();
            List<Long> joinUserIdList = JacksonUtil.jsonToList(meetingJoinUserIds, Long.class);
            if(!CompareListUtil.compareLongListsIgnoreOrder(joinUserIdList, saveMeetingDTO.getMeetingJoinUserIdsList())){
                isNeedUpdateCalendar = true;
            }
            // 比对内容，以下内容变更，，需要更新钉钉日历
            if(!StrUtil.equals(bMeetingOld.getSubject(), saveMeetingDTO.getSubject()) ||
                    !StrUtil.equals(bMeetingOld.getTopic(), saveMeetingDTO.getTopic()) ||
                    !StrUtil.equals(bMeetingOld.getRemark(), saveMeetingDTO.getRemark())) {
                isNeedUpdateCalendar = true;
            }
            if(bMeetingOld.getStatus().isDone()){
                // 也走取消创建流程，但是不取消会议，因为已经取消过了
                isNeedCancelMeeting = true;
            }
        }

        // 组装必要的会议信息
        BMeeting bMeeting = saveMeetingDTO.transEty();

        // 需要取消会议的时候，先赋值原先的会议状态
        MeetingStatusEnum updateMeetingStatusEnumOrigin = null;


        if(isCreate) {
            bMeeting.setCreateUserId(loginId);
            bMeeting.setCreateTime(LocalDateTime.now());
            bMeeting.setPromoterUserId(loginId);    // 设置会议发起人为当前登录人
            MeetingStatusEnum status = MeetingStatusEnum.PROCESSING;
            bMeeting.setStatus(status);
        } else {
            bMeeting.setId(saveMeetingDTO.getId());
            bMeeting.setUpdateUserId(loginId);
            bMeeting.setUpdateTime(LocalDateTime.now());
            // 更新时候发起人不更换
            bMeeting.setPromoterUserId(bMeetingOld.getPromoterUserId());
            // 更新前钉钉日历id不变
            bMeeting.setWarnDingCalendarId(bMeetingOld.getWarnDingCalendarId());
            // 需要撤销则更新状态
            if(isNeedCancelMeeting){
                updateMeetingStatusEnumOrigin = bMeetingOld.getStatus();
                // 撤销的话会议信息的状态是要变动的，否则就有可能变成审批完成，但是流程还在走
                MeetingStatusEnum status = MeetingStatusEnum.PROCESSING;
                bMeeting.setStatus(status);
            } else {
                // 不需要取消会议，更新时候会议状态不变
                bMeeting.setStatus(bMeetingOld.getStatus());
            }
            // 回传上次创建人id和创建时间
            bMeeting.setCreateUserId(bMeetingOld.getCreateUserId());
            bMeeting.setCreateTime(bMeetingOld.getCreateTime());
            bMeeting.setProcessId(bMeetingOld.getProcessId());
        }


        try {
            saveData(saveMeetingDTO, bMeeting, bMeetingRoom, loginId, userBasicInfoVoMap,isCreate
                    , isNeedCancelMeeting, isNeedUpdateCalendar, updateMeetingStatusEnumOrigin);
        } catch (Exception e){
            throw new InvalidParamException("保存会议异常，请联系管理员！", e);
        }

        return CommonResponse.success();
    }

    private CommonResponse<?> checkTimeWindow(LocalDateTime startTime, LocalDateTime endTime, MeetingRoomLimitTimeTypeEnum limitTimeType, String applyUserIds) {
        if(MeetingRoomLimitTimeTypeEnum.NO_LIMIT.equals(limitTimeType)){
            return CommonResponse.success();
        } else if(MeetingRoomLimitTimeTypeEnum.THIS_WEEK.equals(limitTimeType)){
            // 审批人放行
            List<Long> applyUserIdList = JacksonUtil.jsonToList(applyUserIds, Long.class);
            if (applyUserIdList.contains(SpaceFusionStpUtil.getLoginId())) {
                return CommonResponse.success();
            }
            // LocalDateTime计算这周开始时间和结束时间
            LocalDateTime startTimeThisWeek = LocalDateTime.now().with(DayOfWeek.MONDAY).withHour(0).withMinute(0).withSecond(0).withNano(0);
            LocalDateTime endTimeThisWeek = LocalDateTime.now().with(DayOfWeek.SUNDAY).withHour(23).withMinute(59).withSecond(59).withNano(999999999);
            if(startTime.isBefore(startTimeThisWeek) || endTime.isAfter(endTimeThisWeek)){
                return CommonResponse.validateError("近一周，会议开始时间或结束时间不在本周！");
            }
            return CommonResponse.success();
        } else if(MeetingRoomLimitTimeTypeEnum.NEAR_TWO_WEEK.equals(limitTimeType)) {
            // 审批人放行
            List<Long> applyUserIdList = JacksonUtil.jsonToList(applyUserIds, Long.class);
            if (applyUserIdList.contains(SpaceFusionStpUtil.getLoginId())) {
                return CommonResponse.success();
            }
            // LocalDateTime计算这周开始时间和下周结束时间
            LocalDateTime startTimeThisWeek = LocalDateTime.now().with(DayOfWeek.MONDAY).withHour(0).withMinute(0).withSecond(0).withNano(0);
            LocalDateTime endTimeNextWeek = LocalDateTime.now().with(DayOfWeek.SUNDAY).plusWeeks(1).withHour(23).withMinute(59).withSecond(59).withNano(999999999);
            if(startTime.isBefore(startTimeThisWeek) || endTime.isAfter(endTimeNextWeek)){
                return CommonResponse.validateError("近两周，会议开始时间或结束时间不在近两周！");
            }
            return CommonResponse.success();
        } else {
            return CommonResponse.validateError("会议室限制时间类型错误，请联系管理员");
        }
    }

    private CommonResponse<?> checkAllowUpdateUser(List<Long> collaboratorUserIdsNew, Long loginId, BMeeting bMeetingOld) {
        boolean isAllow = false;
        String collaboratorUserIdsStrOld= bMeetingOld.getCollaboratorUserIds();
        if(StrUtil.isNotBlank(collaboratorUserIdsStrOld)){
            List<Long> collaboratorUserIdsOld = JacksonUtil.jsonToList(collaboratorUserIdsStrOld, Long.class);
            if(CollectionUtil.isNotEmpty(collaboratorUserIdsOld)){
                if(collaboratorUserIdsOld.contains(loginId)){
                    isAllow = true;
                }
            }
            // 是协作人，但不是创建人，则不能变更协作人
/*            if(collaboratorUserIdsOld.contains(loginId) && !loginId.equals(bMeetingOld.getCreateUserId())){
                boolean compareSame = CompareListUtil.compareLongListsIgnoreOrder(collaboratorUserIdsOld, collaboratorUserIdsNew);
                if(!compareSame){
                    return CommonResponse.validateError("会议协作人只允许不允许修改协作人，请联系会议保存人修改！");
                }
            }*/
        }
        if(loginId.equals(bMeetingOld.getCreateUserId())){
            isAllow = true;
        }
        if(!isAllow){
            return CommonResponse.validateError("当前会议只允许创建人和协作人修改！");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> startMeetingProcess(StartMeetingProcessDTO startMeetingProcessDTO, Long loginId) {
        // 获取会议信息
        BMeeting bMeeting = this.getById(startMeetingProcessDTO.getMeetingId());
        if(Objects.isNull(bMeeting)){
            return CommonResponse.error("会议不存在");
        }
        if(!MeetingStatusEnum.SUBMIT.equals(bMeeting.getStatus())){
            return CommonResponse.error("会议状态不是草稿，无法提交流程！");
        }
        BMeetingRoom bMeetingRoom = meetingRoomService.getById(bMeeting.getMeetingRoomId());
        if(Objects.isNull(bMeetingRoom)){
            return CommonResponse.validateError("会议室不存在！");
        }
/*        if(MeetingRoomStatusEnum.FORBIDDEN.equals(bMeetingRoom.getStatus())){
            return CommonResponse.validateError("当前会议的会议室已被禁用，无法发起审批流程！");
        }*/
        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
//        makeStartParamAndStartProcess(startMeetingProcessDTO.getProcessDTO(), loginId, bMeeting, bMeetingRoom, userBasicInfoVoMap);

        return CommonResponse.success();
    }


    public MeetingRefInfoDTO makeCardMsgData(BMeeting bMeeting, BMeetingRoom bMeetingRoom, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        // 组装卡片信息
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(bMeeting.getPromoterUserId());
        MeetingRefInfoDTO meetingProcessRefInfoDTO = new MeetingRefInfoDTO();
        BeanUtil.copyProperties(bMeeting, meetingProcessRefInfoDTO);
        Map<String,String> cardParamMap =new HashMap<>();
        cardParamMap.put("meeting_title", "["+(Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null)+"]");
        cardParamMap.put("meeting_theme", bMeeting.getSubject());
        cardParamMap.put("subscribe_user", Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null);
        cardParamMap.put("meeting_date", cn.hutool.core.date.DateUtil.format(bMeeting.getStartTime(), "yyyy-MM-dd"));
        cardParamMap.put("meeting_date_range",
                cn.hutool.core.date.DateUtil.format(bMeeting.getStartTime(), "yyyy-MM-dd HH:mm") + "-" + cn.hutool.core.date.DateUtil.format(bMeeting.getEndTime(), "yyyy-MM-dd HH:mm")
        );
        cardParamMap.put("meeting_room", bMeetingRoom.getName());
        cardParamMap.put("meeting_location", bMeetingRoom.getLocation());
        meetingProcessRefInfoDTO.setCardParamMap(cardParamMap);
        makeReceiveCardUserIdDingId(bMeeting, meetingProcessRefInfoDTO, userBasicInfoVoMap);

        // 提醒
//        makeWarnUserIdDingUnionId(bMeeting, meetingProcessRefInfoDTO, userBasicInfoVoMap);
        meetingProcessRefInfoDTO.setMeetingRoomLocation(bMeetingRoom.getLocation());
        meetingProcessRefInfoDTO.setMeetingRoomName(bMeetingRoom.getName());
        return meetingProcessRefInfoDTO;
    }

    private void startProcess(SaveMeetingProcessDTO processDTO, Long loginId,BMeetingRoom bMeetingRoom, BMeeting bMeeting, MeetingRefInfoDTO meetingProcessRefInfoDTO) {
        CommonResponse<?> saveProcessResponse = saveProcess(bMeetingRoom, bMeeting, loginId, processDTO, meetingProcessRefInfoDTO);
        if(!saveProcessResponse.isStatus()){
            throw new InvalidParamException("流程开启失败，"+saveProcessResponse.getMsg());
        }
    }

    private void startProcessVirtual(Long loginId,BMeetingRoom bMeetingRoom, BMeeting bMeeting, MeetingRefInfoDTO meetingProcessRefInfoDTO) {
        CommonResponse<?> saveProcessResponse = saveProcessVirtual(bMeetingRoom, bMeeting, loginId, meetingProcessRefInfoDTO);
        if(!saveProcessResponse.isStatus()){
            throw new InvalidParamException("虚拟流程开启失败，"+saveProcessResponse.getMsg());
        }
    }

    /**
     * 会议界面撤销会议
     * @param id
     * @param loginId
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> cancelMeeting(Long id, Long loginId, boolean isNeedCancelMeetingData) {
        // 查询会议
        BMeeting bMeeting = this.getById(id);
        if(Objects.isNull(bMeeting)){
            return CommonResponse.error("会议不存在");
        }

        // 查询会议室
        BMeetingRoom bMeetingRoom = meetingRoomService.getById(bMeeting.getMeetingRoomId());
        if(!SpaceFusionStpUtil.isCommonUser()){
            List<Long> applyUserIdList = JacksonUtil.jsonToList(bMeetingRoom.getApplyUserIds(), Long.class);
            List<Long> collaboratorUserIdList = JacksonUtil.jsonToList(bMeeting.getCollaboratorUserIds(), Long.class);
            if(!applyUserIdList.contains(SpaceFusionStpUtil.getLoginId()) && !Objects.equals(bMeeting.getPromoterUserId(), loginId)
                    && !collaboratorUserIdList.contains(SpaceFusionStpUtil.getLoginId())){
                return CommonResponse.error("当前登录人不是会议发起人或者不是会议室审批人或者不是本会议协作人，无法撤销！");
            }
            if(!applyUserIdList.contains(SpaceFusionStpUtil.getLoginId()) && !Objects.equals(bMeeting.getPromoterUserId(), loginId)){
                return CommonResponse.error("当前登录人不是会议发起人或者当前登录人不是会议室审批人，无法撤销！");
            }
        }




        if(bMeeting.getStatus().isDone()){
            return CommonResponse.error("会议审批已撤销或已拒绝，无法撤销！请刷新检查状态");
        }



        // 查询流程根据refId
//        BProcess process = processService.lambdaQuery().eq(BProcess::getRefId, id).one();
/*        if(bMeetingRoom.getNeedApply()){
            if(Objects.isNull(process)){
                return CommonResponse.error("未查询到流程！");
            }
        }*/


        // 查询用户Map映射
//        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        // 撤销会议
//        cancelMeetingDataFromMeeting(process, bMeeting, bMeetingRoom, userBasicInfoVoMap);
        try {
            processService.cancel(bMeeting.getProcessId(), isNeedCancelMeetingData);
        } catch (Exception e) {
            log.error("撤销会议流程异常，请联系管理员！", e);
            throw new InvalidParamException("撤销会议流程异常，请联系管理员！");
        }

        return CommonResponse.success();
    }


    /**
     * 从流程撤销会议
     * @param process 流程
     */
    public void cancelMeetingFromProcess(BProcess process, boolean isNeedCancelMeetingData) {
        // 查询会议
        BMeeting bMeeting = this.getById(process.getRefId());

        MeetingStatusEnum meetingStatusOrigin = bMeeting.getStatus();


        if(Objects.isNull(bMeeting)){
            log.error("会议不存在");
            throw new InvalidParamException("会议不存在");
        }

        // 查询会议室
        BMeetingRoom bMeetingRoom = meetingRoomService.getById(bMeeting.getMeetingRoomId());
        if(SpaceFusionStpUtil.isCommonUser()){
            List<Long> applyUserIdList = JacksonUtil.jsonToList(bMeetingRoom.getApplyUserIds(), Long.class);
            if(!applyUserIdList.contains(SpaceFusionStpUtil.getLoginId()) && !Objects.equals(bMeeting.getPromoterUserId(), SpaceFusionStpUtil.getLoginId())){
                throw new InvalidParamException("当前登录人不是会议发起人或者当前登录人不是会议室审批人，无法撤销！");
            }
        }
        if(bMeeting.getStatus().isDone()){
            throw new InvalidParamException("会议审批已撤销或已拒绝，无法撤销！请刷新检查状态");
        }

        if(isNeedCancelMeetingData) {
            // 改成使用lambda update
            boolean update = this.lambdaUpdate()
                    .eq(BMeeting::getId, bMeeting.getId())
                    // .eq(BMeeting::getCreateUserId, SpaceFusionStpUtil.getLoginId())
                    .notIn(BMeeting::getStatus,
                            Arrays.asList(
                                    MeetingStatusEnum.CANCEL,
                                    MeetingStatusEnum.REJECT
                            )
                    )
                    .set(BMeeting::getStatus, MeetingStatusEnum.CANCEL)
                    .set(BMeeting::getUpdateUserId, SpaceFusionStpUtil.getLoginId())
                    .set(BMeeting::getUpdateTime, LocalDateTime.now())
                    .update();
            if (!update) {
                throw new InvalidParamException("撤销会议失败！");
            }
        }
        // 如果原来是审批通过的才发送卡片
        if (MeetingStatusEnum.PROCESS_COMPLETED.equals(meetingStatusOrigin)) {
            // 撤销异步发送卡片
            sendCancelMeetingCard(process, bMeeting);
        }

    }


    public void cancelMeetingDataFromMeeting(BProcess bProcess, BMeeting bMeeting, BMeetingRoom bMeetingRoom, Map<Long, UserBasicInfoVo> userBasicInfoVoMap){

       /* try {
            processService.cancel(bProcess.getId());
        } catch (Exception e) {
            log.error("撤销会议流程异常，请联系管理员！", e);
            throw new InvalidParamException("撤销会议流程异常，请联系管理员！", e);
        }*/

       /* // 直接调取消流程
        // 撤销流程
        if(bMeetingRoom.getNeedApply()){
            try {
                processService.cancel(bProcess.getId());
            } catch (Exception e) {
                log.error("撤销会议流程异常，请联系管理员！", e);
                throw new InvalidParamException("撤销会议流程异常，请联系管理员！", e);
            }
        } else {    // 不需要流程的情况

            // 用lambdaUpdate
            boolean update = this.lambdaUpdate().eq(BMeeting::getId, bMeeting.getId())
//                    .eq(BMeeting::getCreateUserId, SpaceFusionStpUtil.getLoginId())
                    .notIn(BMeeting::getStatus,
                            Arrays.asList(
                                    MeetingStatusEnum.CANCEL,
                                    MeetingStatusEnum.REJECT
                            )
                    )
                    .set(BMeeting::getStatus, MeetingStatusEnum.CANCEL)
                    .set(BMeeting::getUpdateUserId, SpaceFusionStpUtil.getLoginId())
                    .set(BMeeting::getUpdateTime, LocalDateTime.now())
                    .update();

            if(!update){
                throw new InvalidParamException("撤销会议失败！");
            }

            // 需要重新组装卡片数据
            MeetingRefInfoDTO meetingRefInfoDTO = makeCardMsgData(bMeeting, bMeetingRoom, userBasicInfoVoMap);

            cancelCalendar(bMeeting, meetingRefInfoDTO);
            // 撤销异步发送卡片
            sendCardMsg(meetingRefInfoDTO, MeetingSendCardTypeEnum.CANCEL);
        }*/
    }



    //取消会议发送钉钉取消卡片
    public void sendCancelMeetingCard(BProcess process, BMeeting bMeeting){

        MeetingRefInfoDTO meetingProcessRefInfoDTO = JacksonUtil.parseObject(process.getRefInfo(), MeetingRefInfoDTO.class);
        // 额外加上取消人
        Map<String, String> cardParamMap = meetingProcessRefInfoDTO.getCardParamMap();
        LoginUserInfo loginInfo = SpaceFusionStpUtil.getLoginInfo();
        cardParamMap.put("cancel_user", loginInfo.getUsername());

        // 取消日历提醒
        cancelCalendar(bMeeting, meetingProcessRefInfoDTO);

        //发送卡片
        sendCardMsg(process, meetingProcessRefInfoDTO, MeetingSendCardTypeEnum.CANCEL);
    }

    private void cancelCalendar(BMeeting bMeeting, MeetingRefInfoDTO meetingProcessRefInfoDTO) {
        Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        String createUserIdDingUnionId = makeUserIdToDingUnionId(meetingProcessRefInfoDTO.getCreateUserId(), basicInfoVoMap);
        if(StrUtil.isBlank(createUserIdDingUnionId)){
            throw new InvalidParamException("会议："+ meetingProcessRefInfoDTO.getSubject() + "创建人钉钉唯一ID异常，请查询是否还在企业中！");
        }
        // 取消日历提醒
        String warnDingCalendarId = bMeeting.getWarnDingCalendarId();
        if(StrUtil.isNotBlank(warnDingCalendarId)){
            boolean cancelledCalendarsEvents = dingDingUtil.cancelCalendarsEvents(createUserIdDingUnionId, warnDingCalendarId);
            if(!cancelledCalendarsEvents){
                throw new InvalidParamException("取消会议日历提醒失败！");
            }
        }
    }


    public void sendWarnMeetingCard(BProcess process, String title){
        // 发送会议邀请通知
        String dingDingMeetingNotifyId = customDictService.getValue("DingDingMeetingNotifyId");
        MeetingRefInfoDTO meetingProcessRefInfoDTO = JacksonUtil.parseObject(process.getRefInfo(), MeetingRefInfoDTO.class);
        Map<String, String> cardParamMap = meetingProcessRefInfoDTO.getCardParamMap();
        cardParamMap.put("meeting_title", title);
        List<Long> receiverUserIdLongList = JacksonUtil.jsonToList(meetingProcessRefInfoDTO.getMeetingJoinUserIds(), Long.class);
        // 转换成List<String>
        List<String> receiverUserIdList = receiverUserIdLongList.stream().map(String::valueOf).toList();
        // 异步发送通知
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            cardParamMap.put("req_url",
                    String.format("dingtalk://dingtalkclient/page/link?pc_slide=true&url=%s",
                            URLEncodeUtil.encode(String.format("%s/%s", spaceFusionBasicFeignService.dictGet(SfCoreDictGlobalConstant.OA_WEB_APPLY_DOMAIN).getInfo()
                                    , process.getId())) )
            );
            dingDingUtil.sendCardMessage(cardParamMap, receiverUserIdList, dingDingMeetingNotifyId);
        });
    }

    @Override
    public Page<MeetingPageVo> listPage(QueryMeetingDTO queryDto) {
        return meetingMapper.listPage(queryDto);
    }



    public void saveData(SaveMeetingDTO saveMeetingDTO,BMeeting bMeeting, BMeetingRoom bMeetingRoom, Long loginId, Map<Long, UserBasicInfoVo> userBasicInfoVoMap,boolean isCreate
            ,boolean isNeedCancelMeeting, boolean isNeedUpdateCalendar
            , MeetingStatusEnum updateMeetingStatusEnumOrigin){


        if(isCreate){
            try {
                boolean success = this.save(bMeeting);
                if (!success) {
                    throw new InvalidParamException("会议数据保存失败");
                }
            } catch (DuplicateKeyException e){
                throw new InvalidParamException("保存会议失败，请确保选择时间没有与别的会议冲突！", e);
            } catch (DataIntegrityViolationException e) {
                throw new InvalidParamException("保存会议失败，请确保选择时间没有与别的会议冲突！", e);
            } catch (Exception e) {
                throw new InvalidParamException("保存会议异常，请联系管理员！", e);
            }

            // 保存参会人
            saveMeetingJoinUser(bMeeting, saveMeetingDTO.getMeetingJoinUserIdsList());
        } else {
            try {
                boolean success = this.lambdaUpdate().eq(BMeeting::getId, bMeeting.getId()).update(bMeeting);
                if (!success) {
                    throw new InvalidParamException("会议数据更新失败，请检查会议状态是否已撤销或者审批已拒绝！");
                }
            } catch (DuplicateKeyException e){
                throw new InvalidParamException("保存会议失败，请确保选择时间没有与别的会议冲突！", e);
            } catch (DataIntegrityViolationException e) {
                throw new InvalidParamException("保存会议失败，请确保选择时间没有与别的会议冲突！", e);
            } catch (Exception e) {
                throw new InvalidParamException("保存会议异常，请联系管理员！", e);
            }

            // 保存参会人
            // 先删除再添加
            meetingJoinUserService.lambdaUpdate().eq(RMeetingJoinUser::getMeetingId, bMeeting.getId()).remove();

            saveMeetingJoinUser(bMeeting, saveMeetingDTO.getMeetingJoinUserIdsList());
        }

        if(isCreate){
            // 组装流程和卡片数据 这里必须要有会议id，所以必须在保存之后
            MeetingRefInfoDTO meetingProcessRefInfoDTO = makeCardMsgData(bMeeting, bMeetingRoom, userBasicInfoVoMap);
            // 需要审批才提起审批
            if(bMeetingRoom.getNeedApply()){
                // 开启流程
                startProcess(saveMeetingDTO.getProcessDTO(), loginId, bMeetingRoom, bMeeting, meetingProcessRefInfoDTO);
            } else {
                // 不需要审批则发起虚拟流程
                startProcessVirtual(loginId, bMeetingRoom, bMeeting, meetingProcessRefInfoDTO);
            }
        } else {
            if(isNeedCancelMeeting){
                if(!MeetingStatusEnum.REJECT.equals(updateMeetingStatusEnumOrigin) && !MeetingStatusEnum.CANCEL.equals(updateMeetingStatusEnumOrigin)) {
                    // 不需要撤销会议信息，只需要撤销流程
                    boolean isNeedCancelMeetingData = false;
                    // 先取消会议
                    try {
                        processService.cancel(bMeeting.getProcessId(), isNeedCancelMeetingData);
                    } catch (Exception e) {
                        log.error("撤销会议流程异常，请联系管理员！", e);
                        throw new InvalidParamException("撤销会议流程异常，请联系管理员！");
                    }
                    // 系统撤销，状态会重置，原状态是PROCESS_COMPLETED，则在这里发送卡片以及撤销日历
                    if (MeetingStatusEnum.PROCESS_COMPLETED.equals(updateMeetingStatusEnumOrigin)) {
                        BProcess process = processService.lambdaQuery().eq(BProcess::getId, bMeeting.getProcessId()).one();
                        // 撤销异步发送卡片，并且删除日历
                        sendCancelMeetingCard(process, bMeeting);
                    }
                }

                // 组装流程和卡片数据 这里必须要有会议id，所以必须在保存之后
                MeetingRefInfoDTO meetingProcessRefInfoDTO = makeCardMsgData(bMeeting, bMeetingRoom, userBasicInfoVoMap);
                // 需要审批才提起审批
                if(bMeetingRoom.getNeedApply()){
                    // 开启流程
                    startProcess(saveMeetingDTO.getProcessDTO(), loginId, bMeetingRoom, bMeeting, meetingProcessRefInfoDTO);
                } else {
                    // 不需要审批则发起虚拟流程
                    startProcessVirtual(loginId, bMeetingRoom, bMeeting, meetingProcessRefInfoDTO);
                }
            } else {
                // 仅修改流程内的内容
                MeetingRefInfoDTO meetingProcessRefInfoDTO = makeCardMsgData(bMeeting, bMeetingRoom, userBasicInfoVoMap);
                processService.updateProcessInfo(bMeeting.getProcessId(), meetingProcessRefInfoDTO, isNeedUpdateCalendar, userBasicInfoVoMap);
            }
        }


        // 不需要流程的话，不需要会议id
/*        if(!bMeetingRoom.getNeedApply()){
            MeetingRefInfoDTO meetingProcessRefInfoDTONoNeed = makeCardMsgData(bMeeting, bMeetingRoom, userBasicInfoVoMap);
            // 发送卡片消息
            sendCardMsg(meetingProcessRefInfoDTONoNeed, MeetingSendCardTypeEnum.INVITE);

            // 不需要发起流程，得添加日历
            List<Integer> warnWayList = JacksonUtil.jsonToList(bMeeting.getWarnWays(), Integer.class);
            if(CollectionUtil.isNotEmpty(warnWayList)){
                List<Integer> meetingWarnTimeList = warnWayList.stream().map(warnWay -> {
                    MeetingWarnWayEnum meetingWarnWayEnum = MeetingWarnWayEnum.getEnum(warnWay);
                    Integer min = meetingWarnWayEnum.getValue().intValue();
                    return min;
                }).collect(Collectors.toList());
                String addCalendarsEventsId = dingDingUtil.addCalendarsEvents(meetingProcessRefInfoDTONoNeed.getCreateUserDingUnionId(), meetingProcessRefInfoDTONoNeed.getWarnUserDingUnionIdList(), meetingWarnTimeList, bMeeting.getStartTime(), bMeeting.getEndTime(), bMeeting.getSubject() + "会议提醒", bMeeting.getTopic() + " " + bMeeting.getRemark(), bMeetingRoom.getLocation());
                if(StrUtil.isNotBlank(addCalendarsEventsId)){
                    bMeeting.setWarnDingCalendarId(addCalendarsEventsId);
                    boolean update = this.lambdaUpdate()
                            .eq(BMeeting::getId, bMeeting.getId())
                            .set(BMeeting::getWarnDingCalendarId, addCalendarsEventsId)
                            .set(BMeeting::getUpdateTime, LocalDateTime.now()) // 按需添加更新时间
                            .set(BMeeting::getUpdateUserId, loginId)
                            .update();
                    if(!update){
                        throw new InvalidParamException("会议："+ bMeeting.getSubject() + "添加日历失败！日历事件id："+ addCalendarsEventsId);
                    }
                } else {
                    throw new InvalidParamException("会议："+ bMeeting.getSubject() + "添加日历失败！");
                }
            }
        }*/

    }

    /**
     * 发起流程
     */
    private CommonResponse<?> saveProcess(BMeetingRoom bMeetingRoom,BMeeting bMeeting, Long loginId, SaveMeetingProcessDTO processDTO, MeetingRefInfoDTO meetingProcessRefInfoDTO){
        // 获取并验证流程模板
        BProcessTemplate processTemplate = processTemplateService.getById(processDTO.getNodeVos().getFirst().getTemplateId());
        if (ObjectUtil.isNull(processTemplate)) {
            return CommonResponse.errorID();
        }
        // 转换并创建公文发布实体
//        BOfficialRelease release = processDTO.transEty(loginId);
        // 创建流程实体
        BProcess process = processDTO.transProcessEty(processTemplate, bMeeting, loginId);
        process.setRefInfo(JacksonUtil.toJsonString(meetingProcessRefInfoDTO));

        // 更新会议里面的流程id
        boolean updateProcessId = this.lambdaUpdate()
                .eq(BMeeting::getId, bMeeting.getId())
                .set(BMeeting::getProcessId, process.getId())
                .update();
        if(!updateProcessId){
            throw new InvalidParamException("更新会议流程ID失败！");
        }

        Map<String, List<Long>> userMaps = new HashMap<>();
        //审批人
        userMaps.put("meeting_apply", JacksonUtil.jsonToList(bMeetingRoom.getApplyUserIds(),Long.class));

        if(bMeeting.getWhetherVideo()){
            // 双流联调时间确认+ 会议结束 (发起人+协助人) 还得加一个协助人
            List<Long> collaboratorUserIds = Optional.ofNullable(JacksonUtil.jsonToList(Optional.ofNullable(bMeeting.getCollaboratorUserIds()).orElse("[]"), Long.class)).orElse(new ArrayList<>());
            collaboratorUserIds.add(bMeeting.getPromoterUserId());
            // 去重
            HashSet<Long> collaboratorUserIdsSet = new HashSet<>(collaboratorUserIds);
            // Set转化成List
            List<Long> collaboratorUserIdsList = new ArrayList<>(collaboratorUserIdsSet);
            userMaps.put("meeting_submit_user", collaboratorUserIdsList);
            //双流联调完成确认+ 会议收尾
            userMaps.put("meeting_device_complete", JacksonUtil.jsonToList(bMeetingRoom.getServiceStaffUserIds(),Long.class));
        }
        //抄送人
//        userMaps.put("meeting_cc", JacksonUtil.jsonToList(bMeetingRoom.getApplyCopyUserIds(),Long.class));
        // 保存公文、流程和节点信息
//        officialReleaseService.save(release);
        processService.saveProcessInfo(process,processTemplate.getId(), processDTO.getNodeVos(), loginId,userMaps);
        // 处理钉钉消息通知
        if (processDTO.isSendDing()) {
            // 转发消息
        }
        return CommonResponse.success();
    }



    /**
     * 发起虚拟流程
     */
    private CommonResponse<?> saveProcessVirtual(BMeetingRoom bMeetingRoom,BMeeting bMeeting, Long loginId, MeetingRefInfoDTO meetingProcessRefInfoDTO){
        // 获取流程模板
        // 根据类型查询BProcessTemplate
        BProcessTemplate processTemplate = processTemplateService.lambdaQuery().eq(BProcessTemplate::getType, TemplateTypeEnum.MEETING).one();
        if (ObjectUtil.isNull(processTemplate)) {
            return CommonResponse.errorID();
        }
        // 转换并创建公文发布实体
//        BOfficialRelease release = processDTO.transEty(loginId);
        // 创建流程实体
        SaveMeetingProcessDTO processDTO = new SaveMeetingProcessDTO();
        BProcess process = processDTO.transProcessEty(processTemplate, bMeeting, loginId);
        process.setRefInfo(JacksonUtil.toJsonString(meetingProcessRefInfoDTO));

        // 更新会议里面的流程id
        boolean updateProcessId = this.lambdaUpdate()
                .eq(BMeeting::getId, bMeeting.getId())
                .set(BMeeting::getProcessId, process.getId())
                .update();
        if(!updateProcessId){
            throw new InvalidParamException("更新会议流程ID失败！");
        }

        Map<String, List<Long>> userMaps = new HashMap<>();
        if(bMeeting.getWhetherVideo()){
            // 双流联调时间确认+ 会议结束 (发起人+协助人) 还得加一个协助人
            List<Long> collaboratorUserIds = Optional.ofNullable(JacksonUtil.jsonToList(Optional.ofNullable(bMeeting.getCollaboratorUserIds()).orElse("[]"), Long.class)).orElse(new ArrayList<>());
            collaboratorUserIds.add(bMeeting.getPromoterUserId());
            // 去重
            HashSet<Long> collaboratorUserIdsSet = new HashSet<>(collaboratorUserIds);
            // Set转化成List
            List<Long> collaboratorUserIdsList = new ArrayList<>(collaboratorUserIdsSet);
            userMaps.put("meeting_submit_user", collaboratorUserIdsList);
            //双流联调完成确认+ 会议收尾
            userMaps.put("meeting_device_complete", JacksonUtil.jsonToList(bMeetingRoom.getServiceStaffUserIds(),Long.class));
        }
        //抄送人
//        userMaps.put("meeting_cc", JacksonUtil.jsonToList(bMeetingRoom.getApplyCopyUserIds(),Long.class));
        // 保存公文、流程和节点信息
//        officialReleaseService.save(release);
        processService.saveEmptyProcess(process,processTemplate.getId(), loginId,userMaps);
        // 处理钉钉消息通知
        if (processDTO.isSendDing()) {
            // 转发消息
        }
        return CommonResponse.success();
    }

    private void saveMeetingJoinUser(BMeeting bMeeting, List<Long> meetingJoinUserIds) {
        if(Objects.isNull(meetingJoinUserIds) || meetingJoinUserIds.isEmpty()){
            return;
        }
        List<RMeetingJoinUser> rMeetingJoinUsers = meetingJoinUserIds.stream().map(id -> {
            RMeetingJoinUser rMeetingJoinUser = new RMeetingJoinUser();
            rMeetingJoinUser.setUserId(id);
            rMeetingJoinUser.setMeetingId(bMeeting.getId());
            return rMeetingJoinUser;
        }).collect(Collectors.toList());
        boolean saveBatch = meetingJoinUserService.saveBatch(rMeetingJoinUsers);
        if(!saveBatch){
            throw new InvalidParamException("保存参会人信息失败！");
        }
    }

/*    private void saveMeetingWarnTime(BMeeting bMeeting, SaveMeetingDTO saveMeetingDTO) {
        List<Integer> warnWayList = JacksonUtil.jsonToList(saveMeetingDTO.getWarnWays(), Integer.class);
        if(Objects.isNull(warnWayList) || warnWayList.isEmpty()){
            return;
        }
        LocalDateTime startTime = saveMeetingDTO.getStartTime();
        List<RMeetingWarnTime> meetingWarnTimeList = warnWayList.stream().map(warnWay -> {
            MeetingWarnWayEnum meetingWarnWayEnum = MeetingWarnWayEnum.getEnum(warnWay);
            Long min = meetingWarnWayEnum.getValue();
            RMeetingWarnTime meetingWarnTime = new RMeetingWarnTime();
            meetingWarnTime.setWarnTime(startTime.plusMinutes(min));
            meetingWarnTime.setMeetingId(bMeeting.getId());
            meetingWarnTime.setWarnWay(meetingWarnWayEnum);
            meetingWarnTime.setStatus(MeetingWarnStatusEnum.PENDING);
            return meetingWarnTime;
        }).collect(Collectors.toList());
        boolean saveBatch = meetingWarnTimeService.saveBatch(meetingWarnTimeList);
        if (!saveBatch) {
            throw new InvalidParamException("保存提前通知时间信息失败！");
        }
    }*/





    private void makeWarnUserIdDingUnionId(BMeeting bMeeting, MeetingRefInfoDTO meetingProcessRefInfoDTO, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        List<Long> receiverUserIdLongList = JacksonUtil.jsonToList(bMeeting.getMeetingJoinUserIds(), Long.class);
        List<String> warnUserDingUnionIdList = receiverUserIdLongList.stream().map(id -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(id);
            if (Objects.nonNull(userBasicInfoVo)) {
                return userBasicInfoVo.getDingUnionId();
            }
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
        Long hostUserId = bMeeting.getHostUserId();
        String dingUnionHostUserId = userBasicInfoVoMap.get(hostUserId).getDingUnionId();
        meetingProcessRefInfoDTO.setWarnUserDingUnionIdList(warnUserDingUnionIdList);
        meetingProcessRefInfoDTO.setHostUserDingUnionId(dingUnionHostUserId);
        String createUserDingUnionId = userBasicInfoVoMap.get(bMeeting.getCreateUserId()).getDingUnionId();
        meetingProcessRefInfoDTO.setCreateUserDingUnionId(createUserDingUnionId);
    }

    /**
     * 用户id List<Long>转换DingUnionId List
     */
    public List<String> makeUserIdToDingUnionId(List<Long> userIdList, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        if(CollectionUtil.isEmpty(userIdList)){
            return new ArrayList<>();
        }
        List<String> userIdDingUnionIdList = userIdList.stream().map(id -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(id);
            if (Objects.nonNull(userBasicInfoVo)) {
                return userBasicInfoVo.getDingUnionId();
            }
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
        // 有可能没有，离职了就没有
        if(CollectionUtil.isEmpty(userIdDingUnionIdList)){
            return new ArrayList<>();
        }
        return userIdDingUnionIdList;
    }

    /**
     * 用户id 转换DingUnionId
     */
    public String makeUserIdToDingUnionId(Long userId, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(userId);
        if (Objects.nonNull(userBasicInfoVo)) {
            return userBasicInfoVo.getDingUnionId();
        }
        return null;
    }

    public MeetingCalendarUserInfoDTO makeMeetingCalendarUserInfoDTO(MeetingRefInfoDTO meetingRefInfoDTO, Map<Long, UserBasicInfoVo> basicInfoVoMap) {
        Long createUserId = meetingRefInfoDTO.getCreateUserId();
        String createUserIdDingUnionId = makeUserIdToDingUnionId(createUserId, basicInfoVoMap);
        String meetingJoinUserIds = meetingRefInfoDTO.getMeetingJoinUserIds();
        List<Long> meetingJoinUserIdList = JacksonUtil.jsonToList(meetingJoinUserIds, Long.class);
        List<String> meetingJoinUserIdUnionList = makeUserIdToDingUnionId(meetingJoinUserIdList, basicInfoVoMap);
        if(StrUtil.isBlank(createUserIdDingUnionId)){
            throw new InvalidParamException("会议："+ meetingRefInfoDTO.getSubject() + "创建人钉钉唯一ID异常，请查询是否还在企业中！");
        }
        if(CollectionUtil.isEmpty(meetingJoinUserIdUnionList)){
            throw new InvalidParamException("会议："+ meetingRefInfoDTO.getSubject() + "参与人列表钉钉唯一ID全部异常，请查询是否还在企业中！");
        }
        MeetingCalendarUserInfoDTO meetingCalendarUserInfoDTO = MeetingCalendarUserInfoDTO.builder()
                .createUserIdDingUnionId(createUserIdDingUnionId)
                .meetingJoinUserIdUnionList(meetingJoinUserIdUnionList)
                .build();
        return meetingCalendarUserInfoDTO;
    }


    private void makeReceiveCardUserIdDingId(BMeeting bMeeting, MeetingRefInfoDTO meetingProcessRefInfoDTO, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        List<Long> joinUserIdLongList = JacksonUtil.jsonToList(bMeeting.getMeetingJoinUserIds(), Long.class);
        List<String> joinUserIdDingIdList = joinUserIdLongList.stream().map(id -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(id);
            if (Objects.nonNull(userBasicInfoVo)) {
                return userBasicInfoVo.getDingId();
            }
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());

        List<Long> applyUserIdLongList = JacksonUtil.jsonToList(bMeeting.getApplyCopyUserIds(), Long.class);
        List<String> applyUserIdDingIdList = applyUserIdLongList.stream().map(id -> {
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(id);
            if (Objects.nonNull(userBasicInfoVo)) {
                return userBasicInfoVo.getDingId();
            }
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
        meetingProcessRefInfoDTO.setMeetingJoinUserDingIds(joinUserIdDingIdList);
        meetingProcessRefInfoDTO.setApplyCopyUserDingIds(applyUserIdDingIdList);

    }

    // 检查时间
    private CommonResponse<?> checkTime(LocalDateTime startTime, LocalDateTime endTime, Long meetingRoomId, Long meetingId){

        if(startTime.isAfter(endTime)){
            return CommonResponse.validateError("开始时间不能在结束时间之后，请联系管理员！");
        }

        if(!isTimeValid(startTime)){
            return CommonResponse.validateError("开始时间不正确！");
        }

        if(!isTimeValid(endTime)){
            return CommonResponse.validateError("结束时间不正确！");
        }

        if(Objects.isNull(meetingId)){
            // 如果开始时间小于计算的时间（比如当前31分计算成30分），则返回错误
            LocalDateTime lastQuarterTime = getLastQuarterTime(LocalDateTime.now());
            if(startTime.isBefore(lastQuarterTime)){
                String lastQuarterTimeStr = lastQuarterTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                return CommonResponse.validateError(String.format("开始时间不能在"+ lastQuarterTimeStr +"之前！"));
            }
        }

        String meetingStartTimeStr = customDictService.getValue("MeetingStartTime");
        String meetingEndTimeStr = customDictService.getValue("MeetingEndTime");
        // 转换meetingStartTimeStr和meetingEndTimeStr时间
        if(StrUtil.isBlank(meetingStartTimeStr) || StrUtil.isBlank(meetingEndTimeStr)){
            return CommonResponse.validateError("系统配置的会议开始时间或结束时间为空，请联系管理员！");
        }

        // 转换配置时间为LocalTime
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        LocalTime meetingStartTimePart = LocalTime.parse(meetingStartTimeStr, timeFormatter);
        LocalTime meetingEndTimePart = LocalTime.parse(meetingEndTimeStr, timeFormatter);

        // 使用原日期的年月日 + 配置时间组合成新的时间
        LocalDateTime meetingStartTime = LocalDateTime.of(
                startTime.toLocalDate(),
                meetingStartTimePart
        );

        LocalDateTime meetingEndTime = LocalDateTime.of(
                endTime.toLocalDate(),
                meetingEndTimePart
        );

        if(startTime.isBefore(meetingStartTime)){
            return CommonResponse.validateError("选择的最开始会议开始时间不能小于开始当天系统最小能选的会议开始时间！");
        }
        if(endTime.isAfter(meetingEndTime)){
            return CommonResponse.validateError("选择的最晚会议结束时间不能大于结束当天系统最大能选的会议结束时间！");
        }

        if(Objects.isNull(meetingId)){
            Long count = this.lambdaQuery().eq(BMeeting::getMeetingRoomId, meetingRoomId)
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.REJECT.getStatus())
                    .lt(BMeeting::getStartTime, endTime)
                    .gt(BMeeting::getEndTime, startTime)
                    .count();
            if(count > 0){
                return CommonResponse.validateError("当前选择时间段已被部分或者全部选完！");
            }
        } else {
            Long count = this.lambdaQuery().eq(BMeeting::getMeetingRoomId, meetingRoomId)
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.REJECT.getStatus())
                    .lt(BMeeting::getStartTime, endTime)
                    .gt(BMeeting::getEndTime, startTime)
                    .ne(BMeeting::getId, meetingId)    // 更新的时候去掉自己
                    .count();
            if(count > 0){
                return CommonResponse.error("当前选择时间段已被部分或者全部选完！");
            }
        }
        return CommonResponse.success();
    }

    public boolean isTimeValid(LocalDateTime dateTime) {
        int minute = dateTime.getMinute();
        int second = dateTime.getSecond();
        // 60分钟分成四份0-15 15-30 30-45 45-60(下一小时的0)，控制在00秒
        return (minute == 0 || minute == 15 || minute == 30 || minute == 45) && second == 0;
    }


    // 校验主持人，参会人，抄送人
    private CommonResponse<?> checkUser(SaveMeetingDTO saveMeetingDTO, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {

        Long hostUserId = saveMeetingDTO.getHostUserId();
        List<Long> applyCopyUserIdList = saveMeetingDTO.getApplyCopyUserIdList();
        List<Long> collaboratorUserIdList = saveMeetingDTO.getCollaboratorUserIdList();
        List<Long> meetingJoinUserIds = saveMeetingDTO.getMeetingJoinUserIdsList();

        if(Objects.nonNull(hostUserId)){
            CommonResponse<Object> exist = checkUserExist(hostUserId, userBasicInfoVoMap, "主持人");
            if (!exist.isStatus()) return exist;
        }
        if(CollectionUtil.isNotEmpty(applyCopyUserIdList)){
            CommonResponse<Object> exist = checkUserExist(applyCopyUserIdList, userBasicInfoVoMap, "抄送人");
            if (!exist.isStatus()) return exist;
        }
        if(Objects.nonNull(meetingJoinUserIds)){
            CommonResponse<Object> exist = checkUserExist(meetingJoinUserIds, userBasicInfoVoMap, "参会人");
            if (!exist.isStatus()) return exist;
        }
        if(CollectionUtil.isNotEmpty(collaboratorUserIdList)){
            CommonResponse<Object> exist = checkUserExist(collaboratorUserIdList, userBasicInfoVoMap, "协作人");
            if (!exist.isStatus()) return exist;
        }
        return CommonResponse.success();
    }

    private CommonResponse<Object> checkUserExist(String responsibleUserIds, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {
        // responsibleUserIds json数组转化成List<Long>，判断是否存在
        List<Long> userIds = JacksonUtil.jsonToList(responsibleUserIds, Long.class);
        if(Objects.isNull(userIds)){
            return CommonResponse.validateError( businessName + "ids格式错误，请联系管理员！");
        }
        // 校验不能重复
        if(userIds.size() != userIds.stream().distinct().count()){
            return CommonResponse.validateError(businessName + "用户ID重复，请检查");
        }
        List<Long> exist = userIds.stream()
                .filter(id -> !userBasicInfoVoMap.containsKey(id))
                .collect(Collectors.toList());
        if (!exist.isEmpty()) {
            return CommonResponse.validateError(businessName + "用户ID不存在：" + exist);
        }
        return CommonResponse.success();
    }


    private CommonResponse<Object> checkUserExist(List<Long> userIds, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {

        // 校验不能重复
        if(userIds.size() != userIds.stream().distinct().count()){
            return CommonResponse.validateError(businessName + "用户ID重复，请检查");
        }

        List<Long> exist = userIds.stream()
                .filter(id -> !userBasicInfoVoMap.containsKey(id))
                .collect(Collectors.toList());
        if (!exist.isEmpty()) {
            return CommonResponse.validateError(businessName + "用户ID不存在：" + exist);
        }
        return CommonResponse.success();
    }

    private CommonResponse<Object> checkUserExist(Long userId, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {
        if(!userBasicInfoVoMap.containsKey(userId)){
            return CommonResponse.validateError(businessName + "用户ID不存在：" + userId);
        }
        return CommonResponse.success();
    }

    /**
     * 获取是否锁定
     */
    public CommonResponse<?> getLockMeetingOpt(BMeetingRoom meetingRoom, Long loginId) {
        if(meetingRoom.getLockSign()){
            String applyUserIds = meetingRoom.getApplyUserIds();
            List<Long> applyUserIdList = JacksonUtil.jsonToList(applyUserIds, Long.class);
            if(CollectionUtil.isEmpty(applyUserIdList)){
                return CommonResponse.validateError("会议室已被锁定，当前会议室没有审批人，无法操作!");
            }
            if (applyUserIdList.contains(loginId)) {
                return CommonResponse.success();
            } else {
                return CommonResponse.error("会议室已被锁定，您不是当前会议室的审批人，无法操作");
            }
        } else {
            return CommonResponse.success();
        }
    }

    /**
     * 发送卡片消息
     * @param meetingRefInfoDTO
     */
    public void sendCardMsg(BProcess process, MeetingRefInfoDTO meetingRefInfoDTO, MeetingSendCardTypeEnum sendCardTypeEnum) {
        // 发送会议邀请通知
        String dingDingMeetingNotifyId = customDictService.getValue("DingDingMeetingNotifyId");
        Map<String, String> cardParamMap = meetingRefInfoDTO.getCardParamMap();
        String mettingTitle = cardParamMap.get("meeting_title");

        String titleJoin = MeetingSendCardTypeEnum.INVITE.equals(sendCardTypeEnum) ? mettingTitle + "邀请您参加会议，注意协调时间参与" : "会议取消通知！";
        cardParamMap.put("meeting_title", titleJoin);
        cardParamMap.put("req_url",
                String.format("dingtalk://dingtalkclient/page/link?pc_slide=true&url=%s",
                        URLEncodeUtil.encode(String.format("%s/%s", spaceFusionBasicFeignService.dictGet(SfCoreDictGlobalConstant.OA_WEB_APPLY_DOMAIN).getInfo()
                                , process.getId())) )
        );
        // 复制map
        Map<String, String> cardParamMapSendToInvite = new HashMap<>(cardParamMap);

        // 异步发送通知
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            dingDingUtil.sendCardMessage(cardParamMapSendToInvite, meetingRefInfoDTO.getMeetingJoinUserDingIds(), dingDingMeetingNotifyId);
        });

        // 发送给抄送人
        if(CollectionUtil.isNotEmpty(meetingRefInfoDTO.getApplyCopyUserDingIds())){
            String titleCopy = MeetingSendCardTypeEnum.INVITE.equals(sendCardTypeEnum) ? mettingTitle + "发起了会议【"+ meetingRefInfoDTO.getSubject() +"】并抄送给你，点击查看会议信息" : "会议取消通知！";
            cardParamMap.put("meeting_title", titleCopy);
            // 复制map
            Map<String, String> cardParamMapSendToCopy = new HashMap<>(cardParamMap);
            // 异步发送通知
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                dingDingUtil.sendCardMessage(cardParamMapSendToCopy, meetingRefInfoDTO.getApplyCopyUserDingIds(), dingDingMeetingNotifyId);
            });
        }

    }

    /**
     * 会议拒绝，更新状态
     */
    public void processMeetingReject(Long meetingId) {
        BMeeting meeting = this.getById(meetingId);
        boolean update = this.lambdaUpdate()
                .eq(BMeeting::getId, meeting.getId())
                .set(BMeeting::getStatus, MeetingStatusEnum.REJECT)
                .set(BMeeting::getUpdateTime, LocalDateTime.now()) // 按需添加更新时间
                .update();
        if(!update){
            throw new InvalidParamException("更新会议状态失败");
        }
    }

    @Override
    public List<MeetingExportToSendVo> listToExportSend(QueryMeetingExportToSendDTO queryDto) {
        queryDto.setMeetingStatusEnum(MeetingStatusEnum.PROCESS_COMPLETED);
        // 查询数据
        List<MeetingExportToSendVo> meetingExportToSendVoList = meetingMapper.listToExportSend(queryDto);
        if(CollectionUtil.isNotEmpty(meetingExportToSendVoList)){
            // 查询用户Map映射
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            Map<Long, String> deptNameMap = spaceFusionBasicFeignService.nameMapped().getInfo();
            meetingExportToSendVoList.forEach(meetingExportToSendVo -> {
                // 转换日期
                meetingExportToSendVo.convertTime();
                // 转换subject
                meetingExportToSendVo.convertSubject();
                // 主持人
                UserBasicInfoVo hostUser = userBasicInfoVoMap.get(meetingExportToSendVo.getHostUserId());
                meetingExportToSendVo.setHostUserName(Objects.nonNull(hostUser) ? hostUser.getNickname() : null);

                // 参加人员
                List<Long> meetingJoinUserIds = JacksonUtil.jsonToList(meetingExportToSendVo.getMeetingJoinUserIds(), Long.class);
                if(CollectionUtil.isNotEmpty(meetingJoinUserIds)){
                    // 获取名字、隔开
                    List<String> meetingJoinUserIdNames = meetingJoinUserIds.stream().map(userId -> {
                        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(userId);
                        return Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
                    }).filter(Objects::nonNull).collect(Collectors.toList());
                    meetingExportToSendVo.setMeetingJoinUserIdNames(String.join(",", meetingJoinUserIdNames));
                }
                meetingExportToSendVo.setChargeDeptName(deptNameMap.get(meetingExportToSendVo.getChargeDeptId()));
                UserBasicInfoVo createUser = userBasicInfoVoMap.get(meetingExportToSendVo.getCreateUserId());
                meetingExportToSendVo.setCreateUserName(Objects.nonNull(createUser) ? createUser.getNickname() : null);
            });
        }
        return meetingExportToSendVoList;
    }

    public CommonResponse<List<MeetingJoinUserConflictVo>> joinUserConflict(QueryMeetingJoinUserConflictDTO queryDto){
        CommonResponse<?> checkParams = queryDto.checkParams();
        if(!checkParams.isStatus()){
            return CommonResponse.validateError(checkParams.getMsg());
        }
        List<MeetingConflictVo> meetingConflictVoList = meetingMapper.joinUserConflict(queryDto);
        if(CollectionUtil.isNotEmpty(meetingConflictVoList)){
            // 查询用户Map映射
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            // 根据不同的参会人id分组，转换成MeetingJoinUserConflictVo List
            Map<Long, List<MeetingConflictVo>> meetingConflictVoMap = meetingConflictVoList.stream().collect(Collectors.groupingBy(MeetingConflictVo::getMeetingJoinUserId));
            List<MeetingJoinUserConflictVo> meetingJoinUserConflictVoList = new ArrayList<>();
            meetingConflictVoMap.forEach((meetingJoinUserId, meetingConflictVoInList) -> {
                MeetingJoinUserConflictVo meetingJoinUserConflictVo = new MeetingJoinUserConflictVo();
                meetingJoinUserConflictVo.setMeetingJoinUserId(meetingJoinUserId);
                meetingJoinUserConflictVo.setMeetingJoinUserName(userBasicInfoVoMap.get(meetingJoinUserId).getNickname());
                List<MeetingJoinUserConflictDetailVo> meetingJoinUserConflictDetailVoList = new ArrayList<>();
                if(CollectionUtil.isNotEmpty(meetingConflictVoInList)) {
                    meetingConflictVoInList.forEach(meetingConflictVo -> {
                        MeetingJoinUserConflictDetailVo meetingJoinUserConflictDetailVo = new MeetingJoinUserConflictDetailVo();
                        meetingJoinUserConflictDetailVo.setSubject(meetingConflictVo.getSubject());
                        meetingJoinUserConflictDetailVo.setStartTime(meetingConflictVo.getStartTime());
                        meetingJoinUserConflictDetailVo.setEndTime(meetingConflictVo.getEndTime());
                        meetingJoinUserConflictDetailVoList.add(meetingJoinUserConflictDetailVo);
                    });
                    meetingJoinUserConflictVo.setMeetingJoinUserConflictDetailVoList(meetingJoinUserConflictDetailVoList);
                }
                meetingJoinUserConflictVoList.add(meetingJoinUserConflictVo);
            });
            return CommonResponse.success(meetingJoinUserConflictVoList);
        }
        return CommonResponse.success();
    }

    @Override
    public List<MeetingRoomUseInfoVo> listMeetingRoomUseInfo(QueryMeetingRoomUseDTO queryDto) {

        List<BMeeting> meetingList = null;
        if(Objects.isNull(queryDto.getMeetingId())){
            meetingList = this.lambdaQuery().eq(BMeeting::getMeetingRoomId, queryDto.getMeetingRoomId())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.REJECT.getStatus())
                    .lt(BMeeting::getStartTime, queryDto.getEndTime())
                    .gt(BMeeting::getEndTime, queryDto.getStartTime()).list();
        } else {
            meetingList = this.lambdaQuery().eq(BMeeting::getMeetingRoomId, queryDto.getMeetingRoomId())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.REJECT.getStatus())
                    .lt(BMeeting::getStartTime, queryDto.getEndTime())
                    .gt(BMeeting::getEndTime, queryDto.getStartTime())
                    .ne(BMeeting::getId, queryDto.getMeetingId())    // 更新的时候去掉自己
                    .list();
        }
        if (CollectionUtil.isNotEmpty(meetingList)) {
            List<MeetingRoomUseInfoVo> meetingRoomUseInfoVoList = meetingList.stream().map(meeting -> {
                return new MeetingRoomUseInfoVo(
                        meeting.getId(),
                        meeting.getSubject(),
                        meeting.getStartTime(),
                        meeting.getEndTime(),
                        meeting.getPromoterUserId(),
                        meeting.getMeetingRoomId(),
                        meeting.getCollaboratorUserIds(),
                        meeting.getStatus()
                );
            }).collect(Collectors.toList());
            return meetingRoomUseInfoVoList;
        }
        return Collections.emptyList();
    }

    private LocalDateTime getLastQuarterTime(LocalDateTime dateTime) {
        int minute = dateTime.getMinute();
        int adjust = minute % 15;
        return dateTime.minusMinutes(adjust)
                .withSecond(0)
                .withNano(0);
    }
}
