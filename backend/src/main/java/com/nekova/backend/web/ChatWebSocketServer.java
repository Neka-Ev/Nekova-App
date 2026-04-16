package com.nekova.backend.web; 

import jakarta.websocket.OnClose;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@ServerEndpoint("/ws/chat/{userId}")
@Component
public class ChatWebSocketServer {

    private static final Map<Long, Session> ONLINE_SESSIONS = new ConcurrentHashMap<>();

    // 当有用户连接进来时
    @OnOpen
    public void onOpen(Session session, @PathParam("userId") Long userId) {
        ONLINE_SESSIONS.put(userId, session);
        System.out.println("用户 " + userId + " 的 WebSocket 连接成功！当前在线人数：" + ONLINE_SESSIONS.size());
    }

    // 当用户断开连接时
    @OnClose
    public void onClose(@PathParam("userId") Long userId) {
        ONLINE_SESSIONS.remove(userId);
    }

    // 【核心方法】给指定的在线用户推送消息
    public static void pushMessage(Long receiverId, String messageJson) {
        Session session = ONLINE_SESSIONS.get(receiverId);
        if (session != null && session.isOpen()) {
            // 通过异步方式瞬间将消息推给对方
            session.getAsyncRemote().sendText(messageJson);
        }
    }
}