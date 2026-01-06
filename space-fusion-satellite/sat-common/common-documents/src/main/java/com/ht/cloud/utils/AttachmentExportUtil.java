package com.ht.cloud.utils;

import com.github.liaochong.myexcel.utils.TempFileOperator;
import com.sf.core.exception.InvalidParamException;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.poifs.crypt.EncryptionInfo;
import org.apache.poi.poifs.crypt.EncryptionMode;
import org.apache.poi.poifs.crypt.Encryptor;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

/**
 * @program: sat-manager-cloud
 * @description: 复写com.github.liaochong.myexcel.utils.AttachmentExportUtil以支持JDK17
 * @author: JiachengLai
 * @create: 2023-09-17
 **/
public class AttachmentExportUtil {
    public AttachmentExportUtil() {
    }

    public static void export(Workbook workbook, String fileName, HttpServletResponse response) {
        try {
            String suffix = ".xlsx";
            if (workbook instanceof HSSFWorkbook) {
                if (fileName.endsWith(suffix)) {
                    fileName = fileName.substring(0, fileName.length() - 1);
                }

                suffix = ".xls";
                response.setContentType("application/vnd.ms-excel");
            } else {
                response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            }

            if (!fileName.endsWith(suffix)) {
                fileName = fileName + suffix;
            }

            setAttachmentConfig(fileName, response);
            workbook.write(response.getOutputStream());
        } catch (IOException var7) {
           throw new InvalidParamException(var7.getMessage());
        } finally {
            clear(workbook);
        }

    }

    public static void encryptExport(Workbook workbook, String fileName, HttpServletResponse response, String password) {
        if (workbook instanceof HSSFWorkbook) {
            throw new IllegalArgumentException("Document encryption for.xls is not supported");
        } else {
            Path path = null;

            try {
                String suffix = ".xlsx";
                path = TempFileOperator.createTempFile("encrypt_temp", suffix);
                workbook.write(Files.newOutputStream(path));
                POIFSFileSystem fs = new POIFSFileSystem();
                EncryptionInfo info = new EncryptionInfo(EncryptionMode.standard);
                Encryptor enc = info.getEncryptor();
                enc.confirmPassword(password);
                OPCPackage opc = OPCPackage.open(path.toFile(), PackageAccess.READ_WRITE);
                Throwable var10 = null;

                try {
                    OutputStream os = enc.getDataStream(fs);
                    Throwable var12 = null;

                    try {
                        opc.save(os);
                    } catch (Throwable var50) {
                        var12 = var50;
                        throw var50;
                    } finally {
                        if (os != null) {
                            if (var12 != null) {
                                try {
                                    os.close();
                                } catch (Throwable var49) {
                                    var12.addSuppressed(var49);
                                }
                            } else {
                                os.close();
                            }
                        }

                    }
                } catch (Throwable var52) {
                    var10 = var52;
                    throw var52;
                } finally {
                    if (opc != null) {
                        if (var10 != null) {
                            try {
                                opc.close();
                            } catch (Throwable var48) {
                                var10.addSuppressed(var48);
                            }
                        } else {
                            opc.close();
                        }
                    }

                }

                if (!fileName.endsWith(suffix)) {
                    fileName = fileName + suffix;
                }

                response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                setAttachmentConfig(fileName, response);
                fs.writeFilesystem(response.getOutputStream());
            } catch (InvalidFormatException | GeneralSecurityException | IOException var54) {
               throw new InvalidParamException(var54.getMessage());
            } finally {
                clear(workbook);
                TempFileOperator.deleteTempFile(path);
            }

        }
    }

    private static void clear(Workbook workbook) {
        if (workbook instanceof SXSSFWorkbook) {
            ((SXSSFWorkbook) workbook).dispose();
        }

        try {
            workbook.close();
        } catch (IOException var2) {
            var2.printStackTrace();
        }

    }

    public static void export(Path path, String fileName, HttpServletResponse response) {
        try {
            response.setContentType("application/octet-stream");
            setAttachmentConfig(fileName, response);
            response.getOutputStream().write(Files.readAllBytes(path));
        } catch (IOException var7) {
           throw new InvalidParamException(var7.getMessage());
        } finally {
            TempFileOperator.deleteTempFile(path);
        }

    }

    private static void setAttachmentConfig(String fileName, HttpServletResponse response) throws UnsupportedEncodingException {
        response.setCharacterEncoding("UTF-8");
        response.addHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(fileName, "UTF-8").replace("+", "%20"));
    }
}
