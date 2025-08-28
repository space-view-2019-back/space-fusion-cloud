package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.dto.ding.QueryDingBootDTO;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.vo.ding.DingBootVo;
import com.ht.cloud.service.IBDingTalkRobotService;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.IBProviderService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@Slf4j
@RequestMapping("/memory")
public class MemoryController {

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBDingTalkRobotService dingTalkRobotService;

    @PostMapping(value = "/refreshParam")
    public CommonResponse<?> refreshParam(@RequestParam Long satelliteId) {
        log.info("【初始化】遥测参和遥测包的关联【开始】");
        ServiceUtil.instance.getPackageParamIdMap().clear();
        paramService.lambdaQuery().select(BParam::getPkgId, BParam::getId)
                .eq(ObjectUtil.isNotNull(satelliteId), BParam::getSatelliteId, satelliteId).list().stream().collect(Collectors.groupingBy(BParam::getPkgId)).forEach((pkgId, paramList) -> {
                    ServiceUtil.instance.getPackageParamIdMap().put(pkgId.toString(), paramList.stream().map(item -> item.getId().toString()).collect(Collectors.toList()));
                });
        log.info("【初始化】遥测参和遥测包的关联【完毕】");
        return CommonResponse.success();
    }

    @PostMapping(value = "/refreshProvider")
    public CommonResponse<?> refreshProvider() {
        log.info("【初始化】供应商 缓存【开始】");
        ServiceUtil.instance.setProviderMap(
                providerService.lambdaQuery().list().stream().collect(Collectors.toMap(BProvider::getId, Function.identity()))
        );
        log.info("【初始化】供应商 缓存【完毕】");
        return CommonResponse.success();
    }

    @PostMapping(value = "/refreshSatellite")
    public CommonResponse<?> refreshSatellite() {
        log.info("【初始化】卫星 缓存【开始】");
        ServiceUtil.instance.setSatelliteMap(
                // 返回可用字段，便于维护
                satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName, BSatellite::getEnName, BSatellite::getFrameType, BSatellite::getFrameParseConfig).list().stream()
                        .collect(Collectors.toMap(BSatellite::getId, Function.identity()))
        );
        log.info("【初始化】卫星 缓存【完毕】");
        return CommonResponse.success();
    }

    @PostMapping(value = "/refreshDingTalk")
    public CommonResponse<?> refreshDingTalk() {
        log.info("【初始化】 机器人 缓存【开始】");
        QueryDingBootDTO bootDTO = new QueryDingBootDTO();
        bootDTO.setEnable(true);
        bootDTO.setSys(Boolean.TRUE);
        Map<Long, Map<DingTalkLogEnum, List<DingBootVo>>> satelliteDingTalkMap = new HashMap<>();

        // 内置钉钉，缓存所有消息类型
        List<DingBootVo> sysDingRobotList = dingTalkRobotService.list(bootDTO).stream().filter(DingBootVo::isSys).toList();

        for (DingTalkLogEnum talkLogEnum : DingTalkLogEnum.values()) {
            Map<DingTalkLogEnum, List<DingBootVo>> logEnumListMap = new HashMap<>();
            logEnumListMap.put(talkLogEnum, sysDingRobotList);
            satelliteDingTalkMap.put(SatSystemGlobalConstant.SYS_SATELLITE_ID, logEnumListMap);
        }

        dingTalkRobotService.list(bootDTO).stream().filter(item -> !item.isSys()).forEach(dingTalkRobot -> {
            dingTalkRobot.getConfigList().forEach(item -> {
                item.initMsg();
                Map<DingTalkLogEnum, List<DingBootVo>> logEnumListMap = satelliteDingTalkMap.getOrDefault(item.getSatelliteId(), new HashMap<>());
                item.getMsgTypes().forEach(msgType -> {
                    List<DingBootVo> dingBootVoList = logEnumListMap.getOrDefault(msgType, new ArrayList<>());
                    dingBootVoList.add(dingTalkRobot);
                    logEnumListMap.putIfAbsent(msgType, dingBootVoList);
                });
                satelliteDingTalkMap.putIfAbsent(item.getSatelliteId(), logEnumListMap);
            });
        });
        log.info("【初始化】机器人 缓存【完毕】");
        return CommonResponse.success();
    }
}
