package com.ht.cloud.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.ding.QueryDingBootDTO;
import com.ht.cloud.model.dto.ding.SaveDingBootDTO;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.entity.RSatelliteDingRobot;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.vo.ding.DingBootVo;
import com.ht.cloud.service.*;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 钉钉机器人接口
 */
@RestController
@RequestMapping("dingRobot")
public class DingRobotController {

    @Autowired
    private IBDingTalkRobotService dingTalkRobotService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IRSatelliteDingRobotService satelliteDingRobotService;

    @Autowired
    private RocketMQService rocketMQService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * 查询钉钉机器人-分页
     *
     * @return
     */
    @ResponseBody
    @PostMapping(value = "/list")
    public CommonResponse<List<DingBootVo>> list(@RequestBody QueryDingBootDTO dingBootDTO) {
        dingBootDTO.setSys(null);
        return CommonResponse.success(dingTalkRobotService.list(dingBootDTO));
    }

    /**
     * 获取机器人消息类型
     *
     * @return
     */
    @GetMapping(value = "/msgTypeList")
    public CommonResponse<List<VueSelectVO>> msgTypeList() {
        return CommonResponse.success(Arrays.stream(DingTalkLogEnum.values()).map(DingTalkLogEnum::transVo).collect(Collectors.toList()));
    }

    /**
     * 保存机器人配置
     *
     * @return
     */
    @PostMapping(value = "/save")
    @SaCheckPermission(value = "保存机器人配置")
    public CommonResponse<Object> save(@RequestBody @Valid SaveDingBootDTO bootDTO) {
        if (ObjectUtil.isNotNull(bootDTO.getId())
                && ObjectUtil.isNull(dingTalkRobotService.removeById(bootDTO.getId()))) {
            return CommonResponse.errorID();
        }

        EntityValidateUtil.valid(bootDTO.getConfigList());
        BDingTalkRobot dingTalkRobot = bootDTO.transEty();
        dingTalkRobotService.saveOrUpdate(dingTalkRobot);
        satelliteDingRobotService.lambdaUpdate().eq(RSatelliteDingRobot::getDingRobotId, dingTalkRobot.getId()).remove();
        satelliteDingRobotService.saveBatch(bootDTO.transList(dingTalkRobot.getId()));
        return CommonResponse.success();
    }

    /**
     * 移除机器人
     *
     * @return
     */
    @PostMapping(value = "/remove")
    public CommonResponse<Object> remove(@RequestParam Long dataId) {
        // 移除关联表数据
        satelliteDingRobotService.lambdaUpdate().eq(RSatelliteDingRobot::getDingRobotId, dataId).remove();
        dingTalkRobotService.removeById(dataId);
        return CommonResponse.success();
    }

}
