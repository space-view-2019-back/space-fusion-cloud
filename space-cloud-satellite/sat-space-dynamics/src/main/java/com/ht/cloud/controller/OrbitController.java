package com.ht.cloud.controller;

import com.ht.cloud.model.dto.QuerySateFormationDto;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.vo.SateFormationVo;
import com.ht.cloud.service.IBProviderServiceNotifyService;
import com.ht.cloud.service.IBTleService;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-07-23
 **/

@Slf4j
@RestController
@RequestMapping("/orbit")
public class OrbitController {

    @Autowired
    private IBTleService tleService;


    @Autowired
    private IBProviderServiceNotifyService notifyService;

    @RequestMapping("/tleToOrbit")
    public CommonResponse<?> tleToOrbit(@RequestBody BTle tle) {
        return null;
    }

    @RequestMapping("/sateFormation")
    public CommonResponse<SateFormationVo> sateFormation(@RequestBody @Valid QuerySateFormationDto sateFormationDto) {
        return CommonResponse.success(tleService.sateFormation(sateFormationDto));
    }

    @RequestMapping("/sateFormationTest")
    public CommonResponse<SateFormationVo> sateFormationTest(@RequestBody @Valid QuerySateFormationDto sateFormationDto) {
        notifyService.pushSatelliteFormation(tleService.sateFormation(sateFormationDto));
        return CommonResponse.success(null);
    }

}
