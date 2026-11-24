package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * ERP 入库成本调整单（列表接口 get_obj_view_list / stock_in_cost_adjustment）
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Data
@TableName("erp_stock_in_cost_adjustment")
public class ErpStockInCostAdjustment implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（ERP 数据ID，同 data_id）
     */
    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    /**
     * 单据编码
     */
    @TableField("bill_no")
    private String billNo;

    /**
     * 调整金额
     */
    @TableField("bill_amount")
    private BigDecimal billAmount;

    /**
     * 调整时间（Unix 时间戳/秒）
     */
    @TableField("bill_date")
    private Long billDate;

    /**
     * 单据状态
     */
    @TableField("bill_status_name")
    private String billStatusName;

    /**
     * 记账状态
     */
    @TableField("voucher_status_name")
    private String voucherStatusName;

    /**
     * 制单人
     */
    @TableField("builder_name")
    private String builderName;

    /**
     * 制单人ID
     */
    @TableField("builder_id")
    private Long builderId;

    /**
     * 入库仓库
     */
    @TableField("stock_name")
    private String stockName;

    /**
     * 来源单据编码
     */
    @TableField("source_bill_no")
    private String sourceBillNo;

    /**
     * 项目名称
     */
    @TableField("ud_97306_project_name")
    private String ud97306ProjectName;

    /**
     * 项目核算编码
     */
    @TableField("ud_97306_xiangmu_id")
    private String ud97306XiangmuId;

    /**
     * 辅助核算科目
     */
    @TableField("ud_97306_account_name")
    private String ud97306AccountName;

    /**
     * 备注
     */
    @TableField("note")
    private String note;

    /**
     * 打印次数
     */
    @TableField("print_count")
    private Integer printCount;

    /**
     * 状态码
     */
    @TableField("bill_status")
    private String billStatus;

    /**
     * 公司ID
     */
    @TableField("company_id")
    private Long companyId;

    /**
     * 数据ID
     */
    @TableField("data_id")
    private Long dataId;

    /**
     * 新增视图key
     */
    @TableField("add_view_key")
    private String addViewKey;

    /**
     * 列表视图key
     */
    @TableField("view_key")
    private String viewKey;

    /**
     * 来源对象
     */
    @TableField("source_object_key")
    private String sourceObjectKey;

    /**
     * 来源规则
     */
    @TableField("source_rule_key")
    private String sourceRuleKey;

    /**
     * 详情视图key
     */
    @TableField("detail_view_key")
    private String detailViewKey;

    /**
     * 对象key
     */
    @TableField("object_key")
    private String objectKey;

    /**
     * 首次入库时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 最近一次更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

}
