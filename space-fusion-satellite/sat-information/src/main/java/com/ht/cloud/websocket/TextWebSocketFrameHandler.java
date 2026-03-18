package com.ht.cloud.websocket;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.dto.WebSocketSubscribeDto;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.model.vo.WebSocketClientInfo;
import com.ht.cloud.model.vo.param.PushPackageDataVo;
import com.ht.cloud.model.vo.param.PushParamDataVo;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.feign.SatInstructionFeignService;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.vo.QueryInstructionQueueDto;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Slf4j
public class TextWebSocketFrameHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {
    // 客户端连接信息
    private WebSocketClientInfo clientInfo;

    // 读到客户端的内容并且向客户端去写内容
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame msg) {
        String message = msg.text();
        if(message.equals(clientInfo.getLastMsg())){
            return;
        }
        clientInfo.setLastMsg(message);
        WebSocketSubscribeDto info = JacksonUtil.parseObject(message, WebSocketSubscribeDto.class);
        try {
            EntityValidateUtil.valid(info);
        } catch (Exception exception) {
            String errorMst = String.format("error message【%s】", message);
            WebSocketSession.sendMessage(ctx.channel(), errorMst);
            return;
        }
        WebSocketPushTypeEnum pushEnum = info.getType();
        /* 来自WebSocket的心跳包，暂不进行打印或者处理 */
        if (!WebSocketPushTypeEnum.HEART.equals(pushEnum)) {
            // 先移除掉之前的对象，避免重复添加到不同类型
            if (ObjectUtil.isNotEmpty(clientInfo.getType())
                    && !clientInfo.getType().equals(info.getType())) {
                WebSocketSession.getWebSocketMap().get(clientInfo.getType()).remove(clientInfo);
            }
            clientInfo.setType(pushEnum);
            switch (pushEnum) {
                case USER, RELEASE_LOG -> {
                    // 用户类型，需解析订阅
                    handleUserPush(info, ctx.channel());
                }
                case PARAM, PACKAGE-> {
                    // 参数类型，需追加订阅
                    handleParamPush(info, ctx.channel());
                }
                case INSTRUCTION -> {
                    handleInstructionPush(info);
                }
                case TELEMETRY_QUALITY -> {
                    handleQualityPush(info);
                }
                case TELEMETRY_ERROR_PARAM -> {
                    // 参数类型，需追加订阅
                    handleErrorParamPush(info, ctx.channel());
                }
                case ALGORITHM -> {
                    handleAlgorithmPush(info, ctx.channel());
                }
                default -> {
                    // 其他类型，直接替换订阅
                    handleOtherPush(info);
                }
            }
            // 添加至map
            WebSocketSession.getWebSocketMap().get(pushEnum).add(clientInfo);
            printWebSocketSubscribeDetail();
        }
        clientInfo.resetChannel(ctx.channel());
        WebSocketSession.sendMessage(ctx.channel(), null);
    }

    private void handleAlgorithmPush(WebSocketSubscribeDto info, Channel channel) {
        handleOtherPushAlgorithm(info);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                List<Object> rAlgorithmSatelliteIdList = Arrays.asList(info.getParams().split(SatSystemGlobalConstant.COMMA));
                List<Object> customPackageParamDataList = ServiceUtil.instance.getRedisService().hGetBatch(SatRedisGlobalConstant.HASH_SMC_ALGORITHM_CALC_PARAM, rAlgorithmSatelliteIdList);
                PushPackageDataVo packageData = new PushPackageDataVo();
                AtomicReference<BParamData> reference = new AtomicReference<>();
                packageData.setParamDataList(customPackageParamDataList.stream().filter(ObjectUtil::isNotNull).map(data -> {
                    BParamData paramData = JacksonUtil.parseObject(data.toString(), BParamData.class);
                    reference.set(paramData);
                    PushParamDataVo pushParamDataVo = new PushParamDataVo(paramData);
                    pushParamDataVo.setInsertTime(paramData.getInsertTime());
                    return pushParamDataVo;
                }).collect(Collectors.toList()));
                BParamData paramData = reference.get();
                if (ObjectUtil.isNotNull(paramData)) {
                    packageData.setPackageId(paramData.getPackageId());
                    // 存在包数据，推送
                    WebSocketSession.sendMessage(channel, JacksonUtil.toJsonString(packageData));
                }
        });
    }

    private void handleErrorParamPush(WebSocketSubscribeDto subscribeDto, Channel channel) {
        handleOtherPush(subscribeDto);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            String satelliteErrorParamKey = String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_SATELLITE_ERROR_PARAM, subscribeDto.getParams());
            Map<Object, Object> errorParamMap = SpringUtil.getBean(IRedisService.class).hGetAll(satelliteErrorParamKey);
            // 推送当前星的异常参数
            if (CollectionUtil.isNotEmpty(errorParamMap)) {
                PushPackageDataVo pushPackageDataVo = new PushPackageDataVo();
                errorParamMap.forEach((key, valObj) -> {
                    pushPackageDataVo.getParamDataList().add(JacksonUtil.parseObject(valObj.toString(), PushParamDataVo.class));
                });
                Collections.sort(pushPackageDataVo.getParamDataList(), Comparator.comparing(PushParamDataVo::getInsertTime));
                WebSocketSession.sendMessage(channel, JacksonUtil.toJsonString(pushPackageDataVo));
            }
        });
    }

    private void handleInstructionPush(WebSocketSubscribeDto subscribeDto) {
        handleOtherPush(subscribeDto);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            SpringUtil.getBean(SatInstructionFeignService.class).getSendList(new QueryInstructionQueueDto(Long.valueOf(subscribeDto.getParams())));
        });
    }

    private void handleQualityPush(WebSocketSubscribeDto subscribeDto) {
        handleOtherPush(subscribeDto);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            SpringUtil.getBean(IBTelemetryPlanService.class).pushTelemetryQualityVo(subscribeDto.getParams());
        });
    }

    private boolean handleOtherPush(WebSocketSubscribeDto subscribeDto) {
        clientInfo.getParamsSet().clear();
        clientInfo.getParamsSet().add(subscribeDto.getParams());
        return true;
    }

    private boolean handleOtherPushAlgorithm(WebSocketSubscribeDto subscribeDto) {
        clientInfo.getParamsSet().clear();
        clientInfo.getParamsSet().addAll(Arrays.asList(subscribeDto.getParams().split(SatSystemGlobalConstant.COMMA)));
        return true;
    }

    private boolean handleParamPush(WebSocketSubscribeDto subscribeDto, Channel channel) {
        clientInfo.getParamsSet().clear();
        String[] params = subscribeDto.getParams().split(SatSystemGlobalConstant.COMMA);
        clientInfo.getParamsSet().addAll(Arrays.asList(params));
        try {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                pushLastParam(subscribeDto, channel);
            });
        } catch (Exception e) {
            log.info("首次推送参数数据失败", e);
        }
        return true;
    }

    private void pushLastParam(WebSocketSubscribeDto subscribeDto, Channel channel) {
        // 特殊处理适配
        Map<String, List<Object>> paramPackageMap = new HashMap<>();
        AtomicBoolean atmPackage = new AtomicBoolean(false);
        switch (subscribeDto.getType()) {
            case PACKAGE -> {
                Arrays.asList(subscribeDto.getParams().split(SatSystemGlobalConstant.COMMA)).forEach(packageId -> {
                    // 这里要获取用户授权的包ID下面的所有参数ID
                    paramPackageMap.put(packageId, Arrays.asList(ServiceUtil.instance.getPackageParamIdMap().get(packageId).toArray()));
                });
                atmPackage.set(true);
            }
            case PARAM -> {
                paramPackageMap.put(StrUtil.AT,Arrays.asList(clientInfo.getParamsSet().toArray()) );
            }
        }

        if (CollectionUtil.isNotEmpty(paramPackageMap)) {
            paramPackageMap.forEach((packageId, paramIdList) -> {
                List<Object> paramDataList = ServiceUtil.instance.getRedisService().hGetBatch(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, paramIdList);
                if (atmPackage.get()) {
                    PushPackageDataVo packageData = new PushPackageDataVo();
                    AtomicReference<BParamData> reference = new AtomicReference<>();
                    packageData.setParamDataList(paramDataList.stream().filter(ObjectUtil::isNotNull).map(data -> {
                        BParamData paramData = JacksonUtil.parseObject(data.toString(), BParamData.class);
                        reference.set(paramData);
                        return new PushParamDataVo(paramData);
                    }).collect(Collectors.toList()));
                    BParamData paramData = reference.get();
                    if (ObjectUtil.isNotNull(paramData)) {
                        packageData.setPackageId(paramData.getPackageId());
                        packageData.setInsertTime(paramData.getInsertTime());
                        packageData.setSatelliteTime(paramData.getSatelliteTime());
                        // 存在包数据，推送
                        WebSocketSession.sendMessage(channel, JacksonUtil.toJsonString(packageData));
                    }
                } else {
                    paramDataList.stream().filter(data -> ObjectUtil.isNotNull(data)).forEach(data -> {
                        BParamData paramData = JacksonUtil.parseObject(data.toString(), BParamData.class);
                        WebSocketSession.sendMessage(channel, JacksonUtil.toJsonString(PushParamDataVo.makeErrorVo(paramData)));
                    });
                }
            });
        }
    }

    private boolean handleUserPush(WebSocketSubscribeDto info, Channel channel) {
        try {
            Object userId = StpUtil.getLoginIdByToken(info.getParams());
            clientInfo.getParamsSet().clear();
            clientInfo.getParamsSet().add(userId.toString());
        } catch (Exception e) {
            log.error("token 错误 !!!!!!!!");
            WebSocketSession.sendMessage(channel, "token 错误 !!!!!!!!");
            return false;
        }
        return true;
    }

    // 每个channel都有一个唯一的id值
    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        clientInfo = new WebSocketClientInfo(ctx.channel());
        log.info("handlerAdded {}", ctx.channel().id());
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) throws Exception {
//        channelInactive(ctx);
    }


//    @Override
//    public void channelInactive(ChannelHandlerContext ctx)  throws Exception{
//        log.info("WebSocket连接断开: {}", ctx.channel().id().asLongText());
//        // 确保从所有可能的集合中移除客户端信息
//        if (clientInfo != null && clientInfo.getType() != null) {
//            WebSocketSession.getWebSocketMap().get(clientInfo.getType()).remove(clientInfo);
//        }
//        super.channelInactive(ctx);
//    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("WebSocket连接异常: {}", cause.getMessage(), cause);
        // 确保从所有可能的集合中移除客户端信息
        if (clientInfo != null && clientInfo.getType() != null) {
            WebSocketSession.getWebSocketMap().get(clientInfo.getType()).remove(clientInfo);
        }
        // 关闭连接
        ctx.close();
    }


    private void printWebSocketSubscribeDetail() {
//        log.info("=======WebSocket【类型统计】===========");
//        WebSocketSession.getWebSocketMap().forEach((pushType, cacheSet) -> {
//            log.info("WebSocket 类型：{},客户端数量{}", pushType, cacheSet.size());
//        });
    }
}