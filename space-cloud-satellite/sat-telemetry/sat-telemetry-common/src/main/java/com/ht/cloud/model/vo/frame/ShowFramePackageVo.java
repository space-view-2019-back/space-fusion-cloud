package com.ht.cloud.model.vo.frame;

import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.utils.ByteUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowFramePackageVo {

    /**
     * 包代号
     */
    private String pkgCode;

    /**
     * 包名
     */
    private String pkgName;

    /**
     * 包数据
     */
    private String pkgData;

    /**
     * 类型
     */
    private TelemetryTypeEnum type;


    public static ShowFramePackageVo makeVo(BPackageData pkgData) {
        return new ShowFramePackageVo(pkgData.getBPackage().getPkgCode(), pkgData.getBPackage().getPkgDesc(), ByteUtil.toHex(pkgData.getData()), pkgData.getTypeEnum());
    }


}
