package com.ht.cloud.forest.entity.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-03-08
 **/
@Data
@NoArgsConstructor
public class SpaceTrackLoginDTO {
    /**
     * 用户名
     */
    private String identity = "humetester00001@tutamail.com";

    /**
     * 密码
     */
    private String password = "qxsj_devpwd_2024";
}
