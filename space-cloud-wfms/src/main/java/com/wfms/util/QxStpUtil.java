//package com.wfms.util;
//
//import cn.dev33.satoken.stp.StpUtil;
//import com.wfms.enums.UserRoleEnum;
//import com.wfms.vo.user.LoginUserVO;
//
//
//public class QxStpUtil {
//
//    /**
//     * 获取当前登录用户的用户信息
//     */
//    public static LoginUserVO getUserInfo() {
//        return (LoginUserVO) StpUtil.getSessionByLoginId(StpUtil.getLoginId()).getDataMap().get("userInfo");
//    }
//
//    public static Long getUserID() {
//        return ((LoginUserVO) StpUtil.getSessionByLoginId(StpUtil.getLoginId()).getDataMap().get("userInfo")).getId();
//    }
//
//    public static UserRoleEnum getUserRole() {
//        return ((LoginUserVO) StpUtil.getSessionByLoginId(StpUtil.getLoginId()).getDataMap().get("userInfo")).getRole();
//    }
//}
