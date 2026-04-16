package com.nekova.backend.repository;

import com.nekova.backend.entity.PrivateMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrivateMessageRepository extends JpaRepository<PrivateMessage, Long> {

    // 查询 A 和 B 之间的所有聊天记录（按时间升序，也就是旧的在上面，新的在下面）
    @Query("SELECT m FROM PrivateMessage m WHERE (m.sender.id = :uid AND m.receiver.id = :tid) OR (m.sender.id = :tid AND m.receiver.id = :uid) ORDER BY m.createdAt ASC")
    List<PrivateMessage> findChatHistory(@Param("uid") Long uid, @Param("tid") Long tid);
}