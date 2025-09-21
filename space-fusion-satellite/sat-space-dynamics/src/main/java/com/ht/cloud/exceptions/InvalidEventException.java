package com.ht.cloud.exceptions;

/**
 * @program: sat-manager-cloud
 * @description: 成像可见性事件不合规
 * @author: JiachengLai
 * @create: 2021-09-15
 **/

public class InvalidEventException extends Exception {
    public InvalidEventException(String message) {
        super(message);
    }
}
