package com.sf.core.model.bo.ding;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomCardDataDTO {

    /**
     * 图标 目前只使用动态图标
     */
    private String icon;

    /**
     * 主键
     */
    private String key;


    /**
     * 值
     */
    private String value;

    /**
     * 值
     */
    @JsonProperty(value = "value_color")
    private String valueColor = "#9B9B9B";

    public CustomCardDataDTO(String icon, String key, String value) {
        this.icon = icon;
        this.key = key;
        this.value = value;
    }

    public CustomCardDataDTO( String key, String value) {
        this.key = key;
        this.value = value;
    }


    public  static CustomCardDataDTO makeDTO(String icon, String key, String value) {
        return new CustomCardDataDTO(icon, key, value);
    }

    public  static CustomCardDataDTO makeDTO( String key, String value) {
        return new CustomCardDataDTO(key, value);
    }

    public  static CustomCardDataDTO makeColorDTO(String key, String value,String valueColor) {
        return new CustomCardDataDTO(null,key, value,valueColor);
    }

}
