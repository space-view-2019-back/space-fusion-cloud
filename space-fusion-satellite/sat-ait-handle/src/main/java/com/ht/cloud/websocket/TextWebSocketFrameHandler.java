package com.ht.cloud.websocket;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.WebSocketClientInfo;
import com.ht.cloud.model.dto.WebSocketSubscribeDto;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.model.vo.instruction.InstructionLogs;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Slf4j
public class TextWebSocketFrameHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    // 客户端连接信息
    private WebSocketClientInfo clientInfo;

    // 读到客户端的内容并且向客户端去写内容
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame msg) {
        String message = msg.text();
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

                case PACKAGE,DELAY_PACKAGE-> {
                    // 参数类型，需追加订阅
                    handleParamPush(info, ctx.channel());
                }
                case INSTRUCTION-> {
                    // 参数类型，需追加订阅
                    handleParamPush(info, ctx.channel());
                    handleInstruction(info, ctx.channel());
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

    private void handleInstruction(WebSocketSubscribeDto info, Channel channel) {
       List<InstructionLogs> instructionLogsList = clientInfo.getParamsSet()
                .stream()
                .map(item-> ServiceUtil.instance.getCommand(ServiceUtil.instance.getSatCodeMap().get(Long.valueOf(item)).toString()))
                        .filter(Objects::nonNull).sorted(Comparator.comparing(InstructionLogs::getSendCommandTime)).toList();
       if(CollectionUtil.isNotEmpty(instructionLogsList)){
           WebSocketSession.sendMessage(channel, JacksonUtil.toJsonString(instructionLogsList));
       }
    }


    private boolean handleOtherPush(WebSocketSubscribeDto subscribeDto) {
        clientInfo.getParamsSet().clear();
        clientInfo.getParamsSet().add(subscribeDto.getParams());
        return true;
    }

    private boolean handleParamPush(WebSocketSubscribeDto subscribeDto, Channel channel) {
        clientInfo.getParamsSet().clear();
        String[] params = subscribeDto.getParams().split(SatSystemGlobalConstant.COMMA);
        clientInfo.getParamsSet().addAll(Arrays.asList(params));
        return true;
    }


    // 每个channel都有一个唯一的id值
    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        clientInfo = new WebSocketClientInfo(ctx.channel());
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) {
        if (ObjectUtil.isNotNull(clientInfo.getType())
                &&  WebSocketSession.getWebSocketMap().containsKey(clientInfo.getType())) {
            WebSocketSession.getWebSocketMap().get(clientInfo.getType()).remove(clientInfo);
            printWebSocketSubscribeDetail();
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.info(cause.getMessage(), cause);
        clientInfo.resetChannel(ctx.channel());
        WebSocketSession.getWebSocketMap().get(clientInfo.getType()).remove(clientInfo);
        ctx.close();
    }

    private void printWebSocketSubscribeDetail() {
//        log.info("=======WebSocket【类型统计】===========");
//        WebSocketSession.getWebSocketMap().forEach((pushType, cacheSet) -> {
//            log.info("WebSocket 类型：{},客户端数量{}", pushType, cacheSet.size());
//        });
    }
}