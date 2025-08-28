package com.ht.cloud.config.properties;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
@Setter
public class FrameProperties {

    private String name;

    private String byteLen;

    private String role;

    private String value;

    private String startByte;

    private String endByte;

}
