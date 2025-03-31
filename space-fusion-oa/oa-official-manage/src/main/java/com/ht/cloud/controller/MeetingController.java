package com.ht.cloud.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingTypeShowEnum;
import com.ht.cloud.model.dto.meeting.MeetingRoomUseInfoExcelReadDTO;
import com.ht.cloud.model.dto.meeting.QueryAppointDateMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.StartMeetingProcessDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.vo.meeting.MeetingDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRMeetingRoomDeviceService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.ExcelUtils;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 会议管理控制器
 * 处理会议增删改查
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "会议管理", satellite = false)
@RequestMapping("/meeting")
public class MeetingController {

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
    private IBProcessTemplateService templateService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private IBMeetingRoomService meetingRoomService;


    /**
     * 添加会议
     *
     * @param saveMeetingDTO.processDTO 审批节点请求参数，包含节点ID和处理信息
     * @return 处理结果
     */
    @SatPermission(apiDesc = "添加会议", satellite = false)
    @PostMapping("/saveMeeting")
    public CommonResponse<?> saveMeeting(@RequestBody @Valid SaveMeetingDTO saveMeetingDTO) {
        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 添加会议
        return meetingService.saveMeeting(saveMeetingDTO, loginId);
    }

    /**
     * 发起会议流程
     */
    @SatPermission(apiDesc = "发起会议流程", satellite = false)
    @PostMapping("/startMeetingProcess")
    public CommonResponse<?> startMeetingProcess(@RequestBody @Valid StartMeetingProcessDTO startMeetingProcessDTO) {
        return meetingService.startMeetingProcess(startMeetingProcessDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 查询指定日期的会议列表
     * @param saveMeetingDTO
     * @return
     */
    @SatPermission(apiDesc = "查询指定日期的会议列表", satellite = false)
    @PostMapping("/listAppointDateMeeting")
    public CommonResponse<List<MeetingVo>> listAppointDateMeeting(@RequestBody @Valid QueryAppointDateMeetingDTO saveMeetingDTO) {

        // 查询指定日期的会议列表
        List<BMeeting> meetingList = meetingService.lambdaQuery().select().eq(BMeeting::getId, saveMeetingDTO.getMeetingRoomId())
                .le(BMeeting::getStartTime, saveMeetingDTO.getAppointDate().atStartOfDay())
                .ge(BMeeting::getStartTime, saveMeetingDTO.getAppointDate().atTime(23,59,59,999))
                .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus()).list();
        // 转成MeetingVo
        if(CollectionUtil.isNotEmpty(meetingList)){
            List<MeetingVo> meetingVoList = meetingList.stream().map(bMeeting -> {
                MeetingVo meetingVo = new MeetingVo(bMeeting.getId(), bMeeting.getStartTime(), bMeeting.getEndTime(), bMeeting.getPromoterUserId(), bMeeting.getMeetingRoomId());
                return meetingVo;
            }).collect(Collectors.toList());
            return CommonResponse.success(meetingVoList);
        }
        return CommonResponse.success(Collections.emptyList());
    }

    /**
     * 查询详情
     */
    @SatPermission(apiDesc = "查询详情", satellite = false)
    @GetMapping("/detail/{id}")
    public CommonResponse<MeetingDetailVo> detail(@PathVariable("id") Long id) {
        BMeeting bMeeting = meetingService.getById(id);
        MeetingDetailVo meetingDetailVo = new MeetingDetailVo();
        meetingDetailVo.setBMeeting(bMeeting);
        return CommonResponse.success(meetingDetailVo);
    }

    @SatPermission(apiDesc = "取消会议", satellite = false)
    @PostMapping("/cancelMeeting/{id}")
    public CommonResponse<?> cancelMeeting(@PathVariable("id") Long id) {
        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 添加会议
        return meetingService.cancelMeeting(id, loginId);
    }

    /**
     * 会议管理 - 查询会议列表
     */
    @SatPermission(apiDesc = "会议管理 - 查询会议列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<MeetingPageVo>> listPage(QueryMeetingDTO queryDto) {

        // 检验参数
        CommonResponse<?> checkParams = queryDto.checkParams();
        if(!checkParams.isStatus()){
            return CommonResponse.validateError(checkParams.getMsg());
        }

        // 如果查询的是当前用户相关的会议，则设置当前用户ID
        if(queryDto.getWhetherAboutMe()){
            queryDto.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
        }

        Page<MeetingPageVo> meetingPageVoPage = meetingService.listPage(queryDto);
        List<MeetingPageVo> records = meetingPageVoPage.getRecords();
        if(CollectionUtil.isNotEmpty(records)){
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            records.forEach(meetingPageVo -> {
                meetingPageVo.setMeetingType(MeetingTypeShowEnum.getType(meetingPageVo.getWhetherVideo(), meetingPageVo.getWhetherInSecret()));
                if(Objects.nonNull(meetingPageVo.getHostUserId())){
                    UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(meetingPageVo.getHostUserId());
                    meetingPageVo.setHostUserName(Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null);
                }
            });
        }
        return CommonResponse.success(meetingPageVoPage);
    }

    /**
     * 导入会议室使用情况,从requset读取上传的流
     */
    @SatPermission(apiDesc = "导入会议室使用情况", satellite = false)
    @PostMapping("/importMeetingRoomUse")
    public CommonResponse<?> importMeetingRoomUse(@RequestParam("file") MultipartFile file){
        try (InputStream inputStream = file.getInputStream(); // 自动关闭流
             ExcelReader reader = ExcelUtil.getReader(inputStream)) { // 使用try-with-resources
            List<MeetingRoomUseInfoExcelReadDTO> dataList = ExcelUtils.readerSheetData(
                    reader,
                    "会议室使用情况表",  // 实际sheet名称
                    MeetingRoomUseInfoExcelReadDTO.class
            );
            // 数据校验
            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.validateError("Excel文件中没有有效数据");
            }

            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            // 转换userBasicInfoVoMap获取人名对应的userId
            List<UserBasicInfoVo> userBasicInfoVoList = userBasicInfoVoMap.entrySet().stream().map(entry -> entry.getValue()).collect(Collectors.toList());
            Map<String, Long> userNameToIdMap = userBasicInfoVoList.stream().collect(Collectors.toMap(UserBasicInfoVo::getNickname, UserBasicInfoVo::getId));

            List<String> errors = new ArrayList<>();

            AtomicInteger rowCounter = new AtomicInteger(2); // 从数据行开始计

            // 收集会议室名称
            Set<String> roomNameSet = new HashSet<>();

            // 解析数据
            dataList.forEach(data -> {
                int row = rowCounter.getAndIncrement();
                roomNameSet.add(data.getMeetingRoom());
                try {
                    // 校验进来的数据
                    data.checkParamsWithRow(row);
                    // 检验用户在系统是否存在
                    if (StrUtil.isNotBlank(data.getBooker())) {
                        if (!userNameToIdMap.containsKey(data.getBooker())) {
                            throw new RuntimeException("第" + row + "行：用户" + data.getBooker() + "不存在");
                        }
                    }
                    if (StrUtil.isNotBlank(data.getExternalHost())) {
                        if (!userNameToIdMap.containsKey(data.getExternalHost())) {
                            throw new RuntimeException("第" + row + "行：用户" + data.getExternalHost() + "不存在");
                        }
                    }
                    if (StrUtil.isNotBlank(data.getHost())) {
                        if (!userNameToIdMap.containsKey(data.getHost())) {
                            throw new RuntimeException("第" + row + "行：用户" + data.getHost() + "不存在");
                        }
                    }
                    // 校验外部参会人逗号隔开的字符串
                    if (StrUtil.isNotBlank(data.getExternalParticipants())) {
                        String[] externalParticipants = data.getExternalParticipants().split(",");
                        for (String externalParticipant : externalParticipants) {
                            if (!userNameToIdMap.containsKey(externalParticipant)) {
                                throw new RuntimeException("第" + row + "行：用户" + externalParticipant + "不存在");
                            }
                        }
                    }
                    // 校验参会人逗号隔开的字符串
                    if (StrUtil.isNotBlank(data.getParticipants())) {
                        String[] participants = data.getParticipants().split(",");
                        for (String participant : participants) {
                            if (!userNameToIdMap.containsKey(participant)) {
                                throw new RuntimeException("第" + row + "行：用户" + participant + "不存在");
                            }
                        }
                    }
                } catch (RuntimeException e) {
                    errors.add(e.getMessage());
                }
            });
            if (!errors.isEmpty()) {
                throw new RuntimeException("发现" + errors.size() + "处错误：\n" + String.join("\n", errors));
            }
            // 根据roomNameSet查询会议室信息
            List<BMeetingRoom> meetingRoomList = meetingRoomService.lambdaQuery().select().in(BMeetingRoom::getName, roomNameSet).list();
            if (CollectionUtil.isEmpty(meetingRoomList)) {
                return CommonResponse.validateError("Excel文件中的会议室名称全都对不上");
            }
            // 会议室信息转换成会议室名字对应id的Map
            Map<String, Long> roomNameToIdMap = meetingRoomList.stream().collect(Collectors.toMap(BMeetingRoom::getName, BMeetingRoom::getId));
            dataList.forEach(data -> {
                // 校验会议室名称是否存在
                if (!roomNameToIdMap.containsKey(data.getMeetingRoom())) {
                    throw new RuntimeException("第" + rowCounter.get() + "行：会议室" + data.getMeetingRoom() + "不存在");
                }
            });

            // 调用业务处理方法
//            meetingService.processImportData(dataList);
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
        return CommonResponse.success();
    }

}