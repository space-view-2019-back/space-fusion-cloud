package com.ht.cloud.model.vo.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 报表规划队列表
 * </p>
 *
 * @author Wh
 * @since 2026-05-20
 */
@Data
public class ParamReportQueueVO implements Serializable {

    /**
     * 主键-雪花算法
     */
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 规划编号，例如 HRP-20250514-001
     */
    private String queueNo;

    /**
     * 报表名称，例如 风霜01 健康判读报表
     */
    private String reportName;

    /**
     * 分享人集合，可存储用户ID或用户名称，建议使用JSON字符串
     */
    private String sharedUsers;

    /**
     * 查询条件，使用JSONB存储页面筛选条件、参数条件等
     */
    private String queryCondition;

    /**
     * 状态，0-排队中 1-生成中 2-已完成 3-失败 4-已取消
     */
    private ReportQueueStatusEnum status;

    /**
     * 生成进度百分比，取值范围0到100
     */
    private BigDecimal progressPercent;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 创建人
     */
    private String createdUser;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 分享人集合
     */
    private List<String> sharedUserList;

}
