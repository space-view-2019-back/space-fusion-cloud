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
 * ERP 采购入库单（列表接口 get_obj_view_list / bill_stock_in_purchase）
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Data
@TableName("erp_bill_stock_in_purchase")
public class ErpBillStockInPurchase implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（ERP 数据ID，同 data_id）
     */
    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    /**
     * 单据日期（Unix 时间戳/秒）
     */
    @TableField("bill_date")
    private Long billDate;

    /**
     * 单据编号
     */
    @TableField("bill_no")
    private String billNo;

    /**
     * 制单人
     */
    @TableField("builder_name")
    private String builderName;

    /**
     * 采购员
     */
    @TableField("purchaser_name")
    private String purchaserName;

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
     * 供货单位
     */
    @TableField("supplier_name")
    private String supplierName;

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
     * 入库仓库
     */
    @TableField("stock_name")
    private String stockName;

    /**
     * 总数量
     */
    @TableField("bill_qty")
    private BigDecimal billQty;

    /**
     * 红蓝单标识
     */
    @TableField("ud_97306_hongchong")
    private String ud97306Hongchong;

    /**
     * 币别
     */
    @TableField("currency_name")
    private String currencyName;

    /**
     * 未核销金额
     */
    @TableField("no_confirm_amount")
    private BigDecimal noConfirmAmount;

    /**
     * 核销金额
     */
    @TableField("confirm_amount")
    private BigDecimal confirmAmount;

    /**
     * 关联单据
     */
    @TableField("source_bill_no")
    private String sourceBillNo;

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
     * 辅助核算科目编码
     */
    @TableField("ud_97306_account_number")
    private String ud97306AccountNumber;

    /**
     * 辅助核算科目id
     */
    @TableField("ud_97306_account_id")
    private Long ud97306AccountId;

    /**
     * 项目id
     */
    @TableField("ud_97306_project_id")
    private Long ud97306ProjectId;

    /**
     * 合同编号（接口字段 ud_97306_hetongNum）
     */
    @TableField("ud_97306_hetongnum")
    private String ud97306HetongNum;

    /**
     * 数据ID
     */
    @TableField("data_id")
    private Long dataId;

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
