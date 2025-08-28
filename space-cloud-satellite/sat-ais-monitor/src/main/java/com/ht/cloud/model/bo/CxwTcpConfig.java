package com.ht.cloud.model.bo;


import lombok.Data;

@Data
public class CxwTcpConfig {

    private String sendHost;

    private int sendPort;

    @Override
    public String toString() {
        return "CxwTcpConfig{" +
                "sendHost='" + sendHost + '\'' +
                ", sendPort=" + sendPort +
                '}';
    }
}
