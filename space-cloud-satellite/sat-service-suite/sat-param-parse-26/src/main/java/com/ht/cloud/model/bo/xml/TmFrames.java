package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlFiled("TmFrames")
public class TmFrames {

    @XmlFiled(value = "TmFrame", type = XmlFiledTypeEnum.FILED)
    private TmFrame tmFrame;
}
