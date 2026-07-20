package com.sf.api.feign;

import com.sf.api.dto.basic.AutoJobDto;
import com.sf.api.dto.basic.SatelliteExtDTO;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;


@FeignClient("sat-basic")
public interface SatBasicFeignService {

    /**
     * 字典表获取
     */
    @PostMapping("/customDict/get")
    CommonResponse<String> customDictGet(@RequestParam(name = "label") String label);

    /**
     * 保存遥测圈次的定时脚本
     * @param autoJobDto
     * @return
     */
    @PostMapping("/telemetryPlan/saveScheduleJob")
    CommonResponse<Object> saveScheduleJob(@RequestBody @Valid AutoJobDto autoJobDto);

    /**
     * 按 satellite_id 列表 + type 批量查询卫星扩展配置。
     *
     * @param satelliteIds 卫星id列表
     * @param type         扩展配置类型
     * @return 配置列表(satelliteId/type/valueJson)
     */
    @PostMapping("/satelliteExt/listBySatelliteIdsAndType")
    CommonResponse<List<SatelliteExtDTO>> listBySatelliteIdsAndType(@RequestParam("satelliteIds") List<Long> satelliteIds,
                                                                   @RequestParam("type") String type);

}
