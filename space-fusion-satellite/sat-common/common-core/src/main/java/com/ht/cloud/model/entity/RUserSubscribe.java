package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.*;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-29
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RUserSubscribe implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * user表主键
     */
    private Long userId;

    /**
     * param表主键
     */
    private Long paramId;

    /**
     * 是否推送参数报警信息  t-推送  f-不推送
     */
    private Boolean isParamErrorAlarm;

    /**
     * 是否退送参数判读规则变动信息  t-推送 f-不推送
     */
    private Boolean isParamRuleReminder;

    /**
     * 用户订阅卫星id
     */
    private Long satelliteId;

    /**
     * 订阅组id
     */
    private Long groupId;

    /**
     * 用户手机号
     */
    @TableField(exist = false)
    private String mobile;


}
