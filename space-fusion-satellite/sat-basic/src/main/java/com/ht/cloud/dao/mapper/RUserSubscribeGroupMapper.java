package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.RUserSubscribeGroup;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-08-30
 */
public interface RUserSubscribeGroupMapper extends BaseMapper<RUserSubscribeGroup> {

    @Delete("delete from r_user_subscribe_group where id in(" +
            "select rsus.id from r_user_subscribe_group rsus where rsus.user_id = #{userId}" +
            "and not EXISTS (select 1 from r_user_subscribe rus where rus.group_id = rsus.id ))")
    void removeInvalidGroup(@Param("userId") Long userId);

}
