package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.util.ServiceUtil;
import com.sf.core.utils.StrUtil;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 
 * </p>
 *
 * @author wh
 * @since 2025-11-10
 */
@Getter
@Setter
@TableName("B_PARAM")
public class BParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "PARA_GUID", type = IdType.ASSIGN_ID)
    private Long paraGuid;

    private Long paraClassGuid;

    //卫星ID
    private Long parentGuid;

    private String paraCode;

    private String paraName;

//    private Integer paraValueType;
//
//    private Integer rawValueType;
//
//    private Integer paraMode;
//
//    private Integer paraLen;
//
//    private String frmNum;

//    private Integer offset1;
//
//    private Integer offset2;
//
//    private Integer offset3;
//
//    private Integer offset4;

//    private String paraMask;
//
//    private Integer procId;
//
//    private String procDesc;
//
//    private String valueDesc;
//
//    private Integer updateTime;
//
//    private String paraUnit;
//
//    private Double minValue;
//
//    private Double maxValue;
//
//    private Integer inheritType;
//
//    private LocalDateTime modifyDate;
//
//    private Long modifyUser;
//
//    private String modifyDesc;
//
//    private Long systemGuid;

    public String showCode() {
        return paraCode + "_" + paraName;
    }

    public String getPKGCode() {
        return paraCode.substring(0, 2);
    }
    public String groupCode() {
        return ServiceUtil.instance.getParamKey( ServiceUtil.instance.getSatCodeMap().get(parentGuid),getPKGCode());
    }
}
