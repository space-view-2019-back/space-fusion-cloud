package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.factory.CheckThreadFactory;
import com.ht.cloud.model.bo.CheckSubscribe;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.service.IBParamService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * 判读订阅接口
 */
@Slf4j
@RestController
@RequestMapping("/check")
@SatPermission(apiDesc = "判读订阅接口", satellite = true)
public class CheckController {

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IRedisService redisService;

    /**
     * 判读订阅
     */
    @SatPermission(apiDesc = "判读订阅", satellite = true)
    @PostMapping("/subscribe")
    public CommonResponse<Long> subscribe(@RequestBody CheckSubscribe checkSubscribe) {
        log.info("接收到判读订阅请求，描述：{}，详情：{}", checkSubscribe.getDescription(), JacksonUtil.toJsonString(checkSubscribe));
        /* 生成订阅id */
        Long subscribeId = IdUtil.getSnowflake(0, 0).nextId();
        checkSubscribe.setId(subscribeId);

        /* 开启对应的线程进行判读，线程默认暂停 */
        CheckThreadFactory.makeCheckThread(checkSubscribe);

        /* 建立参数与判读订阅的关联 */
        CheckThreadFactory.buildParamSubscribeConnection(checkSubscribe);

        return CommonResponse.success(subscribeId);
    }

    /**
     * 取消判读订阅
     */
    @SatPermission(apiDesc = "取消判读订阅", satellite = true)
    @PostMapping("/cancelSubscribe")
    public CommonResponse<?> cancelSubscribe(Long subscribeId) {
        CheckSubscribe subscribe = CheckThreadFactory.getCheckSubscribe(subscribeId);
        if (ObjectUtil.isNull(subscribe)) {
            return CommonResponse.error(String.format("订阅id(%s)不存在对应的判读订阅规则！", subscribeId));
        }
        log.info("判读订阅“{}“，已取消订阅!", subscribe.getDescription());

        /* 取消参数与判读订阅的关联 */
        CheckThreadFactory.destroyParamSubscribeConnection(subscribe);

        /* 销毁判读线程 */
        CheckThreadFactory.destroyCheckThread(subscribeId);
        return CommonResponse.success();
    }

    /**
     * 测试触发判读
     */
    @SatPermission(apiDesc = "测试触发判读", satellite = true)
    @PostMapping("/testTrigger")
    public CommonResponse<?> testTrigger(Long paramId) {
        BParam param = this.paramService.getById(paramId);

        Set<Object> subscribeIdSet = redisService.sMembers(String.format(SatRedisGlobalConstant.SET_SMC_HEALTHMONITOR_CHECKPARAM_SUBSCRIBEID, paramId));
        if (CollectionUtil.isNotEmpty(subscribeIdSet)) {
            /* 触发判读订阅线程 */
            subscribeIdSet.forEach(subscribeId -> {
                String subscribeIdStr = subscribeId.toString();
                Long subscribeIdLong = Long.valueOf(subscribeIdStr);
                CheckSubscribe subscribe = CheckThreadFactory.getCheckSubscribe(subscribeIdLong);
                if (ObjectUtil.isNull(subscribe)) {
                    log.warn("检测到遥测参数”{}“,关联到了不存在的订阅id”{}“，已移除关联！", param.getParaName(), subscribeIdStr);
                    CheckThreadFactory.cancelParamSubscribeConnection(paramId.toString(), subscribeIdStr);
                } else {
                    log.info("检测到遥测参数“{}”,存在判读订阅“{}”，已触发！", param.getParaName(), subscribe.getDescription());
                    CheckThreadFactory.triggerCheckThread(subscribeIdLong);
                }
            });
        }
        return CommonResponse.success();
    }

    /**
     * 模拟参数数据
     */
    @SatPermission(apiDesc = "模拟参数数据", satellite = true)
    @PostMapping("/fakeParamData")
    public void fakeParamData() throws InterruptedException {
        int count = 0;
        while (true) {
            /* YY005 */
            BParamData paramData = JacksonUtil.parseObject("{\"id\":null,\"rawValue\":\"01\",\"paramValue\":0.0,\"paramValueDetail\":\"1-锁定\",\"delayFlag\":false,\"errorFlag\":null,\"satelliteTime\":\"2022-05-24 09:53:31.617\",\"correctedSatelliteTime\":null,\"insertTime\":\"2022-05-24 09:53:35.468\",\"paramId\":\"1496379822367068161\",\"satelliteId\":\"13\",\"telemetryPlanId\":\"1526047872793669634\",\"needCorrectTime\":true,\"needHealthCheck\":true,\"needPushByWebSocket\":true,\"param\":null,\"frameDataInsertTime\":\"2022-05-24 09:53:35.468\",\"paraName\":null,\"paraCode\":null,\"deleteFlag\":false,\"satelliteTimestamp\":1653357211617,\"insertTimestamp\":1653357215468}", BParamData.class);
            if (count == 0) {
                redisService.hSet(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, paramData.getParamId().toString(), JacksonUtil.toJsonString(paramData));
            }
            testTrigger(paramData.getParamId());
            Thread.sleep(50);
            /* YY006 */
            paramData = JacksonUtil.parseObject("{\"id\":null,\"rawValue\":\"01\",\"paramValue\":1.0,\"paramValueDetail\":\"1-锁定\",\"delayFlag\":false,\"errorFlag\":null,\"satelliteTime\":\"2022-05-24 09:54:23.619\",\"correctedSatelliteTime\":null,\"insertTime\":\"2022-05-24 09:54:27.464\",\"paramId\":\"1496379822773915677\",\"satelliteId\":\"13\",\"telemetryPlanId\":\"1526047872793669634\",\"needCorrectTime\":true,\"needHealthCheck\":true,\"needPushByWebSocket\":true,\"param\":null,\"frameDataInsertTime\":\"2022-05-24 09:54:27.464\",\"paraName\":null,\"paraCode\":null,\"deleteFlag\":false,\"satelliteTimestamp\":1653357263619,\"insertTimestamp\":1653357267464}", BParamData.class);
            if (count == 0) {
                redisService.hSet(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, paramData.getParamId().toString(), JacksonUtil.toJsonString(paramData));
            }
            testTrigger(paramData.getParamId());
            Thread.sleep(50);
            /* NS029 */
            paramData = JacksonUtil.parseObject("{\"id\":null,\"rawValue\":\"57\",\"paramValue\":0.7230718033388257,\"paramValueDetail\":\"0.7231\",\"delayFlag\":false,\"errorFlag\":null,\"satelliteTime\":\"2022-05-24 09:54:41.619\",\"correctedSatelliteTime\":null,\"insertTime\":\"2022-05-24 09:54:45.466\",\"paramId\":\"1496379822752944145\",\"satelliteId\":\"13\",\"telemetryPlanId\":\"1526047872793669634\",\"needCorrectTime\":true,\"needHealthCheck\":true,\"needPushByWebSocket\":true,\"param\":null,\"frameDataInsertTime\":\"2022-05-24 09:54:45.466\",\"paraName\":null,\"paraCode\":null,\"deleteFlag\":false,\"satelliteTimestamp\":1653357281619,\"insertTimestamp\":1653357285466}", BParamData.class);
            if (count == 0) {
                redisService.hSet(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, paramData.getParamId().toString(), JacksonUtil.toJsonString(paramData));
            }
            count++;
            testTrigger(paramData.getParamId());
            Thread.sleep(1000);
        }
    }
}
