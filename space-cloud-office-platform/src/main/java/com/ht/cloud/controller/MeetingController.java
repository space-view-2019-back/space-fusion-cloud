package com.ht.cloud.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.validation.ValidationUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingUnionDebugTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.dto.MergeExcelDTO;
import com.ht.cloud.model.dto.meeting.MeetingRoomUseInfoExcelReadDTO;
import com.ht.cloud.model.dto.meeting.QueryAppointDateMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingExportToSendDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingJoinUserConflictDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomUseDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDraftDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingProcessDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.StartMeetingProcessDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.RMeetingJoinUser;
import com.ht.cloud.model.entity.RMeetingRoomDevice;
import com.ht.cloud.model.vo.meeting.MeetingDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingExportToSendVo;
import com.ht.cloud.model.vo.meeting.MeetingJoinUserConflictVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomUseInfoVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ExcelUtils;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.javassist.expr.NewArray;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 会议管理控制器
 * 处理会议增删改查
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "会议管理")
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

    @Autowired
    private IDCustomDictService dictService;

    @Autowired
    private IRMeetingRoomDeviceService meetingRoomDeviceService;

    @Autowired
    private IRMeetingJoinUserService meetingJoinUserService;

    /**
     * 保存或更新会议草稿
     */
    @SatPermission(apiDesc = "保存或更新会议草稿")
    @PostMapping("/saveDraft")
    public CommonResponse<?> saveDraft(@RequestBody SaveMeetingDraftDTO saveMeetingDraftDTO) {
        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 保存会议草稿
        return meetingService.saveDraft(saveMeetingDraftDTO, loginId);
    }


    /**
     * 保存或更新会议，并发起流程
     *
     * @param saveMeetingDTO
     * @return 处理结果
     */
    @SatPermission(apiDesc = "保存或更新会议，并发起流程")
    @PostMapping("/saveMeeting")
    public CommonResponse<?> saveMeeting(@RequestBody @Valid SaveMeetingDTO saveMeetingDTO) {

        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 添加会议
        return meetingService.saveMeeting(saveMeetingDTO, loginId);
    }

/*    @SatPermission(apiDesc = "直接发起会议流程")
    @PostMapping("/startMeetingProcess")
    public CommonResponse<?> startMeetingProcess(@RequestBody @Valid StartMeetingProcessDTO startMeetingProcessDTO) {
        return meetingService.startMeetingProcess(startMeetingProcessDTO, SpaceFusionStpUtil.getLoginId());
    }*/

    /**
     * 查询指定日期的会议列表
     *
     * @param saveMeetingDTO
     * @return
     */
    @SatPermission(apiDesc = "查询指定日期的会议列表")
    @PostMapping("/listAppointDateMeeting")
    public CommonResponse<List<MeetingVo>> listAppointDateMeeting(@RequestBody @Valid QueryAppointDateMeetingDTO saveMeetingDTO) {

        LocalDate appoint = saveMeetingDTO.getAppointDate();
        LocalDateTime appointStart = appoint.atStartOfDay(); // 今天00:00
        LocalDateTime appointEnd = appoint.atTime(23, 59, 59, 999999); // 后天23:59:59.999999

        // 查询指定日期的会议列表
        List<BMeeting> meetingList = meetingService.lambdaQuery().select().eq(BMeeting::getMeetingRoomId, saveMeetingDTO.getMeetingRoomId())
                .le(BMeeting::getStartTime, appointEnd) // 开始时间 <= 指定那一天结束时间
                .ge(BMeeting::getEndTime, appointStart) // 结束时间 >= 指定那一天开始时间
                .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                .ne(BMeeting::getStatus, MeetingStatusEnum.REJECT.getStatus()).list();
        // 转成MeetingVo
        if (CollectionUtil.isNotEmpty(meetingList)) {
            List<MeetingVo> meetingVoList = meetingList.stream().map(bMeeting -> {
                MeetingVo meetingVo = new MeetingVo()
                        .setId(bMeeting.getId())
                        .setSubject(bMeeting.getSubject())
                        .setStartTime(bMeeting.getStartTime())
                        .setEndTime(bMeeting.getEndTime())
                        .setPromoterUserId(bMeeting.getPromoterUserId())
                        .setMeetingRoomId(bMeeting.getMeetingRoomId())
                        .setCollaboratorUserIds(bMeeting.getCollaboratorUserIds())
                        .setStatus(bMeeting.getStatus());
                return meetingVo;
            }).sorted(Comparator.comparing(MeetingVo::getStartTime)).collect(Collectors.toList());
            return CommonResponse.success(meetingVoList);
        }
        return CommonResponse.success(Collections.emptyList());
    }

    /**
     * 查询详情
     */
    @SatPermission(apiDesc = "查询详情")
    @PostMapping("/detail")
    public CommonResponse<MeetingDetailVo> detail(@RequestParam Long id) {
        BMeeting bMeeting = meetingService.getById(id);
        MeetingDetailVo meetingDetailVo = new MeetingDetailVo();
        meetingDetailVo.setBMeeting(bMeeting);
        if(Objects.nonNull(bMeeting)){
            Long meetingRoomId = bMeeting.getMeetingRoomId();
            BMeetingRoom bMeetingRoom = meetingRoomService.getById(meetingRoomId);
            meetingDetailVo.setBMeetingRoom(bMeetingRoom);
        }
        return CommonResponse.success(meetingDetailVo);
    }

    /**
     * 取消会议
     */
    @SatPermission(apiDesc = "取消会议")
    @PostMapping("/cancelMeeting")
    public CommonResponse<?> cancelMeeting(@RequestParam("id") Long id) {

        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 需要撤销会议数据
        boolean isNeedCancelMeeting = true;
        // 添加会议
        return meetingService.cancelMeeting(id, loginId, isNeedCancelMeeting);
    }

    /**
     * 会议管理 - 查询会议列表
     */
    @SatPermission(apiDesc = "会议管理 - 查询会议列表")
    @PostMapping("/listPage")
    public CommonResponse<Page<MeetingPageVo>> listPage(@RequestBody QueryMeetingDTO queryDto) {

        // 检验参数
        CommonResponse<?> checkParams = queryDto.checkParams();
        if (!checkParams.isStatus()) {
            return CommonResponse.validateError(checkParams.getMsg());
        }

        queryDto.makeParam();

        List<Long> leaderMeetingJoinUserIdsList = queryDto.getLeaderMeetingJoinUserIdsList();
        List<Long> meetingJoinUserIdsList = queryDto.getMeetingJoinUserIdsList();
        // 两者都存在的时候取交集，交集是空则返回空page，只有领导参会人存在的情况参会人就是领导参会人
        if(CollectionUtil.isNotEmpty(leaderMeetingJoinUserIdsList)){
            if(CollectionUtil.isNotEmpty(meetingJoinUserIdsList)) {
                // 取 leaderMeetingJoinUserIdsList和meetingJoinUserIdsList的交集 得到新的List
                List<Long> collectSameJoinUserList = leaderMeetingJoinUserIdsList.stream().filter(meetingJoinUserIdsList::contains).collect(Collectors.toList());
                if (CollectionUtil.isEmpty(collectSameJoinUserList)) {
                    // 返回空page
                    return CommonResponse.success(Page.of(queryDto.getCurrent(), queryDto.getSize(), 0, true));
                }
                queryDto.setMeetingJoinUserIdsList(collectSameJoinUserList);
            } else {
                // 领导存在，参会不存在，领导就直接是参会人
                queryDto.setMeetingJoinUserIdsList(leaderMeetingJoinUserIdsList);
            }
        }

        Page<MeetingPageVo> meetingPageVoPage = meetingService.listPage(queryDto);
        List<MeetingPageVo> records = meetingPageVoPage.getRecords();
        if (CollectionUtil.isNotEmpty(records)) {
            List<Long> resultRoomIds = records.stream().map(MeetingPageVo::getMeetingRoomId).distinct().collect(Collectors.toList());
            // 查询所有会议室关联的设备信息
            List<RMeetingRoomDevice> meetingRoomDeviceList = meetingRoomDeviceService.lambdaQuery().select().in(RMeetingRoomDevice::getMeetingRoomId, resultRoomIds).list();
            Map<Long, List<RMeetingRoomDevice>> rmeetingRoomDeviceListMap = new HashMap<>();

            if (CollectionUtil.isNotEmpty(meetingRoomDeviceList)) {
                rmeetingRoomDeviceListMap.putAll(meetingRoomDeviceList.stream().collect(Collectors.groupingBy(RMeetingRoomDevice::getMeetingRoomId)));
            }
            LocalDateTime now = LocalDateTime.now();
            records.forEach(meetingPageVo -> {
                // 设备名称List
                meetingPageVo.setMeetingRoomDeviceIds(JacksonUtil.toJsonString(rmeetingRoomDeviceListMap.getOrDefault(meetingPageVo.getMeetingRoomId(), new ArrayList<>()).stream().map(RMeetingRoomDevice::getDeviceId)
                        .filter(Objects::nonNull).map(String::valueOf).collect(Collectors.toList())));
                meetingPageVo.setServerSystemTime(now);
            });
        }


        return CommonResponse.success(meetingPageVoPage);
    }

    /**
     * 获取系统时间
     */
    @SatPermission(apiDesc = "获取系统时间")
    @GetMapping("/getSystemTime")
    public CommonResponse<String> getSystemTime() {
        return CommonResponse.success(DateUtil.format(new Date(), "yyyy-MM-dd HH:mm:ss"));
    }


    /**
     * 导入会议室使用情况
     */
    @SatPermission(apiDesc = "导入会议室使用情况")
    @PostMapping("/importMeetingRoomUse")
    public CommonResponse<?> importMeetingRoomUse(@RequestParam("file") MultipartFile file) {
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
            Map<String, UserBasicInfoVo> userNameToIdMap = userBasicInfoVoList.stream().collect(Collectors.toMap(UserBasicInfoVo::getNickname, Function.identity()));
            // 会议室信息转换成会议室名字对应id的Map
            Map<String, Long> roomNameToIdMap = meetingRoomService.list().stream().collect(Collectors.toMap(BMeetingRoom::getName, BMeetingRoom::getId));
            //数据校验
            for (int dataIdx = 0; dataIdx < dataList.size(); dataIdx++) {
                MeetingRoomUseInfoExcelReadDTO data = dataList.get(dataIdx);
                int sort = dataIdx + 2;
//                validUserName("会议预订人",sort,userNameToIdMap,data.getBooker());
//                validUserName("主持人",sort,userNameToIdMap,data.calcHost());
//                data.splitUser(data.getParticipants()).forEach(participant -> {
//                    validUserName("参会人员",sort,userNameToIdMap,participant);
//                });
                validMeetingRoom("会议室", sort, roomNameToIdMap, data.getMeetingRoom());
            }
            List<RMeetingJoinUser> addJoinUserList = new ArrayList<>();
            meetingService.saveBatch(dataList.stream().map(item -> item.transEty(roomNameToIdMap, userNameToIdMap, addJoinUserList)).toList());
            if (CollectionUtil.isNotEmpty(addJoinUserList)) {
                meetingJoinUserService.saveBatch(addJoinUserList);
            }
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
        return CommonResponse.success();
    }

    private void validUserName(String from, int sort, Map<String, UserBasicInfoVo> userNameToIdMap, String userName) {
        if (StrUtil.isBlank(userName)
                || !userNameToIdMap.containsKey(userName)) {
           throw new InvalidParamException(String.format("第 %s 行，%s数据异常：当前值：%s", sort, from, userName));
        }
    }

    private void validMeetingRoom(String from, int sort, Map<String, Long> roomNameToIdMap, String roomName) {
        if (StrUtil.isBlank(roomName)
                || !roomNameToIdMap.containsKey(roomName)) {
           throw new InvalidParamException(String.format("第 %s 行，%s数据异常：当前值：%s", sort, from, roomName));
        }
    }

    /**
     * 会表列表导出
     */
    @SatPermission(apiDesc = "会表列表导出")
    @PostMapping("/excelExport")
    public CommonResponse<?> excelExport(@RequestBody QueryMeetingExportToSendDTO queryDto, HttpServletResponse response) {
        // 如果前端没传开始和结束时间，则生成这周的开始时间和结束时间
        if (queryDto.getStartTime() == null || queryDto.getEndTime() == null) {
            LocalDateTime startTime = LocalDateTime.now().with(DayOfWeek.MONDAY).withHour(0).withMinute(0).withSecond(0).withNano(0);
            LocalDateTime endTime = LocalDateTime.now().with(DayOfWeek.SUNDAY).withHour(23).withMinute(59).withSecond(59).withNano(999999999);
            queryDto.setStartTime(startTime);
            queryDto.setEndTime(endTime);
        }
        CommonResponse<?> checkParams = queryDto.checkParams();
        if (!checkParams.isStatus()) {
            return CommonResponse.error(checkParams.getMsg());
        }
        List<MeetingExportToSendVo> meetingExportToSendVos = meetingService.listToExportSend(queryDto);
        if(CollectionUtil.isEmpty(meetingExportToSendVos)){
            return CommonResponse.error("无可导出记录");
        }
        // 合并单元格
        MergeExcelDTO  mergeExcelDTO = new MergeExcelDTO(0, 0,0,2,"时间");
        File outFile = new File(ServiceUtil.instance.getTempPath()+ String.format("会议记录导出_%s_%s.xlsx", LocalDateTimeUtil.format(queryDto.getStartTime(), DatePattern.NORM_DATE_PATTERN)
                ,LocalDateTimeUtil.format(queryDto.getStartTime(), DatePattern.NORM_DATE_PATTERN)));
        ExcelUtils.writerSheetData(outFile,meetingExportToSendVos.stream().map(item->item.transExcelVo()).collect(Collectors.toUnmodifiableList()),mergeExcelDTO);
        ExcelUtils.outFile(response,outFile);


        return CommonResponse.success();
    }

    /**
     * 参会人同时间参会冲突检测
     */
    @SatPermission(apiDesc = "参会人同时间参会冲突检测")
    @PostMapping("/joinUserConflict")
    public CommonResponse<List<MeetingJoinUserConflictVo>> joinUserConflict(@RequestBody @Valid QueryMeetingJoinUserConflictDTO queryDto) {
        return meetingService.joinUserConflict(queryDto);
    }

    /**
     * 查询会议室在这个时间段内是否被占用，返回具体数据
     */
    @SatPermission(apiDesc = "查询会议室在这个时间段内是否被占用，返回具体数据")
    @PostMapping("/queryMeetingRoomUse")
    public CommonResponse<List<MeetingRoomUseInfoVo>> queryMeetingRoomUse(@RequestBody @Valid QueryMeetingRoomUseDTO queryDto) {
        CommonResponse<?> checkParams = queryDto.checkParams();
        if (!checkParams.isStatus()) {
            return CommonResponse.error(checkParams.getMsg());
        }
        List<MeetingRoomUseInfoVo> meetingRoomUseInfoVos = meetingService.listMeetingRoomUseInfo(queryDto);
        return CommonResponse.success(meetingRoomUseInfoVos);
    }
}
