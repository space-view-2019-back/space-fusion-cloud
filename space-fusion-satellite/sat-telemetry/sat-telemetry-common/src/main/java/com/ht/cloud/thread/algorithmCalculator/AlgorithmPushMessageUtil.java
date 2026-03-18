package com.ht.cloud.thread.algorithmCalculator;

import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.model.vo.param.PushPackageDataVo;
import com.ht.cloud.model.vo.param.PushParamDataVo;
import com.sf.core.utils.SpringUtil;
import com.sf.mq.service.IRocketMQService;

import java.util.List;


public class AlgorithmPushMessageUtil {
    public static void pushTopic(BParamData paramData, FindAlgorithmVo findAlgorithmVo) {
        // 1. 构建推送的包数据（和 pushLastParam 中 CUSTOM_PACKAGE 分支保持一致的结构）
        PushPackageDataVo pushPackageDataVo = new PushPackageDataVo();
        PushParamDataVo pushParamDataVo = new PushParamDataVo(paramData);
        pushParamDataVo.setInsertTime(paramData.getInsertTime());
        pushPackageDataVo.setParamDataList(List.of(pushParamDataVo));
        pushPackageDataVo.setPackageId(paramData.getPackageId());  // AlgorithmTypeEnum.getPackageId()
        // 2. 构建 WebSocketMessage，类型为 CUSTOM_PACKAGE
        //    target = algorithmSatelliteId（字符串），客户端订阅时 paramsSet 里存的就是这个 ID
        WebSocketMessage webSocketMsg = new WebSocketMessage(
                WebSocketPushTypeEnum.ALGORITHM,
                String.valueOf(findAlgorithmVo.getAlgorithmSatelliteId()),
                pushPackageDataVo
        );
        // 3. 通过 RocketMQ 发送到 WebSocket 推送 topic
        IRocketMQService rocketMQService = SpringUtil.getBean(IRocketMQService.class);
        rocketMQService.asyncSendOrderly(
                SatRocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG,
                webSocketMsg
        );
    }
}
