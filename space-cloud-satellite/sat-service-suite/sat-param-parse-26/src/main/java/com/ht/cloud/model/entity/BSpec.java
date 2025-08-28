package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-01-05
 */
@Getter
@Setter
@TableName("B_SPEC")
public class BSpec implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "GU_ID", type = IdType.ASSIGN_ID)
    private String guId;

    private String code;

    private String specDesc;

    private Double refV;

    private Double refC;

    private Integer refR;

    private Double valueA;

    private Double valueB;

    private Double valueC;

    private Integer inheritType;

    private LocalDateTime modifyDate;

    private String modifyUser;

    private String modifyDesc;
}
