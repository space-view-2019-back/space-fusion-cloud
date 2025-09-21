package com.sf.core.utils.auth;

import cn.dev33.satoken.stp.StpUtil;

import com.sf.core.model.bo.user.LoginUserInfo;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;


@Component
@Slf4j
public class SpaceFusionStpUtil {

    // service命名：(模块.服务名称) sat-basic
    private static String serverGroup;

    @Value("${spring.application.group}")
    public void setServerName(String name) {
        log.info("Injecting spring.application.group: {}", name);
        SpaceFusionStpUtil.serverGroup = name;
    }

    public static String getToken(HttpServletRequest request) {
        return request.getHeader("Authorization");
    }

    /**
     * 获取当前登录用户的用户信息
     */
    public static LoginUserInfo getUserInfo(Object loginId) {
        return (LoginUserInfo) StpUtil.getSessionByLoginId(loginId).getDataMap().get("userInfo");
    }

    public static String  getLoginId(String token) {
        return  StpUtil.getLoginIdByToken(token).toString();
    }

    public static LoginUserInfo getLoginInfo() {
        return (LoginUserInfo) StpUtil.getSessionByLoginId(StpUtil.getLoginIdAsLong()).getDataMap().get("userInfo");
    }

    public static boolean isCommonUser() {
        LoginUserInfo loginUserInfo =  getLoginInfo();
        if(loginUserInfo.isSuperAdmin()){
            return false;
        }
        return !loginUserInfo.getAdminSystemSet().contains(serverGroup);
    }

    public static Long getLoginId() {
        return StpUtil.getLoginIdAsLong();
    }

}
