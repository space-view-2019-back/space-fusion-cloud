package com.ht.cloud.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.dao.mapper.BMeetingMapper;
import com.ht.cloud.model.entity.RMeetingJoinUser;
import com.ht.cloud.service.IBMeetingService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRMeetingJoinUserService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    public CommonResponse<?> saveMeeting(SaveMeetingDTO saveMeetingDTO, Long loginId){

        // 检查时间
        CommonResponse<?> checkTimeResponse = checkTime(saveMeetingDTO);
        if(!checkTimeResponse.isStatus()){
            return checkTimeResponse;
        }

        // 校验主持人，参会人，抄送人
        CommonResponse<?> checkUserResponse = checkUser(saveMeetingDTO);
        if(!checkUserResponse.isStatus()){
            return checkUserResponse;
        }

        boolean isUpdate = Objects.nonNull(saveMeetingDTO.getId());

        if(isUpdate){
            BMeeting bMeetingOld = this.getById(saveMeetingDTO.getId());
            if(Objects.isNull(bMeetingOld)){
                return CommonResponse.error("会议不存在");
            } else {
                if(!Objects.equals(bMeetingOld.getStatus(), MeetingStatusEnum.SUBMIT.getStatus())){
                    return CommonResponse.error("会议已进入流程，无法修改！");
                }
            }
        }

        BMeeting bMeeting = saveMeetingDTO.transEty();
        if(Objects.isNull(bMeeting.getId())){
            bMeeting.setStatus(MeetingStatusEnum.SUBMIT);
            bMeeting.setCreateUserId(loginId);
            bMeeting.setCreateTime(LocalDateTime.now());
            bMeeting.setPromoterUserId(loginId);    // 设置会议发起人为当前登录人
        }else{
            bMeeting.setUpdateUserId(loginId);
            bMeeting.setUpdateTime(LocalDateTime.now());
        }

        try {
            saveData(saveMeetingDTO, bMeeting, isUpdate);
        } catch (Exception e){
            log.error("保存会议异常，请联系管理员！", e);
            return CommonResponse.error("保存会议异常，请联系管理员！" + e.getMessage());
        }

        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> cancelMeeting(Long id, Long loginId) {
        // 查询会议
        BMeeting bMeeting = this.getById(id);
        if(Objects.isNull(bMeeting)){
            return CommonResponse.error("会议不存在");
        } else {
            if(!Objects.equals(bMeeting.getStatus(), MeetingStatusEnum.SUBMIT.getStatus())){
                return CommonResponse.error("会议已进入流程，无法修改！");
            }
            // 校验是否是自己发起的
            if(!Objects.equals(bMeeting.getPromoterUserId(), loginId)){
                return CommonResponse.error("会议发起人不是当前登录人，无法撤销！");
            }
        }
        // 撤销会议
        try {
            cancelMeetingData(bMeeting, loginId);
        } catch (Exception e) {
            log.error("撤销会议异常，请联系管理员！", e);
            return CommonResponse.error("撤销会议异常，请联系管理员！" + e.getMessage());
        }
        return CommonResponse.success();
    }

    public void cancelMeetingData(BMeeting bMeeting, Long loginId){
        bMeeting.setStatus(MeetingStatusEnum.CANCEL);
        bMeeting.setUpdateUserId(loginId);
        bMeeting.setUpdateTime(LocalDateTime.now());
        boolean update = this.updateById(bMeeting);
        if(!update){
            throw new RuntimeException("撤销会议失败！");
        }
    }


    @Transactional
    public void saveData(SaveMeetingDTO saveMeetingDTO,BMeeting bMeeting, boolean isUpdate){
        try {
            boolean success = this.saveOrUpdate(bMeeting);
            if (!success) {
                log.error("会议数据保存失败");
                throw new RuntimeException("会议数据保存失败");
            }
        } catch (DuplicateKeyException e){
            log.error("保存会议失败，请确保选择时间没有与别的会议冲突！", e);
            throw new RuntimeException("保存会议失败，请确保选择时间没有与别的会议冲突！");
        } catch (DataIntegrityViolationException e) {
            log.error("保存会议失败，请确保选择时间没有与别的会议冲突！", e);
            throw new RuntimeException("保存会议失败，请确保选择时间没有与别的会议冲突！");
        } catch (Exception e) {
            log.error("保存会议异常，请联系管理员！", e);
            throw new RuntimeException("保存会议异常，请联系管理员！");
        }
        if(isUpdate){
            // 先删除再添加
            boolean remove = meetingJoinUserService.lambdaUpdate().eq(RMeetingJoinUser::getMeetingId, bMeeting.getId()).remove();
            if(!remove){
                log.error("更新删除参会人信息失败！");
                throw new RuntimeException("更新参会人信息失败！");
            }
            saveMeetingJoinUser(bMeeting, saveMeetingDTO.getMeetingJoinUserIds());
        } else {
            saveMeetingJoinUser(bMeeting, saveMeetingDTO.getMeetingJoinUserIds());
        }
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
            throw new RuntimeException("保存参会人信息失败！");
        }
    }

    // 检查时间
    private CommonResponse<?> checkTime(SaveMeetingDTO saveMeetingDTO){
        LocalDateTime startTime = saveMeetingDTO.getStartTime();
        LocalDateTime endTime = saveMeetingDTO.getEndTime();

        if(startTime.isAfter(endTime)){
            return CommonResponse.error("开始时间不能在结束时间之后，请联系管理员！");
        }

        if(!isTimeValid(startTime)){
            return CommonResponse.error("开始时间不正确！");
        }

        if(!isTimeValid(endTime)){
            return CommonResponse.error("结束时间不正确！");
        }

        String meetingStartTimeStr = customDictService.getValue("MeetingStartTime");
        String meetingEndTimeStr = customDictService.getValue("MeetingEndTime");
        // 转换meetingStartTimeStr和meetingEndTimeStr时间
        if(StrUtil.isBlank(meetingStartTimeStr) || StrUtil.isBlank(meetingEndTimeStr)){
            return CommonResponse.error("系统配置的会议开始时间或结束时间为空，请联系管理员！");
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
            return CommonResponse.error("选择的最开始会议开始时间不能小于开始当天系统最小能选的会议开始时间！");
        }
        if(endTime.isAfter(meetingEndTime)){
            return CommonResponse.error("选择的最晚会议结束时间不能大于结束当天系统最大能选的会议结束时间！");
        }


        if(Objects.isNull(saveMeetingDTO.getId())){
            Long count = this.lambdaQuery().eq(BMeeting::getMeetingRoomId, saveMeetingDTO.getMeetingRoomId())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                    .lt(BMeeting::getStartTime, saveMeetingDTO.getEndTime())
                    .gt(BMeeting::getEndTime, saveMeetingDTO.getStartTime())
                    .count();
            if(count > 0){
                return CommonResponse.error("当前选择时间段已被部分或者全部选完！");
            }
        } else {
            Long count = this.lambdaQuery().eq(BMeeting::getMeetingRoomId, saveMeetingDTO.getMeetingRoomId())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                    .lt(BMeeting::getStartTime, saveMeetingDTO.getEndTime())
                    .gt(BMeeting::getEndTime, saveMeetingDTO.getStartTime())
                    .ne(BMeeting::getId, saveMeetingDTO.getId())    // 更新的时候去掉自己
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
    private CommonResponse<?> checkUser(SaveMeetingDTO saveMeetingDTO) {
        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        String hostUserIds = saveMeetingDTO.getHostUserIds();
        String applyCopyUserIds = saveMeetingDTO.getApplyCopyUserIds();
        List<Long> meetingJoinUserIds = saveMeetingDTO.getMeetingJoinUserIds();

        if(StrUtil.isNotBlank(hostUserIds)){
            CommonResponse<Object> exist = checkUserExist(hostUserIds, userBasicInfoVoMap, "主持人");
            if (!exist.isStatus()) return exist;
        }
        if(StrUtil.isNotBlank(applyCopyUserIds)){
            CommonResponse<Object> exist = checkUserExist(applyCopyUserIds, userBasicInfoVoMap, "抄送人");
            if (!exist.isStatus()) return exist;
        }
        if(Objects.nonNull(meetingJoinUserIds)){
            CommonResponse<Object> exist = checkUserExist(meetingJoinUserIds, userBasicInfoVoMap, "参会人");
            if (!exist.isStatus()) return exist;
        }
        return CommonResponse.success();
    }

    private CommonResponse<Object> checkUserExist(String responsibleUserIds, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {
        // responsibleUserIds json数组转化成List<Long>，判断是否存在
        List<Long> userIds = JacksonUtil.jsonToList(responsibleUserIds, Long.class);
        if(Objects.isNull(userIds)){
            return CommonResponse.error( businessName + "ids格式错误，请联系管理员！");
        }
        List<Long> exist = userIds.stream()
                .filter(id -> !userBasicInfoVoMap.containsKey(id))
                .collect(Collectors.toList());
        if (!exist.isEmpty()) {
            return CommonResponse.error(businessName + "用户ID不存在：" + exist);
        }
        return CommonResponse.success();
    }


    private CommonResponse<Object> checkUserExist(List<Long> userIds, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {
        List<Long> exist = userIds.stream()
                .filter(id -> !userBasicInfoVoMap.containsKey(id))
                .collect(Collectors.toList());
        if (!exist.isEmpty()) {
            return CommonResponse.error(businessName + "用户ID不存在：" + exist);
        }
        return CommonResponse.success();
    }
}
