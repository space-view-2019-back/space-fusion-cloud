package com.ht.cloud.util;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.geotools.api.data.FeatureReader;
import org.geotools.api.data.SimpleFeatureSource;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.filter.Filter;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.data.shapefile.dbf.DbaseFileHeader;
import org.geotools.data.shapefile.dbf.DbaseFileReader;
import org.geotools.data.shapefile.files.ShpFileType;
import org.geotools.data.shapefile.files.ShpFiles;
import org.geotools.data.shapefile.shp.ShapefileReader;
import org.geotools.data.store.ContentFeatureSource;
import org.geotools.geojson.feature.FeatureJSON;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;

import java.io.*;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

public class ShapeFileReaderUtils {

    /**
     * 校验shp文件
     *
     * @param fileUrl 文件地址 shp或shp文件夹
     * @return File
     * @throws Exception e
     */
    public static File checkShapeFile(String fileUrl) throws Exception {
        File file = new File(fileUrl);
        if (file.isDirectory()) {
            File[] fa = file.listFiles();
            if (fa == null || fa.length < 1) {
                throw new Exception("找不到shp文件");
            }
            boolean flag = true;
            for (File f : fa) {
                if (new ShpFiles(file).exists(ShpFileType.SHP)) {
                    file = f;
                    flag = false;
                    break;
                }
            }
            if (flag) {
                throw new Exception("找不到shp文件");
            }
        } else {
            if (!new ShpFiles(file).exists(ShpFileType.SHP)) {
                throw new Exception("找不到shp文件");
            }
        }
        return file;
    }

    /**
     * shp文件要素源
     *
     * @param fileUrl 文件地址
     * @return ContentFeatureSource
     * @throws Exception e
     */
    public static ContentFeatureSource getFeatureSourceFromShapeFile(String fileUrl) throws Exception {
        ShapefileDataStore sds = null;
        try {
            ShapefileDataStoreFactory dataStoreFactory = new ShapefileDataStoreFactory();
            File file = checkShapeFile(fileUrl);

            sds = (ShapefileDataStore) dataStoreFactory.createDataStore(file.toURI().toURL());
            String type = sds.getTypeNames()[0];
            sds.setCharset(getShapeFileCharsetName(fileUrl));

            return sds.getFeatureSource(type);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            assert sds != null;
            sds.dispose();
        }
    }

    /**
     * 获取要素几何类型
     *
     * @param featureSource 要素源
     * @return 几何类型
     */
    public static String getGeometryTypeName(SimpleFeatureSource featureSource) {
        SimpleFeatureType schema = featureSource.getSchema();
        return schema.getGeometryDescriptor().getType().getName().toString();
    }

    /**
     * shp转geoJsonArray
     *
     * @param fileUrl 文件地址
     * @return JSONArray
     */
    public static JSONArray shapeFileToJsonArray(String fileUrl) throws IOException {
        JSONArray array = new JSONArray();
        FeatureJSON featureJSON = new FeatureJSON();
        FeatureReader<SimpleFeatureType, SimpleFeature> featureReader = null;
        try {
            ContentFeatureSource featureSource = getFeatureSourceFromShapeFile(fileUrl);
            assert featureSource != null;
            featureReader = featureSource.getReader();
            while (featureReader.hasNext()) {
                SimpleFeature feature = featureReader.next();
                StringWriter writer = new StringWriter();
                featureJSON.writeFeature(feature, writer);
                JSONObject json = JSONObject.parseObject(String.valueOf(writer));
                array.add(json);
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (featureReader != null) {
                featureReader.close();
            }
        }

        return array;
    }

    /**
     * shp转geoJsonArray
     *
     * @param fileUrl shp文件地址
     * @param filter  Filter 参考https://docs.geotools.org/latest/userguide/library/main/filter.html
     * @return JSONArray
     */
    public static JSONArray shapeFileToJsonArray(String fileUrl, Filter filter) throws IOException {
        JSONArray array = new JSONArray();
        FeatureJSON featureJSON = new FeatureJSON();
        FeatureReader<SimpleFeatureType, SimpleFeature> featureReader = null;
        try {
            ContentFeatureSource featureSource = getFeatureSourceFromShapeFile(fileUrl);
            assert featureSource != null;
            featureReader = featureSource.getReader(filter);
            while (featureReader.hasNext()) {
                SimpleFeature feature = featureReader.next();
                StringWriter writer = new StringWriter();
                featureJSON.writeFeature(feature, writer);
                JSONObject json = JSONObject.parseObject(String.valueOf(writer));
                array.add(json);
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (featureReader != null) {
                featureReader.close();
            }
        }

        return array;
    }

    /**
     * 获取shp几何对象集合
     *
     * @param fileUrl 文件地址
     * @return 几何集合
     */
    public static List<Geometry> getGeometryList(String fileUrl) throws IOException {
        List<Geometry> geometryList = new ArrayList<>();
        ShapefileReader r = null;
        try {
            r = new ShapefileReader(new ShpFiles(fileUrl), false, false, new GeometryFactory());
            while (r.hasNext()) {
                Geometry shape = (Geometry) r.nextRecord().shape();
                geometryList.add(shape);
            }
        } catch (Exception e) {
            if (r != null) {
                r.close();
            }
            e.printStackTrace();
        }

        return geometryList;
    }

    /**
     * 带过滤器的获取shp几何方法
     * 使用FeatureReader而不是ShapefileReader，效率可能会低一些
     *
     * @param fileUrl shp文件地址
     * @param filter  Filter 参考https://docs.geotools.org/latest/userguide/library/main/filter.html
     * @return List<Geometry>
     */
    public static List<Geometry> getGeometryList(String fileUrl, Filter filter) throws IOException {
        List<Geometry> geometryList = new ArrayList<>();
        FeatureReader<SimpleFeatureType, SimpleFeature> featureReader = null;

        try {
            ContentFeatureSource featureSource = getFeatureSourceFromShapeFile(fileUrl);
            assert featureSource != null;
            featureReader = featureSource.getReader(filter);

            // 遍历featureCollection
            while (featureReader.hasNext()) {
                SimpleFeature feature = featureReader.next();
                Geometry geom = (Geometry) feature.getDefaultGeometry();
                geometryList.add(geom);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (featureReader != null) {
                featureReader.close();
            }
        }

        return geometryList;
    }

    /**
     * 读取shp属性表
     *
     * @param path dbf路径
     * @return JSONArray
     */
    public static JSONArray getAttributesList(String path) {
        JSONArray array = new JSONArray();
        JSONObject object = null;
        Charset charSet = getShapeFileCharsetName(path);
        // try()的括号中可以写多行声明,每个声明的变量类型都必须是Closeable的子类,用分号隔开，自动close
        try (DbaseFileReader reader = new DbaseFileReader(new ShpFiles(path), false, charSet)) {
            DbaseFileHeader header = reader.getHeader();
            int numFields = header.getNumFields();
            // 迭代读取记录
            while (reader.hasNext()) {
                try {
                    Object[] entry = reader.readEntry();
                    object = new JSONObject();
                    for (int i = 0; i < numFields; i++) {
                        String title = header.getFieldName(i);
                        Object value = entry[i];
                        object.put(title, value);
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
                array.add(object);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        // 关闭
        return array;
    }

    /**
     * shp转geoJsonObject
     *
     * @param fileUrl 文件地址
     * @return JSONObject
     */
    public static JSONObject ShapeFileToGeoJsonObject(String fileUrl) throws IOException {
        JSONObject res = new JSONObject();
        res.put("type", "FeatureCollection");
        res.put("features", shapeFileToJsonArray(fileUrl));
        return res;
    }

    public static JSONObject ShapeFileToGeoJsonObject(String fileUrl, Filter filter) throws IOException {
        JSONObject res = new JSONObject();
        res.put("type", "FeatureCollection");
        res.put("features", shapeFileToJsonArray(fileUrl, filter));
        return res;
    }

    /**
     * 高版本arcgis生成的shp会有一个cpg文件记录编码格式
     *
     * @param path shp路径
     * @return 编码格式
     */
    static Charset getShapeFileCharsetName(String path) {
        path = path.replaceAll(".shp", ".cpg");
        File pFile = new File(path);
        String encode = "GBK";
        if (!pFile.exists() || !pFile.isFile()) {
            return Charset.forName(encode);
        }
        File file = new File(path);
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String tempString;
            // 一次读入一行，直到读入null为文件结束
            while ((tempString = reader.readLine()) != null) {
                // 显示行号
                if ("UTF-8".equals(tempString.toUpperCase())) {
                    encode = "UTF-8";
                    break;
                }
                break;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return Charset.forName(encode);
    }

}
