package com.ht.cloud.czml.writers.path;

import lombok.Data;

import java.awt.*;

/**
 * @program: sat-manager-cloud
 * @description: 路径信息提供基类。
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
public class PathInfoProvider {
    /**
     * 轨迹颜色属性
     */
    protected Color colorProperty;

    /**
     * The Property specifying the maximum number of seconds to step when sampling the position.
     * default:60
     */
    protected Double resolutionProperty = 60.0;

    /**
     * 轨迹宽度属性
     */
    protected Double widthProperty;

    /**
     * 控制轨迹是否显示的属性
     */
    protected Boolean showProperty = true;
}
