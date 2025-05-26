package com.sf.core.utils.auth;

import cn.dev33.satoken.stp.StpUtil;

import com.sf.core.model.bo.user.LoginUserInfo;
import jakarta.servlet.http.HttpServletRequest;


public class SpaceFusionStpUtil {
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
        return getLoginInfo().isCommonUser();
    }

    public static Long getLoginId() {
        return StpUtil.getLoginIdAsLong();
    }

}
