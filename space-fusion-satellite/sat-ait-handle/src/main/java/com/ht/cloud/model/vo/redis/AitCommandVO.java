package com.ht.cloud.model.vo.redis;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AitCommandVO {

    /**
     * 业务ID
     */
    private String waterId;

    /**
     * 卫星标识
     */
    private Long starCode;

    /**
     *  用户名
     */
    private String userName;

    /**
     * 发送类型
     */
    private String sendType;

    /**
     * 指令代号
     */
    private String commandCode;
    /**
     * 指令名称
     */
    private String commandName;
    /**
     * 指令前判
     */
    private String preJudge;

    /**
     * 指令后判
     */
    private String postJudge;

    /**
     * 指令执行结果
     */
    private String cackDesc;

    /**
     * 指令发送结果
     * 48成功
     */
    private String commandResult;


}
