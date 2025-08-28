package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Data
@TableName("b_ais_total")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BAisTotal implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 文件历史ID
     */
    private Long historyId;

    /**
     * 消息类型
     */
    private Integer msgType;

    /**
     * AIS报文数
     */
    private Integer aisTotal;

    /**
     * 插入时间
     */
    @Builder.Default
    private LocalDateTime createTime = LocalDateTime.now();
    ;

    /**
     * 统计类型：1文件汇总，2 数据类型汇总
     */
    private Integer totalType;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    public BAisTotal(Integer aisTotal) {
        this.aisTotal = aisTotal;
    }

    public static BAisTotal empty() {
        return new BAisTotal(0);
    }

    public LocalDate groupDate() {
        return createTime.toLocalDate();
    }

}
