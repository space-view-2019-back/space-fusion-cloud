package com.sf.schedule.controller;


import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.schedule.model.dto.ScheduleMessageAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteAndAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteDTO;
import com.sf.schedule.service.IBScheduleMessageTaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息定时任务管理
 *
 * @author system
 */
@Slf4j
@RestController
@RequestMapping("/scheduleMessageManager")
@SatPermission(apiDesc = "消息定时任务管理")
@RequiredArgsConstructor
public class ScheduleMessageController {

    @Autowired
    private IBScheduleMessageTaskService scheduleMessageService;

    /**
     * 新增定时任务
     * @param scheduleMessageAddDTO
     * @return
     */
    @SatPermission(apiDesc = "新增")
    @PostMapping("/add")
    public CommonResponse<?> add(@RequestBody @Valid ScheduleMessageAddDTO scheduleMessageAddDTO) {
        return scheduleMessageService.add(scheduleMessageAddDTO);
    }

    /**
     * 删除并新增定时任务
     * @param scheduleMessageDeleteAndAddDTO
     * @return CommonResponse
     */
    @SatPermission(apiDesc = "删除并新增")
    @PostMapping("/deleteAndAdd")
    public CommonResponse<?> deleteAndAdd(@RequestBody @Valid ScheduleMessageDeleteAndAddDTO scheduleMessageDeleteAndAddDTO) {
        return scheduleMessageService.deleteAndAdd(scheduleMessageDeleteAndAddDTO);
    }


    /**
     * 删除定时任务
     * @param scheduleMessageDeleteDTO
     * @returnb CommonResponse
     */
    @SatPermission(apiDesc = "删除")
    @PostMapping("/deleteData")
    public CommonResponse<?> deleteData(@RequestBody @Valid ScheduleMessageDeleteDTO scheduleMessageDeleteDTO) {
        return scheduleMessageService.deleteData(scheduleMessageDeleteDTO);
    }
}
