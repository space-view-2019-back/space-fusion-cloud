package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlFiled("FrameZone")
public class FrameZones {

    @XmlFiled(value = "FrameZone", type = XmlFiledTypeEnum.FILED)
    private FrameZone frameZone;

}
