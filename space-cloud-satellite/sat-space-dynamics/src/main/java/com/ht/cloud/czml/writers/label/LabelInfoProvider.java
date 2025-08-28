package com.ht.cloud.czml.writers.label;

import cesiumlanguagewriter.CesiumHorizontalOrigin;
import cesiumlanguagewriter.LabelCesiumWriter;
import cesiumlanguagewriter.PacketCesiumWriter;
import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: 标签信息提供基类。
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
public class LabelInfoProvider {
    /**
     * 字体属性，定义了文本的字体大小和类型。
     */
    protected String fontProperty = "normal 32px MicroSoft YaHei";

    /**
     * 字体缩放属性，将文字放大一倍再缩小一倍解决文字标注模糊问题。
     */
    protected Double scaleProperty = 0.5;

    /**
     * 水平原点属性，指定文本相对于其定位点的水平对齐方式。
     */
    protected CesiumHorizontalOrigin horizontalOriginProperty;

    /**
     * 轮廓宽度属性，定义了文本轮廓（如果有）的宽度。
     */
    protected Double outlineWidthProperty;

    /**
     * 文本属性，包含将在广告牌或标签中显示的实际文本内容。
     */
    protected String textProperty;

    /**
     * 显示属性，控制文本是否在视图中可见。布尔值，其中true表示可见，false表示不可见。
     */
    protected Boolean showProperty = true;

    /**
     * X轴像素偏移属性，定义了文本在水平方向上相对于其原始位置的偏移量。
     */
    protected Double pixelOffsetXProperty;

    /**
     * Y轴像素偏移属性，定义了文本在垂直方向上相对于其原始位置的偏移量。
     */
    protected Double pixelOffsetYProperty;

    /**
     * 将标签信息写入给定的CZML包中。
     * 这个方法使用LabelCesiumWriter来写入标签的多个属性，包括字体、缩放比例、水平对齐方式、
     * 轮廓宽度、文本内容、可见性以及像素偏移。
     *
     * @param packetCesiumWriter 用于写入CZML包的写入器，它允许开启和关闭对标签属性的写入。
     */
    public void writeLabel(PacketCesiumWriter packetCesiumWriter) {
        LabelCesiumWriter labelCesiumWriter = packetCesiumWriter.openLabelProperty();
        labelCesiumWriter.writeScaleProperty(this.scaleProperty);
        labelCesiumWriter.writeFontProperty(this.fontProperty);
        labelCesiumWriter.writeHorizontalOriginProperty(this.horizontalOriginProperty);
        labelCesiumWriter.writeOutlineWidthProperty(this.outlineWidthProperty);
        labelCesiumWriter.writeTextProperty(this.textProperty);
        labelCesiumWriter.writeShowProperty(this.showProperty);
        labelCesiumWriter.writePixelOffsetProperty(this.pixelOffsetXProperty, this.pixelOffsetYProperty);
        labelCesiumWriter.close();
    }
}
