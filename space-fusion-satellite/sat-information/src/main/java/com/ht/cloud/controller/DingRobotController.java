package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.ding.QueryDingBootDTO;
import com.ht.cloud.model.dto.ding.SaveDingBootDTO;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.entity.RSatelliteDingRobot;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.vo.ding.DingBootVo;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.RobotHelperUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.sf.mq.service.IRocketMQService;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 钉钉机器人接口
 */
@Tag(name = "dingRobotController", description = "提供钉钉机器人的配置、查询、管理等功能")
@SatPermission(apiDesc = "钉钉机器人接口")
@RestController
@RequestMapping("dingRobot")
public class DingRobotController {

    @Autowired
    private IBDingTalkRobotService dingTalkRobotService;

    @Autowired
    private IRSatelliteDingRobotService satelliteDingRobotService;

    @Autowired
    private MemoryController memoryController;

    /**
     * 查询钉钉机器人列表
     */
    @Operation(summary = "查询钉钉机器人列表", description = "根据条件查询钉钉机器人配置列表")
    @SatPermission(apiDesc = "查询钉钉机器人列表")
    @PostMapping(value = "/list")
    public CommonResponse<List<DingBootVo>> list(@RequestBody QueryDingBootDTO dingBootDTO) {
        dingBootDTO.setSys(null);
        return CommonResponse.success(dingTalkRobotService.list(dingBootDTO));
    }

    /**
     * 获取机器人消息类型
     *
     * @return 消息类型列表
     */
    @Operation(summary = "获取机器人消息类型列表", description = "获取所有可用的钉钉机器人消息类型")
    @SatPermission(apiDesc = "获取机器人消息类型列表")
    @GetMapping(value = "/msgTypeList")
    public CommonResponse<List<VueSelectVO>> msgTypeList() {
        return CommonResponse.success(Arrays.stream(DingTalkLogEnum.values()).map(DingTalkLogEnum::transVo).collect(Collectors.toList()));
    }

    /**
     * 保存机器人配置
     */
    @Operation(summary = "保存钉钉机器人配置", description = "新增或更新钉钉机器人配置，包括webhook、签名密钥、名称和卫星消息配置")
    @SatPermission(apiDesc = "保存机器人配置")
    @PostMapping(value = "/save")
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
        memoryController.refreshDingTalk();
        return CommonResponse.success();
    }

    /**
     * 移除机器人
     */
    @Operation(summary = "删除钉钉机器人", description = "删除指定的钉钉机器人配置及其关联的卫星配置")
    @SatPermission(apiDesc = "移除机器人")
    @PostMapping(value = "/remove")
    public CommonResponse<Object> remove(@RequestParam Long dataId) {
        // 移除关联表数据
        satelliteDingRobotService.lambdaUpdate().eq(RSatelliteDingRobot::getDingRobotId, dataId).remove();
        dingTalkRobotService.removeById(dataId);
        memoryController.refreshDingTalk();
        return CommonResponse.success();
    }

    /**
     * 机器人测试
     */
    @Operation(summary = "机器人测试", description = "测试机器人配置是否正常")
    @SatPermission(apiDesc = "机器人测试")
    @PostMapping(value = "/test")
    public CommonResponse<Object> test(@RequestParam Long dataId) {
        BDingTalkRobot dingTalkRobot =  dingTalkRobotService.getById(dataId);
        if(ObjectUtil.isNotNull(dingTalkRobot)) {
            if(! RobotHelperUtil.test(dingTalkRobot)){
                return CommonResponse.error("机器人消息发送异常");
            }
          return   CommonResponse.success();
        }
        return CommonResponse.error("异常的机器人ID");
    }

}
