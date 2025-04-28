package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingRoomLimitTimeTypeEnum;
import com.ht.cloud.model.dto.meeting.MeetingRoomUpdateSortDTO;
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
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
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

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> saveMeetingRoom(SaveMeetingRoomDTO saveMeetingRoomDTO, Long loginId){
        // 校验addMettingRoomDTO里面的责任人，审批人，默认抄送人
        CommonResponse<?> checkUserResponse = checkMeetingRoomUser(saveMeetingRoomDTO);
        if(!checkUserResponse.isStatus()){
            return checkUserResponse;
        }

        List<String> meetingRoomDeviceIds = saveMeetingRoomDTO.getMeetingRoomDeviceIds();
        List<SMeetingDeviceConfig> sMettingDeviceConfigList = null;
        if(CollectionUtils.isNotEmpty(meetingRoomDeviceIds)){
            // 校验设备id不能重复
            if(meetingRoomDeviceIds.size() != meetingRoomDeviceIds.stream().distinct().count()){
                return CommonResponse.errorMsg("设备id不能重复");
            }

            List<Long> meetingRoomDeviceIdsCollect = meetingRoomDeviceIds.stream().map(Long::valueOf).collect(Collectors.toList());
            // 查询设备信息，并拼接字符串，如果查不到则返回查不到
            sMettingDeviceConfigList = meetingDeviceConfigService.listByIds(meetingRoomDeviceIdsCollect);
            if(CollectionUtils.isEmpty(sMettingDeviceConfigList)){
                return CommonResponse.errorMsg("设备信息不存在");
            }
        }

        if(Objects.nonNull(saveMeetingRoomDTO.getId())){
            BMeetingRoom bMeetingRoomOld = this.getById(saveMeetingRoomDTO.getId());
            if(Objects.isNull(bMeetingRoomOld)){
                return CommonResponse.errorMsg("更新会议室记录不存在，请联系管理员！");
            }
            // 查询同名会议室，排除自己id
            List<BMeetingRoom> bMeetingRoomList = this.lambdaQuery().eq(BMeetingRoom::getName, saveMeetingRoomDTO.getName()).ne(BMeetingRoom::getId, saveMeetingRoomDTO.getId()).list();
            if(CollectionUtil.isNotEmpty(bMeetingRoomList)){
                return CommonResponse.errorMsg("会议室名称重复，请重新输入");
            }
        } else {
            List<BMeetingRoom> bMeetingRoomList = this.lambdaQuery().eq(BMeetingRoom::getName, saveMeetingRoomDTO.getName()).list();
            if(CollectionUtil.isNotEmpty(bMeetingRoomList)){
                return CommonResponse.errorMsg("会议室名称重复，请重新输入");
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
        // 先默认不限制
        bMeetingRoom.setLimitTimeType(MeetingRoomLimitTimeTypeEnum.NO_LIMIT);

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

    public void saveData(BMeetingRoom bMeetingRoom, List<SMeetingDeviceConfig> meetingDeviceConfigList, boolean isUpdate){
        try {
            boolean save = this.saveOrUpdate(bMeetingRoom);
            if (!save) {
                log.error("会议室信息保存失败 save=false");
                throw new InvalidParamException("会议室信息保存失败 save=false");
            }
        } catch (DuplicateKeyException e){
            log.error("会议室名称重复，请重新编辑名称！", e);
            throw new InvalidParamException("会议室名称重复，请重新编辑名称！");
        } catch (Exception e) {
            log.error("会议室信息保存失败", e);
            throw new InvalidParamException("会议室信息保存失败");
        }
        if(isUpdate){
            // 先删除再添加
            meetingRoomDeviceService.lambdaUpdate().eq(RMeetingRoomDevice::getMeetingRoomId, bMeetingRoom.getId()).remove();

            saveMeetingRoomDevice(bMeetingRoom, meetingDeviceConfigList);
        } else {
            saveMeetingRoomDevice(bMeetingRoom, meetingDeviceConfigList);
        }
    }

    /**
     * 根据List<MeetingRoomUpdateSortDTO>批量更新排序值，如果更新失败则全部回滚
     * @param List<MeetingRoomUpdateSortDTO>
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void updateSort(List<MeetingRoomUpdateSortDTO> meetingRoomUpdateSortDTOList) {
        List<BMeetingRoom> bMeetingRoomList = meetingRoomUpdateSortDTOList.stream().map(meetingRoomUpdateSortDTO -> {
            BMeetingRoom bMeetingRoom = new BMeetingRoom();
            bMeetingRoom.setId(meetingRoomUpdateSortDTO.getId());
            bMeetingRoom.setSort(meetingRoomUpdateSortDTO.getSort());
            return bMeetingRoom;
        }).collect(Collectors.toList());
        boolean updateBatch = this.updateBatchById(bMeetingRoomList);
        if(!updateBatch){
            log.error("会议室排序更新失败");
            throw new InvalidParamException("会议室排序更新失败");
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
                throw new InvalidParamException("会议室关联设备保存失败");
            }
        }
    }


    // 校验addMettingRoomDTO里面的责任人，审批人，默认抄送人
    private CommonResponse<?> checkMeetingRoomUser(SaveMeetingRoomDTO saveMeetingRoomDTO) {
        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        List<Long> responsibleUserIdList = saveMeetingRoomDTO.getResponsibleUserIdList();
        List<Long> applyUserIdList = saveMeetingRoomDTO.getApplyUserIdList();
        List<Long> applyCopyUserIdList = saveMeetingRoomDTO.getApplyCopyUserIdList();
        List<Long> serviceStaffUserIdList = saveMeetingRoomDTO.getServiceStaffUserIdList();

        if(CollectionUtil.isNotEmpty(responsibleUserIdList)){
            CommonResponse<Object> exist = checkUserExist(responsibleUserIdList, userBasicInfoVoMap, "会议室责任人");
            if (!exist.isStatus()) return exist;
        }
        if(saveMeetingRoomDTO.getNeedApply()){
            if(CollectionUtil.isEmpty(applyUserIdList)){
                return CommonResponse.error("已选择需要审批，则需要选择审批人！");
            }
            CommonResponse<Object> exist = checkUserExist(applyUserIdList, userBasicInfoVoMap, "会议室审批人");
            if (!exist.isStatus()) return exist;
        }
        if(CollectionUtil.isNotEmpty(applyCopyUserIdList)){
            CommonResponse<Object> exist = checkUserExist(applyCopyUserIdList, userBasicInfoVoMap, "会议室默认抄送人");
            if (!exist.isStatus()) return exist;
        }
        if(CollectionUtil.isNotEmpty(serviceStaffUserIdList)){
            CommonResponse<Object> exist = checkUserExist(serviceStaffUserIdList, userBasicInfoVoMap, "会议室服务人员");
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

    private CommonResponse<Object> checkUserExist(List<Long> userIds, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {

        // 校验不能重复
        if(userIds.size() != userIds.stream().distinct().count()){
            return CommonResponse.validateError(businessName + "用户ID重复，请检查");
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
