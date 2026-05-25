package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 
 * </p>
 *
 * @author wh
 * @since 2026-04-24
 */
@Getter
@Setter
@TableName("B_CODEC")
public class BCodec implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "CODEC_GUID", type = IdType.ASSIGN_ID)
    private Long codecGuid;

    private String codecName;

    private Long parentGuid;

    private String codecKey;

    private Integer codecValueType;

    private String codecValue;

    private String codecDesc;

    private LocalDateTime updateTime;

    private Long updateuserGuid;

    private Integer codecType;
}
