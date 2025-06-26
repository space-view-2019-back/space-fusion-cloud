package com.ht.cloud.service.impl;

import com.ht.cloud.service.LibreOfficeConversionService;
import org.jodconverter.core.DocumentConverter;
import org.jodconverter.core.office.OfficeException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;

@Service
public class LibreOfficeConversionServiceImpl implements LibreOfficeConversionService {

    @Autowired
    private DocumentConverter converter;

    @Override
    public void convertFile(File source, File target){
        try {
            converter.convert(source).to(target).execute();
        } catch (OfficeException e) {
            throw new RuntimeException(e);
        }
    }

}
