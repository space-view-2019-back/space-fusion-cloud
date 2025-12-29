package com.ht.cloud.netty.handler;

import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * 消息处理器工厂
 * 根据消息ID获取对应的处理器
 * 
 * 支持动态注册新的消息处理器
 */
@Slf4j
public class MessageHandlerFactory {
    
    /**
     * 消息处理器注册表
     * Key: 消息ID (如0x0200)
     * Value: 对应的处理器实例
     */
    private static final Map<Integer, MessageHandler> HANDLER_MAP = new HashMap<>();
    
    // 静态初始化，注册所有消息处理器
    static {
        // 注册0x0200位置信息汇报处理器
        registerHandler(new LocationInfoHandler());
        
        // 后续可以在这里注册更多处理器
        // registerHandler(new TerminalRegisterHandler());  // 0x0100 终端注册
        // registerHandler(new LocationQueryResponseHandler()); // 0x0201 位置信息查询应答
        // ...
        
        log.info("消息处理器工厂初始化完成，已注册 {} 个处理器", HANDLER_MAP.size());
    }
    
    /**
     * 注册消息处理器
     * 
     * @param handler 消息处理器实例
     */
    public static void registerHandler(MessageHandler handler) {
        if (handler != null) {
            int messageId = handler.getMessageId();
            HANDLER_MAP.put(messageId, handler);
            log.debug("注册消息处理器: 0x{} -> {}", 
                String.format("%04X", messageId), 
                handler.getClass().getSimpleName());
        }
    }
    
    /**
     * 根据消息ID获取对应的处理器
     * 
     * @param messageId 消息ID
     * @return 对应的处理器，如果没有注册则返回null
     */
    public static MessageHandler getHandler(int messageId) {
        return HANDLER_MAP.get(messageId);
    }
    
    /**
     * 检查是否存在某个消息ID的处理器
     * 
     * @param messageId 消息ID
     * @return true表示存在，false表示不存在
     */
    public static boolean hasHandler(int messageId) {
        return HANDLER_MAP.containsKey(messageId);
    }
    
    /**
     * 获取所有已注册的消息ID
     * 
     * @return 消息ID数组
     */
    public static Integer[] getRegisteredMessageIds() {
        return HANDLER_MAP.keySet().toArray(new Integer[0]);
    }
}

