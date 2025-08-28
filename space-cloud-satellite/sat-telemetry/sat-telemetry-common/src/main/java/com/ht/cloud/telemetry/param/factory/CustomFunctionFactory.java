package com.ht.cloud.telemetry.param.factory;

import com.ht.cloud.model.entity.BParam;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationTargetException;

/**
 * @program: sat-manager-cloud
 * @description: 自定义遥测参数工厂
 * @author: JiachengLai
 * @create: 2022-06-20
 **/

@Data
@Slf4j
public class CustomFunctionFactory {
    protected BParam param;

    /**
     * 不对外提供，使用make函数创建对象
     *
     * @param param 自定义参数
     */
    public CustomFunctionFactory(BParam param) {
        this.param = param;
    }

    /**
     * 通过反射创建自定义参数解析工厂
     */
    public static CustomFunctionFactory make(BParam param) {
        try {
            return (CustomFunctionFactory)
                    Class.forName(String.format("com.ht.cloud.telemetry.param.factory.%s", param.getFunctionConfig().getFunctionClass()))
                            .getConstructor(BParam.class)
                            .newInstance(param);
        } catch (Exception e) {
            log.error("CustomizedParamDataFactory创建子类失败！", e);
        }
        return null;
    }

    /**
     * 根据函数生产
     */
    public Double produceByFunction(Long taskId) {
        Double value = null;
        String functionName = this.param.getFunctionConfig().getFunctionName();
        try {
            value = (Double) this.getClass().getDeclaredMethod(functionName, Long.class).invoke(this, taskId);
        } catch (NoSuchMethodException e) {
            log.error(String.format("自定义参数：[%s]%s找不到函数处理方法[%s]！", param.getParaCode(), param.getParaName(), functionName), e);
        } catch (IllegalAccessException | InvocationTargetException e) {
            log.error(String.format("自定义参数：[%s]%s函数处理方法[%s]调用失败！", param.getParaCode(), param.getParaName(), functionName), e);
        }
        return value;
    }
}
