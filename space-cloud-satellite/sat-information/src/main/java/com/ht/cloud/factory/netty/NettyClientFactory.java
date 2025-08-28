package com.ht.cloud.factory.netty;

import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.netty.client.NettyClient;
import com.sf.core.utils.StrUtil;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 指令工厂，用于存放当前所有TCP遥测接收客户端
 * <p>
 * key = Tcp Service Id
 *
 * @author wh
 * @date 2021年4月14日
 */
public class NettyClientFactory {


    public static void putClient(BProviderTcp tcp, NettyClient client) {
        getClientInstance().put(getKey(tcp), client);
    }

    public static NettyClient getClient(BProviderTcp tcp) {
        return getClientInstance().get(getKey(tcp));
    }

    private static String getKey(BProviderTcp tcp) {
        return tcp.getHost() + StrUtil.UNDERLINE + tcp.getPort();
    }

    public static void removeClient(BProviderTcp tcp) {
        getClientInstance().remove(getKey(tcp));
    }

    public static Map<String, NettyClient> getClientInstance() {
        return ReceiveClient.INSTANCE.getInstance();
    }

    private enum ReceiveClient {
        /**
         * 单列
         */
        INSTANCE;

        private ConcurrentHashMap<String, NettyClient> singleton;

        ReceiveClient() {
            singleton = new ConcurrentHashMap<>();
        }

        private ConcurrentHashMap<String, NettyClient> getInstance() {
            return singleton;
        }
    }
}