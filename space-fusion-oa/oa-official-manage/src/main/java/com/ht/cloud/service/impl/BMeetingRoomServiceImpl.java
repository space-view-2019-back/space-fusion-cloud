package com.ht.cloud.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.dao.mapper.BMeetingRoomMapper;
import com.ht.cloud.model.entity.RMeetingRoomDevice;
import com.ht.cloud.model.entity.SMeetingDeviceConfig;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.ht.cloud.service.IBMeetingRoomService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IRMeetingRoomDeviceService;
import com.ht.cloud.service.ISMeetingDeviceConfigService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.CompareListUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 会议室信息表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@Slf4j
@Service
public class BMeetingRoomServiceImpl extends ServiceImpl<BMeetingRoomMapper, BMeetingRoom> implements IBMeetingRoomService {

    @Autowired
    private ISMeetingDeviceConfigService meetingDeviceConfigService;

    @Autowired
    private IRMeetingRoomDeviceService meetingRoomDeviceService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private BMeetingRoomMapper meetingRoomMapper;

    public CommonResponse<?> saveMeetingRoom(SaveMeetingRoomDTO saveMeetingRoomDTO, Long loginId){
        // 校验addMettingRoomDTO里面的责任人，审批人，默认抄送人
        CommonResponse<?> checkUserResponse = checkMeetingRoomUser(saveMeetingRoomDTO);
        if(!checkUserResponse.isStatus()){
            return checkUserResponse;
        }

        List<Long> meetingRoomDeviceIds = saveMeetingRoomDTO.getMeetingRoomDeviceIds();
        List<SMeetingDeviceConfig> sMettingDeviceConfigList = null;
        if(CollectionUtils.isNotEmpty(meetingRoomDeviceIds)){
            // 查询设备信息，并拼接字符串，如果查不到则返回查不到
            sMettingDeviceConfigList = meetingDeviceConfigService.listByIds(meetingRoomDeviceIds);
            if(CollectionUtils.isEmpty(sMettingDeviceConfigList)){
                return CommonResponse.errorMsg("设备信息不存在");
            }
        }

        if(Objects.nonNull(saveMeetingRoomDTO.getId())){
            BMeetingRoom bMeetingRoomOld = this.getById(saveMeetingRoomDTO.getId());
            if(Objects.isNull(bMeetingRoomOld)){
                return CommonResponse.errorMsg("更新会议室记录不存在，请联系管理员！");
            }
        }
        boolean isUpdate = Objects.nonNull(saveMeetingRoomDTO.getId());

        BMeetingRoom bMeetingRoom = saveMeetingRoomDTO.transEty();
        if(isUpdate){
            bMeetingRoom.setUpdateUserId(loginId);
            bMeetingRoom.setUpdateTime(LocalDateTime.now());
        } else {
            bMeetingRoom.setCreateUserId(loginId);
            bMeetingRoom.setCreateTime(LocalDateTime.now());
        }
        // 添加会议设以及关联设备
        saveData(bMeetingRoom, sMettingDeviceConfigList, isUpdate);
        return CommonResponse.success();
    }

    @Override
    public Page<MeetingRoomVo> listPage(QueryMeetingRoomDTO queryDto) {
        return meetingRoomMapper.listPage(queryDto);
    }

    /**
     * 添加会议设以及关联设备
     * @param bMeetingRoom
     * @param meetingDeviceConfigList
     */
    @Transactional
    public void saveData(BMeetingRoom bMeetingRoom, List<SMeetingDeviceConfig> meetingDeviceConfigList, boolean isUpdate){
        boolean save = this.saveOrUpdate(bMeetingRoom);
        if(!save){
            log.error("会议室信息保存失败");
            throw new RuntimeException("会议室信息保存失败");
        }
        if(isUpdate){
            // 先查询来，如果前后对比不一致才删除再添加
            List<RMeetingRoomDevice> rMeetingRoomDeviceListOld = meetingRoomDeviceService.lambdaQuery().eq(RMeetingRoomDevice::getMeetingRoomId, bMeetingRoom.getId()).list();
            List<Long> oldMeetingDeviceIds = rMeetingRoomDeviceListOld.stream().map(RMeetingRoomDevice::getDeviceId).collect(Collectors.toList());
            List<Long> newMeetingDeviceIds = meetingDeviceConfigList.stream().map(SMeetingDeviceConfig::getId).collect(Collectors.toList());
            boolean isCompareSame = CompareListUtil.compareLongListsIgnoreOrder(oldMeetingDeviceIds, newMeetingDeviceIds);
            if(!isCompareSame){
                // 先删除再添加
                boolean remove = meetingRoomDeviceService.lambdaUpdate().eq(RMeetingRoomDevice::getMeetingRoomId, bMeetingRoom.getId()).remove();
                if(!remove){
                    log.error("更新删除会议室关联设备失败！");
                    throw new RuntimeException("更新删除会议室关联设备失败！");
                }
                saveMeetingRoomDevice(bMeetingRoom, meetingDeviceConfigList);
            }
        } else {
            saveMeetingRoomDevice(bMeetingRoom, meetingDeviceConfigList);
        }
    }

    private void saveMeetingRoomDevice(BMeetingRoom bMeetingRoom, List<SMeetingDeviceConfig> meetingDeviceConfigList) {
        Long meetingRoomId = bMeetingRoom.getId();
        // 添加会议室关联设备
        if(CollectionUtils.isNotEmpty(meetingDeviceConfigList)){
            List<RMeetingRoomDevice> rMettingRoomDeviceList = meetingDeviceConfigList.stream().map(meetingDeviceConfig -> {
                RMeetingRoomDevice meetingRoomDevice = new RMeetingRoomDevice();
                meetingRoomDevice.setMeetingRoomId(meetingRoomId);
                meetingRoomDevice.setDeviceId(meetingDeviceConfig.getId());
                return meetingRoomDevice;
            }).collect(Collectors.toList());
            boolean saveBatch = meetingRoomDeviceService.saveBatch(rMettingRoomDeviceList);
            if(!saveBatch){
                log.error("会议室关联设备保存失败");
                throw new RuntimeException("会议室关联设备保存失败");
            }
        }
    }


    // 校验addMettingRoomDTO里面的责任人，审批人，默认抄送人
    private CommonResponse<?> checkMeetingRoomUser(SaveMeetingRoomDTO saveMeetingRoomDTO) {
        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        String responsibleUserIds = saveMeetingRoomDTO.getResponsibleUserIds();
        String applyUserIds = saveMeetingRoomDTO.getApplyUserIds();
        String applyCopyUserIds = saveMeetingRoomDTO.getApplyCopyUserIds();
        String serviceStaffUserIds = saveMeetingRoomDTO.getServiceStaffUserIds();

        if(StrUtil.isNotBlank(responsibleUserIds)){
            CommonResponse<Object> exist = checkUserExist(responsibleUserIds, userBasicInfoVoMap, "会议室责任人");
            if (!exist.isStatus()) return exist;
        }
        if(saveMeetingRoomDTO.getNeedApply()){
            if(StrUtil.isBlank(applyUserIds)){
                return CommonResponse.error("已选择需要审批，则需要选择审批人！");
            }
            CommonResponse<Object> exist = checkUserExist(applyUserIds, userBasicInfoVoMap, "会议室审批人");
            if (!exist.isStatus()) return exist;
        }
        if(StrUtil.isNotBlank(applyCopyUserIds)){
            CommonResponse<Object> exist = checkUserExist(applyCopyUserIds, userBasicInfoVoMap, "会议室默认抄送人");
            if (!exist.isStatus()) return exist;
        }
        if(StrUtil.isNotBlank(serviceStaffUserIds)){
            CommonResponse<Object> exist = checkUserExist(serviceStaffUserIds, userBasicInfoVoMap, "会议室服务人员");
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
        List<Long> notExist = userIds.stream()
                .filter(id -> !userBasicInfoVoMap.containsKey(id))
                .collect(Collectors.toList());
        if (!notExist.isEmpty()) {
            return CommonResponse.error(businessName + "用户ID不存在：" + notExist);
        }
        return CommonResponse.success();
    }


}
