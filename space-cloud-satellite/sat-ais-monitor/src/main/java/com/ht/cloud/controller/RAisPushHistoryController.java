package com.ht.cloud.controller;

import com.ht.cloud.model.bo.CxwPushConfig;
import com.ht.cloud.model.bo.CxwPushDetailConfig;
import com.ht.cloud.model.dto.data.AisHistoryPushDto;
import com.ht.cloud.model.dto.push.AisPushTotalDetailDto;
import com.ht.cloud.model.dto.push.AisPushTotalDto;
import com.ht.cloud.model.vo.total.ShipReceiveTotalVo;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IRAisPushHistoryService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.EntityValidateUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/aisPush")
public class RAisPushHistoryController {

    @Autowired
    private IRAisPushHistoryService aisPushHistoryService;

    @Autowired
    private IBSatelliteService satelliteService;

    @PostMapping(value = "/cxwTotal")
    public CommonResponse<ShipReceiveTotalVo> cxwTotal(@RequestBody @Valid AisPushTotalDto totalDto) {
        return CommonResponse.success(aisPushHistoryService.cxwTotal(totalDto));
    }

    @PostMapping(value = "/cxwTotalDtl")
    public CommonResponse<ShipReceiveTotalVo> cxwTotalDtl(@RequestBody @Valid AisPushTotalDetailDto totalDto) {
        return CommonResponse.success(aisPushHistoryService.cxwTotalDetail(totalDto));
    }

    @PostMapping(value = "/push")
    public CommonResponse<String> listPage(@RequestBody @Valid AisHistoryPushDto pushDto) {
//        pushDto.setPushUser(SatStpUtil.getLoginInfo().getNickname());
        pushDto.setPushUser("PPX");
        aisPushHistoryService.push(pushDto);
        return CommonResponse.success();
    }


    @PostMapping(value = "/setPushConfig")
    public CommonResponse<String> setPushConfig(@RequestBody @Valid CxwPushConfig pushDto) {
        EntityValidateUtil.valid(pushDto.getDetailConfigList());
        Map<String, List<CxwPushDetailConfig>> groupMap = pushDto.getDetailConfigList().stream().collect(Collectors.groupingBy(CxwPushDetailConfig::getSatName));
        for (String keyId : groupMap.keySet()) {
            if (groupMap.get(keyId).size() > 1) {
                return CommonResponse.errorMsg("卫星重复：" + keyId);
            }
        }
        satelliteService.updateCxyPushConfig(pushDto);
        return CommonResponse.success();
    }

    @GetMapping(value = "/showPushConfig")
    public CommonResponse<CxwPushConfig> showPushConfig() {
        return CommonResponse.success(satelliteService.getCxyPushConfig());
    }

}