package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.SaveAutoJobDto;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: sat-user feign service
 * @author: JiachengLai
 * @create: 2022-06-13
 **/

@FeignClient("sat-basic")
public interface SatBasicFeignService {

//    @PostMapping("/user/getUserInfo")
//    SUser getUserInfo(@RequestParam("token") String token);
//
//    @PostMapping("/user/getUserIdsByCode")
//    CommonResponse<List<SUser>> getUserIdsByCode(@RequestParam("satelliteId") Long satelliteId, @RequestParam("codeList") List<String> codeList);

    /**
     * 推送用户订阅卫星信息,内部调用,不允许外部调用
     *
     * @param satelliteId 卫星id
     * @param title       标题
     * @param content     内容
     */
    @PostMapping("/subscribe/pushUserSatelliteMsg")
    void pushUserSatelliteMsg(@RequestParam("satelliteId") Long satelliteId,
                              @RequestParam("title") String title,
                              @RequestParam("content") String content);

    /**
     * 圈次合并
     *
     * @param receiveStationId
     * @param sendStationId
     * @param mergeIds
     * @param combineId
     */
    @PostMapping("/telemetryPlan/merge")
    CommonResponse<Object> combineTasks(@RequestParam("receiveStationId") Long receiveStationId,
                                        @RequestParam("sendStationId") Long sendStationId,
                                        @RequestParam("mergeIds") Long[] mergeIds,
                                        @RequestParam("combineId") Long combineId);

    @PostMapping("/telemetryPlan/separateTasks")
    CommonResponse<Object> separateTasks(@RequestParam("combineId") Long combineId);

    @PostMapping("/telemetryPlan/saveScheduleJob")
    CommonResponse<Object> saveScheduleJob(@RequestBody SaveAutoJobDto autoJobDto);

}
