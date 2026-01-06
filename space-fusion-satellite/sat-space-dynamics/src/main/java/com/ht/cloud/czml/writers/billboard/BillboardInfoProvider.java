package com.ht.cloud.czml.writers.billboard;

import cesiumlanguagewriter.BillboardCesiumWriter;
import cesiumlanguagewriter.CesiumResource;
import cesiumlanguagewriter.PacketCesiumWriter;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.StrUtil;
import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: czml广告牌信息提供基类
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
public class BillboardInfoProvider {

    /**
     * 广告牌图片的URL引用字符串
     */
    protected String imageReferenceString;

    /**
     * 广告牌图片的资源对象
     */
    protected CesiumResource imageProperty;

    /**
     * 控制广告牌在CZML视图中是否可见的布尔值
     */
    protected Boolean showProperty = true;

    /**
     * 广告牌的缩放比例，用于控制广告牌在视图中显示的大小
     */
    protected Double scaleProperty;

    /**
     * 将广告牌信息写入给定的CZML包中。
     * 此方法通过BillboardCesiumWriter写入广告牌的多个属性，包括图片资源、缩放比例和是否显示。
     * 图片资源可以是一个URL引用字符串或一个CesiumResource对象。
     *
     * @param packetCesiumWriter 用于写入CZML数据的包写入器。
     */
    public void writeBillboard(PacketCesiumWriter packetCesiumWriter) {
        // 开始写入CZML包中的billboard属性
        BillboardCesiumWriter billboardCesiumWriter = packetCesiumWriter.openBillboardProperty();

        // 设置广告牌的缩放大小，影响其在视图中的显示大小
        billboardCesiumWriter.writeScaleProperty(this.scaleProperty);

        // 判断是否提供了图片引用字符串
        if (StrUtil.isNotEmpty(this.imageReferenceString)) {
            // 使用提供的在线图片URL作为广告牌的图片来源
            billboardCesiumWriter.writeImagePropertyReference(this.imageReferenceString);
        } else if (this.imageProperty != null) {
            // 如果既未提供图片引用字符串也未提供图片资源对象，则抛出异常，因为广告牌的图片资源不能为空
            billboardCesiumWriter.writeImageProperty(this.imageProperty);
        } else {
           throw new InvalidParamException("传入billboard图片资源不能为空");
        }

        // 设置广告牌的可见性，控制其在CZML视图中是否显示
        billboardCesiumWriter.writeShowProperty(this.showProperty);

        // 完成广告牌属性的写入，并关闭BillboardCesiumWriter
        billboardCesiumWriter.close();
    }
}
