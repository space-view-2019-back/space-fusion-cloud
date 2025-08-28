package com.ht.cloud.model.vo;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UdpConfig {


    /**
     * 服务端口IP
     */
    private int serverPort;

    /**
     * UDP推送端口
     */
    private int pushPort;

    /**
     * 落盘文件路径
     */
    private String logPath;

    /**
     * 消息类型
     */
    private String dataType;

    /**
     * 帧封装地址
     */
    private String frameUrl;

}
