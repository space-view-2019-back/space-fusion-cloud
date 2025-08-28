package com.wfms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.wfms.enums.EnumTypeEnum;
import com.wfms.util.JacksonUtil;
import com.wfms.vo.SelectVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2022-11-07
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class DEnumerate implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String name;

    private String label;

    private String value;

    private Integer sort;

    private Integer status;

    private EnumTypeEnum type;

    public List<SelectVO> transList() {
        if (EnumTypeEnum.LIST.equals(type)) {
            return JacksonUtil.jsonToList(value, SelectVO.class);
        }
        return null;
    }

}
