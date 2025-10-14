package com.sf.form.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.form.model.dto.ProcessApprovalQueryDTO;
import com.sf.form.model.vo.ProcessApprovalVO;
import com.sf.form.service.impl.BProcessApprovalRecordServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * BProcessApprovalRecordService myTasks 功能测试
 */
@SpringBootTest
@ActiveProfiles("test")
public class BProcessApprovalRecordServiceMyTasksTest {

    @Autowired
    private BProcessApprovalRecordServiceImpl approvalRecordService;

    @Test
    public void testQueryMyTasks() {
        // 创建查询条件
        ProcessApprovalQueryDTO queryDTO = new ProcessApprovalQueryDTO();
        queryDTO.setMyTasks(true);  // 查询我的待办
        queryDTO.setPageNum(1);
        queryDTO.setPageSize(10);

        try {
            // 执行查询
            IPage<ProcessApprovalVO> result = approvalRecordService.queryApprovalPage(queryDTO);
            
            // 验证结果
            System.out.println("查询结果总数: " + result.getTotal());
            System.out.println("当前页记录数: " + result.getRecords().size());
            
            // 打印前几条记录的基本信息
            result.getRecords().stream()
                    .limit(3)
                    .forEach(record -> {
                        System.out.println("审批记录ID: " + record.getId());
                        System.out.println("流程实例ID: " + record.getProcessInstanceId());
                        System.out.println("申请理由: " + record.getReason());
                        System.out.println("当前节点: " + record.getCurrentNodeName());
                        System.out.println("---");
                    });
            
        } catch (Exception e) {
            System.err.println("查询我的待办任务失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Test
    public void testQueryMyApplication() {
        // 创建查询条件
        ProcessApprovalQueryDTO queryDTO = new ProcessApprovalQueryDTO();
        queryDTO.setMyApplication(true);  // 查询我的申请
        queryDTO.setPageNum(1);
        queryDTO.setPageSize(10);

        try {
            // 执行查询
            IPage<ProcessApprovalVO> result = approvalRecordService.queryApprovalPage(queryDTO);
            
            // 验证结果
            System.out.println("我的申请总数: " + result.getTotal());
            System.out.println("当前页记录数: " + result.getRecords().size());
            
        } catch (Exception e) {
            System.err.println("查询我的申请失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
