package com.example.shop2.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shop2.entity.AiMessage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

public interface AiMessageMapper extends BaseMapper<AiMessage> {

    /**
     * 某用户从某时刻起发出的提问条数（用于每日限额）
     */
    @Select("SELECT COUNT(*) FROM ai_messages m JOIN ai_conversations c ON m.conversation_id = c.id " +
            "WHERE c.user_id = #{userId} AND m.role = 'user' AND m.created_at >= #{start}")
    long countUserMessagesSince(@Param("userId") Long userId, @Param("start") LocalDateTime start);
}
