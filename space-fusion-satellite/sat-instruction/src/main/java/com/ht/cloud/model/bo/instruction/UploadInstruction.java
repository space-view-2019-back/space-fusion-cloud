package com.ht.cloud.model.bo.instruction;

import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: 数据上注指令
 * @author: JiachengLai
 * @create: 2022-05-18
 **/

@Data
public class UploadInstruction {
    /**
     * 指令代号
     */
    private String code;

    /**
     * 指令名称
     */
    private String name;

    /**
     * 指令内容
     */
    private String content;

    /**
     * 指令虚拟信道识别字
     */
    private String channelCode;
}
