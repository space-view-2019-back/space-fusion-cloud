package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@XmlFiled("FrameZone")
public class FrameZone {

    @XmlFiled
    private String name;

    @XmlFiled
    private String startByte;

    @XmlFiled
    private String endByte;

    @XmlFiled
    private String role = "InsertZone";

    @XmlFiled(value = "TmParas", type = XmlFiledTypeEnum.FILED)
    private List<Tmpara> tmParas = new ArrayList<>();

    public FrameZone(String name, String startByte, String endByte) {
        this.name = name;
        this.startByte = startByte;
        this.endByte = endByte;
    }
}
