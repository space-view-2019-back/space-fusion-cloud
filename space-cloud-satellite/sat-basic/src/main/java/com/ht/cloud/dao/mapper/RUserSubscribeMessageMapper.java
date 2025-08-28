package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.bo.RUserSubscribeBO;
import com.ht.cloud.model.dto.subscr.QueryUserMessageDTO;
import com.ht.cloud.model.dto.subscr.QueryUserScreenMessageDTO;

import com.ht.cloud.model.entity.RUserMessage;
import com.ht.cloud.model.entity.RUserSubscribeMessage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-29
 */
public interface RUserSubscribeMessageMapper extends BaseMapper<RUserSubscribeMessage> {

    @Select("SELECT " +
            "r_user_subscribe_message.*, " +
            "r_user_message.* " +
            "FROM r_user_message INNER JOIN r_user_subscribe_message ON r_user_message.ID = r_user_subscribe_message.message_id " +
            "AND r_user_subscribe_message.user_id = #{userId}" +
            "AND r_user_subscribe_message.read_time IS NULL " +
            "ORDER BY r_user_subscribe_message.user_id DESC")
    IPage<RUserSubscribeBO> queryUnReadMessage(Page<RUserSubscribeBO> page, Long userId);

    @Select("SELECT * from r_user_subscribe_message where user_id = #{userId} and read_time is null ")
    List<RUserSubscribeMessage> queryUserUnreadMessage(Long userId);

    @Select("SELECT" +
            " rum.* " +
            " FROM r_user_message rum" +
            " INNER JOIN r_user_subscribe_message rusm ON rusm.message_id = rum.ID " +
            " AND rusm.user_id = #{query.userId} " +
            " AND rusm.insert_time BETWEEN #{query.startTime} " +
            " AND #{query.endTime} " +
            "WHERE  rum.msg_type = #{query.msgType} limit 50")
    List<RUserMessage> getUserMessage(@Param("query") QueryUserMessageDTO query);

    List<RUserMessage> getUserScreenMessage(@Param("query") QueryUserScreenMessageDTO query);
}
