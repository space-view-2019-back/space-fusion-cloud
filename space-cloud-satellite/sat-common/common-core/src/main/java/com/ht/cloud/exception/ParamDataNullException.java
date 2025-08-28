package com.ht.cloud.exception;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-06-23
 **/

public class ParamDataNullException extends Exception {
    public ParamDataNullException(String message) {
        super(message);
    }

    public ParamDataNullException(Long satelliteId, String paramCode) {
        super(String.format("卫星[%s]参数[%s]历史值不存在！", satelliteId, paramCode));
    }
}
