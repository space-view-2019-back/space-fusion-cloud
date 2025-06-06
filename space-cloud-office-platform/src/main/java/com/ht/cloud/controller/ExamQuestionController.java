package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.dto.meeting.MeetingRoomUseInfoExcelReadDTO;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.RMeetingJoinUser;
import com.ht.cloud.model.vo.exam.ExamImportQuestionVo;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.ht.cloud.utils.ExcelUtils;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考试题管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试题管理控制器", satellite = false)
@RequestMapping("/examQuestion")
public class ExamQuestionController {

    @Autowired
    private IBExamQuestionBankService examQuestionBankService;

    /**
     * 导入试题Excel转换成List对象给前端
     */
    @SatPermission(apiDesc = "导入试题Excel转换成List对象给前端", satellite = false)
    @PostMapping("/importQuestion")
    public CommonResponse<List<ExamImportQuestionVo>> importQuestion(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream(); // 自动关闭流
             ExcelReader reader = ExcelUtil.getReader(inputStream)) { // 使用try-with-resources
            List<MeetingRoomUseInfoExcelReadDTO> dataList = ExcelUtils.readerSheetData(
                    reader,
                    "导入题目模板",  // 实际sheet名称
                    MeetingRoomUseInfoExcelReadDTO.class
            );
            //数据校验
            for (int dataIdx = 0; dataIdx < dataList.size(); dataIdx++) {
                MeetingRoomUseInfoExcelReadDTO data = dataList.get(dataIdx);
                int sort = dataIdx + 2;
            }

        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
        return CommonResponse.success();
    }
}
