//package com.wfms.vo.user;
//
//import cn.hutool.core.util.StrUtil;
//import com.wfms.constant.SystemGlobalConstant;
//import com.wfms.entity.SUser;
//import com.wfms.enums.UserRoleEnum;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//@Data
//@NoArgsConstructor
//public class LoginUserVO {
//
//    private Long id;
//    private String nickname;
//    private UserRoleEnum role;
//    private String avatar;
//    private String techGroup;
//    private String deptInfo;
//
//    public LoginUserVO(Long id, String nickname, UserRoleEnum role, String avatar, String techGroup) {
//        this.id = id;
//        this.nickname = nickname;
//        this.role = role;
//        this.avatar = avatar;
//        this.techGroup = techGroup;
//        if (StrUtil.isBlank(techGroup)) {
//            this.techGroup = SystemGlobalConstant.UNKNOWN;
//        }
//    }
//
//    public static LoginUserVO newVo(SUser user, String deptInfo) {
//        LoginUserVO userVO = new LoginUserVO(user.getId(), user.getNickname(), user.getRole(), user.getAvatar(), user.getTechGroup());
//        userVO.setDeptInfo(deptInfo);
//        return userVO;
//    }
//}
