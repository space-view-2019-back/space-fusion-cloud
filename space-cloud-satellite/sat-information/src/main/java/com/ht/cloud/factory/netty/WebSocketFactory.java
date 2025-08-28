package com.ht.cloud.factory.netty;

import com.ht.cloud.websocket.WebSocketServer;

import java.util.HashMap;
import java.util.Map;


public class WebSocketFactory {

    public static void putServer(Long serverId, WebSocketServer server) {
        getServerInstance().put(serverId, server);
    }

    public static void removeServer(Long serverId) {
        getServerInstance().remove(serverId);
    }

    public static WebSocketServer getServer(Long serverId) {
        return getServerInstance().get(serverId);
    }

    public static Map<Long, WebSocketServer> getServerInstance() {
        return SocketServer.INSTANCE.getInstance();
    }

    private enum SocketServer {

        /**
         * 单列
         */
        INSTANCE;

        private Map<Long, WebSocketServer> singleton;

        SocketServer() {
            singleton = new HashMap<>();
        }

        private Map<Long, WebSocketServer> getInstance() {
            return singleton;
        }
    }
}