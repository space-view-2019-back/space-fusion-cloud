package com.sf.basic.model.vo.user;

import com.sf.basic.constant.SystemGlobalConstant;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class UserDingInfoVo {

    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 职位
     */
    private String position;


    /**
     * 职位
     */
    private String nickName;

    /**
     * 钉钉ID
     */
    private String dingId;

    /**
     * 来源
     */
    private String source = SystemGlobalConstant.SYSTEM_COM_SOURCE;

    /**
     * 用户头像地址，支持OBS/URL
     */
    private String avatar;

    /**
     * 部门ID路径
     */
    private List<Long> deptPathList;

    public UserDingInfoVo(String dingId) {
        this.dingId = dingId;
    }

    public void setUserInfo(Long deptId, String position, String nickName) {
        this.deptId = deptId;
        this.position = position;
        this.nickName = nickName;
    }
}
