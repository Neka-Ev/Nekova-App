package com.nekova.backend.web;

import com.nekova.backend.dto.MessageVO;
import com.nekova.backend.entity.PrivateMessage;
import com.nekova.backend.entity.User;
import com.nekova.backend.repository.PrivateMessageRepository;
import com.nekova.backend.repository.UserFollowRepository;
import com.nekova.backend.repository.UserRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final PrivateMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final UserFollowRepository userFollowRepository;

    // 获取聊天记录
    @GetMapping("/history")
    public ResponseEntity<List<MessageVO>> getHistory(@RequestParam Long uid, @RequestParam Long tid) {
        List<PrivateMessage> history = messageRepository.findChatHistory(uid, tid);
        List<MessageVO> vos = history.stream().map(m -> MessageVO.builder()
                .senderId(m.getSender().getId())
                .content(m.getContent())
                .time(m.getCreatedAt().toString()) // 简单处理时间
                .build()).collect(Collectors.toList());
        return ResponseEntity.ok(vos);
    }

    // 发送消息
    @PostMapping("/send")
    public ResponseEntity<String> sendMessage(@RequestBody SendMsgDTO dto) {
        boolean mutual1 = userFollowRepository.findByFollowerIdAndFollowingId(dto.getSenderId(), dto.getReceiverId())
                .isPresent();
        boolean mutual2 = userFollowRepository.findByFollowerIdAndFollowingId(dto.getReceiverId(), dto.getSenderId())
                .isPresent();
        if (!mutual1 || !mutual2) {
            return ResponseEntity.badRequest().body("只有互相关注的用户才能私信！");
        }

        User sender = userRepository.findById(dto.getSenderId()).orElseThrow();
        User receiver = userRepository.findById(dto.getReceiverId()).orElseThrow();

        PrivateMessage msg = PrivateMessage.builder().sender(sender).receiver(receiver).content(dto.getContent())
                .build();
        messageRepository.save(msg);

        // ================= 【新增：WebSocket 实时推送】 =================
        try {
            // 1. 组装要发给前端的 MessageVO
            MessageVO vo = MessageVO.builder()
                    .senderId(sender.getId())
                    .content(msg.getContent())
                    .time(msg.getCreatedAt().toString())
                    .build();
            // 2. 将对象转成 JSON 字符串
            ObjectMapper mapper = new ObjectMapper();
            String jsonMessage = mapper.writeValueAsString(vo);
            // 3. 呼叫 WebSocket 服务器进行精准投放
            ChatWebSocketServer.pushMessage(receiver.getId(), jsonMessage);
        } catch (Exception e) {
            System.err.println("WebSocket 消息推送失败：" + e.getMessage());
        }
        // =============================================================

        return ResponseEntity.ok("发送成功");
    }
}

@Data
class SendMsgDTO {
    private Long senderId;
    private Long receiverId;
    private String content;
}