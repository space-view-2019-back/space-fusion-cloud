package com.ht.cloud.factory.netty;

import com.ht.cloud.netty.server.NettyServer;

import java.util.HashMap;
import java.util.Map;


public class NettyServerFactory {

    public static void putServer(Long serverId, NettyServer server) {
        getServerInstance().put(serverId, server);
    }

    public static void removeServer(Long serverId) {
        getServerInstance().remove(serverId);
    }

    public static NettyServer getServer(Long serverId) {
        return getServerInstance().get(serverId);
    }

    public static Map<Long, NettyServer> getServerInstance() {
        return ServerInfo.INSTANCE.getInstance();
    }

    private enum ServerInfo {

        /**
         * 单列
         */
        INSTANCE;

        private Map<Long, NettyServer> singleton;

        ServerInfo() {
            singleton = new HashMap<>();
        }

        private Map<Long, NettyServer> getInstance() {
            return singleton;
        }
    }
}