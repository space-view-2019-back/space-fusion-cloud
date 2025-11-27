package com.sf.schedule.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-11-24
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_wave_dict")
public class BWaveDict implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 系统id
     */
    private Long systemId;

    /**
     * 服务根路径
     */
    private String servicePath;

    /**
     * 请求接口数组json（数组内对象是label+value）
     */
    private String reqUrls;
}
