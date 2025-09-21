package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@XmlFiled("FrameItem")
public class FrameItem {

    @XmlFiled
    private String name;

    @XmlFiled
    private String bitLen;

    @XmlFiled
    private String role;

    @XmlFiled
    private String startBitLocation;

    public FrameItem(String name, String bitLen, String role, String startBitLocation) {
        this.name = name;
        this.bitLen = bitLen;
        this.role = role;
        this.startBitLocation = startBitLocation;
    }

    public FrameItem(String name, String bitLen, String role) {
        this.name = name;
        this.bitLen = bitLen;
        this.role = role;
    }
}
