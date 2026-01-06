package com.ht.cloud.satoken;

import cn.dev33.satoken.stp.StpInterface;

import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 自定义权限验证接口扩展
 * @author: JiachengLai
 * @create: 2022-06-10
 **/

@Component
public class StpInterfaceImpl implements StpInterface {

    @Autowired
    private IRedisService redisService;

    /**
     * 返回一个账号所拥有的权限码集合
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
//        return JacksonUtil.jsonToList(redisService.hGet(SfCoreRedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_API, loginId.toString()), String.class);
        return new ArrayList<>();
    }

    /**
     * 返回一个账号所拥有的角色标识集合
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return new ArrayList<>();
    }
}
