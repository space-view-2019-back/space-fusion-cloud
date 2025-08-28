package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.RUserSubscribe;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author LJH
 * @since 2021-04-13
 */
public interface RUserSubscribeMapper extends BaseMapper<RUserSubscribe> {

    // 获取所有用户订阅参数及手机号缓存
    @Select("select r_user_subscribe.*, s_user.mobile from s_user inner join r_user_subscribe"
            + " on s_user.id = r_user_subscribe.user_id  and  r_user_subscribe.is_param_error_alarm = false and s_user.status = 1 ORDER BY s_user.id DESC")
    List<RUserSubscribe> queryAllUserParamList();
}
