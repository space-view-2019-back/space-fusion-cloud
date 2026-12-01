package com.sf.biz.service;

/**
 * <p>
 * ERP 单据数据爬取服务
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
public interface IErpCrawlService {

    /**
     * 爬取全部单据列表（入库成本调整单、采购入库单、采购申请单）
     */
    void crawlAll();

    /**
     * 爬取入库成本调整单列表
     */
    void crawlStockInCostAdjustment();

    /**
     * 爬取采购入库单列表
     */
    void crawlBillStockInPurchase();

    /**
     * 爬取采购申请单列表（仅表头）
     */
    void crawlBillPurchaseingApply();

}
