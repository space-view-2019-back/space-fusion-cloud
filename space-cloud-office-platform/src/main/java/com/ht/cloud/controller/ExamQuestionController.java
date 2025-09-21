package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.dto.exam.ExamQuestionImportDTO;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionDTO;
import com.ht.cloud.model.entity.BExamQuestion;
import com.ht.cloud.model.vo.exam.ExamImportQuestionVo;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.ht.cloud.service.IBExamQuestionService;
import com.ht.cloud.service.IDCustomDictService;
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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考试题目管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试题目管理控制器", satellite = false)
@RequestMapping("/examQuestion")
public class ExamQuestionController {

    @Autowired
    private IBExamQuestionService examQuestionService;

    @Autowired
    private IDCustomDictService dictService;

    /**
     * 导入试题Excel转换成List对象给前端
     */
    @SatPermission(apiDesc = "导入试题Excel转换成List对象给前端", satellite = false)
    @PostMapping("/importQuestion")
    public CommonResponse<List<ExamImportQuestionVo>> importQuestion(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream(); // 自动关闭流
             ExcelReader reader = ExcelUtil.getReader(inputStream)) { // 使用try-with-resources
            
            // 读取Excel数据，使用指定的DTO
            List<ExamQuestionImportDTO> dataList = ExcelUtils.readerSheetData(
                    reader,
                    "导入题目模板",
                    ExamQuestionImportDTO.class
            );
            
            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("导入的Excel数据为空");
            }
            
            List<ExamImportQuestionVo> resultList = new ArrayList<>();
            
            // 处理Excel数据，转换成VO对象
            for (int i = 0; i < dataList.size(); i++) {
                ExamQuestionImportDTO dto = dataList.get(i);
                
                // 数据校验
                if (StrUtil.isBlank(dto.getType()) || StrUtil.isBlank(dto.getTitle())) {
                    return CommonResponse.error("第" + (i + 2) + "行数据题目类型或题目标题不能为空");
                }
                
                ExamImportQuestionVo vo = new ExamImportQuestionVo();
                
                // 设置题目类型
                setQuestionType(dto, vo);
                
                // 设置题目标题和答案
                vo.setTitle(dto.getTitle());
                vo.setAnswer(dto.getAnswer());
                vo.setAnalysis(dto.getAnalysis());
                
                // 处理选项
                processOptions(dto, vo);
                
                // 处理答案关键字
                if (StrUtil.isNotBlank(dto.getAnswerKeywords())) {
                    vo.setAnswerKeywords(dto.getAnswerKeywords());
                }
                
                // 处理评分方式
                if (StrUtil.isNotBlank(dto.getScoreType())) {
                    vo.setScoreType(dto.getScoreType());
                }
                
                // 处理问答题上传附件
                if (StrUtil.isNotBlank(dto.getAttachment())) {
                    vo.setHasAttachment("是".equals(dto.getAttachment()));
                }
                
                resultList.add(vo);
            }

            if(CollectionUtil.isNotEmpty(resultList)){
                // 按照题型code排序,从小到大
                resultList.sort(Comparator.comparingInt(vo -> vo.getType().getCode()));
            }
            
            return CommonResponse.success(resultList);
            
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
    }

    /**
     * 题目新增编辑
     * @param dtoList
     * @return
     */
    @SatPermission(apiDesc = "题目新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody List<SaveExamQuestionDTO> dtoList) {
        CommonResponse<?> commonResponse = examQuestionService.saveData(dtoList);
        return commonResponse;
    }

    /**
     * 逻辑删除
     */
    @SatPermission(apiDesc = "逻辑删除", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestBody List<Long> idList) {
        CommonResponse<?> commonResponse = examQuestionService.deleteData(idList);
        return commonResponse;
    }

    /**
     * 题目列表
     */
    @SatPermission(apiDesc = "题目列表", satellite = false)
    @PostMapping("/questionList")
    public CommonResponse<List<BExamQuestion>> questionList(@RequestParam(name = "bankId") Long bankId) {
        CommonResponse<List<BExamQuestion>> commonResponse = examQuestionService.questionList(bankId);
        return commonResponse;
    }

    /**
     * 模板下载
     */
    @SatPermission(apiDesc = "模板下载", satellite = false)
    @PostMapping("/templateDownload")
    public CommonResponse<String> templateDownload() {
        String examQuestionImportTemplate = dictService.getValue("EXAM_QUESTION_IMPORT_TEMPLATE_URL");
        return CommonResponse.success(examQuestionImportTemplate);
    }

    /**
     * 设置题目类型
     */
    private void setQuestionType(ExamQuestionImportDTO dto, ExamImportQuestionVo vo) {
        switch (dto.getType()) {
            case "单选题":
                vo.setType(ExamQuestionTypeEnum.SINGLE_CHOICE);
                break;
            case "多选题":
                vo.setType(ExamQuestionTypeEnum.MULTIPLE_CHOICE);
                break;
            case "判断题":
                vo.setType(ExamQuestionTypeEnum.JUDGMENT);
                break;
            case "填空题":
                vo.setType(ExamQuestionTypeEnum.FILL_BLANK);
                break;
            case "问答题":
                vo.setType(ExamQuestionTypeEnum.ESSAY);
                break;
            default:
                vo.setType(null);
                break;
        }
    }
    
    /**
     * 处理题目选项
     */
    private void processOptions(ExamQuestionImportDTO dto, ExamImportQuestionVo vo) {
        // 单选题、多选题、判断题需要处理选项
        if (ExamQuestionTypeEnum.SINGLE_CHOICE.equals(vo.getType()) 
                || ExamQuestionTypeEnum.MULTIPLE_CHOICE.equals(vo.getType())
                || ExamQuestionTypeEnum.JUDGMENT.equals(vo.getType())
                || ExamQuestionTypeEnum.FILL_BLANK.equals(vo.getType())) {
            
            JSONArray optionsArray = new JSONArray();
            
            // 处理选项A
            if (StrUtil.isNotBlank(dto.getOptionA())) {
                JSONObject optionA = new JSONObject();
                optionA.set("key", "A");
                optionA.set("value", dto.getOptionA());
                optionsArray.add(optionA);
            }
            
            // 处理选项B
            if (StrUtil.isNotBlank(dto.getOptionB())) {
                JSONObject optionB = new JSONObject();
                optionB.set("key", "B");
                optionB.set("value", dto.getOptionB());
                optionsArray.add(optionB);
            }
            
            // 处理选项C
            if (StrUtil.isNotBlank(dto.getOptionC())) {
                JSONObject optionC = new JSONObject();
                optionC.set("key", "C");
                optionC.set("value", dto.getOptionC());
                optionsArray.add(optionC);
            }
            
            // 处理选项D
            if (StrUtil.isNotBlank(dto.getOptionD())) {
                JSONObject optionD = new JSONObject();
                optionD.set("key", "D");
                optionD.set("value", dto.getOptionD());
                optionsArray.add(optionD);
            }

            // 处理选项E
            if (StrUtil.isNotBlank(dto.getOptionE())) {
                JSONObject optionE = new JSONObject();
                optionE.set("key", "E");
                optionE.set("value", dto.getOptionE());
                optionsArray.add(optionE);
            }

            // 处理选项F
            if (StrUtil.isNotBlank(dto.getOptionF())) {
                JSONObject optionF = new JSONObject();
                optionF.set("key", "F");
                optionF.set("value", dto.getOptionF());
                optionsArray.add(optionF);
            }

            // 处理选项G
            if (StrUtil.isNotBlank(dto.getOptionG())) {
                JSONObject optionG = new JSONObject();
                optionG.set("key", "G");
                optionG.set("value", dto.getOptionG());
                optionsArray.add(optionG);
            }

            // 处理选项H
            if (StrUtil.isNotBlank(dto.getOptionH())) {
                JSONObject optionH = new JSONObject();
                optionH.set("key", "H");
                optionH.set("value", dto.getOptionH());
                optionsArray.add(optionH);
            }
            
            if (!optionsArray.isEmpty()) {
                vo.setOptions(optionsArray.toString());
            }
            
            // 处理答案格式
            processAnswerFormat(vo);
        }
    }
    
    /**
     * 处理答案格式
     */
    private void processAnswerFormat(ExamImportQuestionVo vo) {
        if (vo.getAnswer() == null) {
            return;
        }
        if (ExamQuestionTypeEnum.SINGLE_CHOICE.equals(vo.getType())) {
            // 单选题答案格式
            vo.setAnswer(vo.getAnswer());
        } else if (ExamQuestionTypeEnum.MULTIPLE_CHOICE.equals(vo.getType())) {
            // 多选题答案格式
            JSONArray answerArray = new JSONArray();
            // 将多选题答案如"ACD"转换为["A", "C", "D"]
            char[] answers = vo.getAnswer().toCharArray();
            for (char ans : answers) {
                answerArray.add(String.valueOf(ans));
            }
            vo.setAnswer(answerArray.toString());
        } else if (ExamQuestionTypeEnum.JUDGMENT.equals(vo.getType())) {
            // 判断题答案格式
            vo.setAnswer(vo.getAnswer());
        } else if (ExamQuestionTypeEnum.FILL_BLANK.equals(vo.getType())) {
            // 填空题答案格式
            String[] answers = vo.getAnswer().split(",");
            JSONArray answerArray = new JSONArray();
            for (String ans : answers) {
                answerArray.add(ans);
            }
            vo.setAnswer(answerArray.toString());
        }
    }
}
