package com.sf.api.schedule;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.schedule.model.dto.ScheduleMessageAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteAndAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteDTO;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(value = "space-fusion-schedule", contextId = "scheduleMessageApi", path = "/scheduleMessageManager")
public interface ScheduleMessageApi {

    /**
     * 新增定时任务
     *
     * @param ScheduleMessageAddDTO
     * @return
     */
    @PostMapping("/add")
    CommonResponse<?> add(@RequestBody @Valid ScheduleMessageAddDTO ScheduleMessageAddDTO);

    /**
     * 删除并新增定时任务
     *
     * @param ScheduleMessageDeleteAndAddDTO
     * @return CommonResponse
     */
    @PostMapping("/deleteAndAdd")
    CommonResponse<?> deleteAndAdd(@RequestBody @Valid ScheduleMessageDeleteAndAddDTO ScheduleMessageDeleteAndAddDTO);


    /**
     * 删除定时任务
     *
     * @param ScheduleMessageDeleteDTO
     * @returnb CommonResponse
     */
    @PostMapping("/deleteData")
    CommonResponse<?> deleteData(@RequestBody @Valid ScheduleMessageDeleteDTO ScheduleMessageDeleteDTO);

}
