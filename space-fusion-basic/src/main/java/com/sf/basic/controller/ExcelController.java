package com.sf.basic.controller;

import com.sf.basic.model.bo.excel.ExcelGenerate;
import com.sf.basic.model.bo.excel.ExportExcelConfig;
import com.sf.basic.service.DynamicServiceCaller;
import com.sf.core.annotation.SatPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/excel")
@SatPermission(apiDesc = "excel 相关接口")
public class ExcelController {

    @Autowired
    private DynamicServiceCaller dynamicServiceCaller;

    @PostMapping("/export")
    public void export(@Valid @RequestBody ExportExcelConfig config, HttpServletResponse response) {
        String outPath = new ExcelGenerate(config).transExcelData();
    }

}
