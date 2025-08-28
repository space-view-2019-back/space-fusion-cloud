package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@XmlFiled("TmFrame")
public class TmFrame {

    @XmlFiled
    private String byteLen;

    @XmlFiled
    private String bitrate;

    @XmlFiled(value = "FrameZone", type = XmlFiledTypeEnum.FILED)
    private List<FrameItem> frameItemList = new ArrayList<>();

    public TmFrame(String byteLen, String bitrate) {
        this.byteLen = byteLen;
        this.bitrate = bitrate;
    }
}
