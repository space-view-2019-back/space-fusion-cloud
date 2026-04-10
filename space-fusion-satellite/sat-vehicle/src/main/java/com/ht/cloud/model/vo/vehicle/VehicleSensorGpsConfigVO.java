package com.ht.cloud.model.vo.vehicle;

import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleSensorGpsConfigVO {

    /**
     * 开始抽吸的数量
     */
    private Integer startSize;

    /**
     * 开始数量
     */
    private Integer headerSize;

    /**
     * 抽吸分钟
     */
    private Integer minute;

    /**
     * 尾部数据量
     */
    private Integer tailMinute;

    private boolean removePos;


    public static void main(String[] args) {
        System.out.println(JacksonUtil.toJsonString(new VehicleSensorGpsConfigVO(1000,10,2,10,false)));
    }

}
