package com.ht.cloud.util;

import org.geotools.api.data.DataStoreFinder;
import org.geotools.api.data.FeatureWriter;
import org.geotools.api.data.SimpleFeatureStore;
import org.geotools.api.data.Transaction;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.filter.Filter;
import org.geotools.api.filter.FilterFactory;
import org.geotools.api.referencing.FactoryException;
import org.geotools.data.DefaultTransaction;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.data.simple.SimpleFeatureCollection;
import org.geotools.factory.CommonFactoryFinder;
import org.geotools.feature.DefaultFeatureCollection;
import org.geotools.feature.FeatureIterator;
import org.geotools.feature.FeatureTypes;
import org.geotools.feature.simple.SimpleFeatureBuilder;
import org.geotools.feature.simple.SimpleFeatureTypeBuilder;
import org.geotools.geojson.feature.FeatureJSON;
import org.geotools.geojson.geom.GeometryJSON;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShapeFileWriterUtils {

    private static Map<Class<?>, SimpleFeatureType> typeMap = new HashMap<>();

    private static SimpleFeatureType createFeatureType(Class<?> binding) throws FactoryException {
        SimpleFeatureType cacheType = typeMap.get(binding);
        if (cacheType == null) {
            SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
            // set global state
            builder.setName("Location");
            // 设置坐标系
            builder.setSRS("EPSG:4326");

            // add attributes in order
            builder.add("the_geom", binding);
            builder.length(15).add("FIRST_FLD", String.class); // <- 15 chars width for name field
            builder.length(15).add("type", String.class);
            typeMap.put(binding, builder.buildFeatureType());
            return typeMap.get(binding);
        }
        return cacheType;
    }

    public static void writePointData(String filePath, Class<?> binding, double... point) {
        try {
            // 定义要素类型
            final SimpleFeatureType TYPE = createFeatureType(binding);
            DefaultFeatureCollection collection = new DefaultFeatureCollection("internal", TYPE);
            GeometryFactory geometryFactory = new GeometryFactory();
            SimpleFeatureBuilder featureBuilder = new SimpleFeatureBuilder(TYPE);
            Object valInfo = null;
            // 使用geometryFactory 创建要素
            if (binding.equals(Point.class)) {
                valInfo = geometryFactory.createPoint(new Coordinate(point[0], point[0]));
            } else if (binding.equals(Polygon.class)) {
                Coordinate[] cooArr = new Coordinate[point.length / 2];
                for (int i = 0; i < point.length; i = i + 2) {
                    cooArr[i / 2] = new Coordinate(point[i], point[i + 1]);
                }
                valInfo = geometryFactory.createPolygon(cooArr);
            }
            Object[] obj = {valInfo, "First", binding.getSimpleName()};
            // 使用SimpleFeatureBuilder创建要素
            SimpleFeature feature = featureBuilder.buildFeature(null, obj);
            collection.add(feature);
            buildShp(collection, filePath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 单个过滤器的要素移除
     *
     * @param match Filter 参考https://docs.geotools.org/latest/userguide/library/main/filter.html
     * @param path  shp路径
     * @throws IOException e
     */
    public static void removeFeatures(Filter match, String path) throws Exception {
        ShapefileDataStore shapefileDataStore = getShpDataStore(path);
        String typeName = shapefileDataStore.getTypeNames()[0];
        SimpleFeatureStore dataStore = (SimpleFeatureStore) shapefileDataStore.getFeatureSource(typeName);
        Transaction transaction = new DefaultTransaction("remove");
        dataStore.setTransaction(transaction);
        try {
            dataStore.removeFeatures(match);
            transaction.commit();
        } catch (Exception e) {
            transaction.rollback();
        } finally {
            transaction.close();
        }
    }

    /**
     * 多个过滤器的要素移除 单纯记录下FilterFactory2用法，建议条件自己写成单个的
     *
     * @param match Filter 参考https://docs.geotools.org/latest/userguide/library/main/filter.html
     * @param path  shp路径
     * @throws IOException e
     */
    public static void removeFeatures(List<Filter> match, String path) throws Exception {
        // 多个filter可以这样拼成一个
        FilterFactory ff = CommonFactoryFinder.getFilterFactory();
        Filter filter = ff.or(match);
        Filter filterAnd = ff.and(match);

        removeFeatures(filter, path);
    }

    /**
     * 修改shp文件要素的属性
     *
     * @param attributeName  属性字段名
     * @param attributeValue 属性值
     * @param filter         查询filter
     * @param path           文件路径
     * @throws IOException e
     */
    public static void modifyFeatures(String[] attributeName, Object[] attributeValue, Filter filter, String path) throws Exception {
        ShapefileDataStore shapefileDataStore = getShpDataStore(path);
        Transaction transaction = new DefaultTransaction("modify");
        String typeName = shapefileDataStore.getTypeNames()[0];
        SimpleFeatureStore dataStore = (SimpleFeatureStore) shapefileDataStore.getFeatureSource(typeName);
        dataStore.setTransaction(transaction);
        try {
            dataStore.modifyFeatures(attributeName, attributeValue, filter);
            transaction.commit();
        } catch (Exception e) {
            e.printStackTrace();
            transaction.rollback();
        } finally {
            transaction.close();
        }
    }

    /**
     * 给现有shp增加要素
     *
     * @param featureCollection SimpleFeatureCollection
     * @param path              shp路径
     * @throws Exception e
     */
    public static void appendFeature(SimpleFeatureCollection featureCollection, String path) throws Exception {
        // 创建输出数据存储
        ShapefileDataStore shpDataStore = getShpDataStore(path);
        SimpleFeatureType inputSchema = featureCollection.getSchema();
        SimpleFeatureType dataStoreSchema = shpDataStore.getSchema();
        if (FeatureTypes.equals(inputSchema, dataStoreSchema)) {
            throw new Exception("error! featureCollection schema not equals to dataStore schema!");
        }
        addFeatureTransaction(shpDataStore, featureCollection);
    }

    /**
     * 生成shp
     *
     * @param featureCollection SimpleFeatureCollection
     * @param path              输出路径 shp结尾
     * @throws IOException e
     */
    public static void buildShp(SimpleFeatureCollection featureCollection, String path) throws Exception {
        File pathFile = new File(path);
        File parentFile = new File(pathFile.getParent());
        if (!parentFile.exists()) {
            parentFile.mkdirs();
        }
        // 创建输出数据存储
        ShapefileDataStore newDataStore = getShpDataStore(path);
        SimpleFeatureType type = featureCollection.getSchema();

        // 设置输出数据存储
        newDataStore.createSchema(type);
        // 设置坐标系
        newDataStore.forceSchemaCRS(type.getCoordinateReferenceSystem());

        addFeatureTransaction(newDataStore, featureCollection);
    }

    /**
     * geoJson文件转shp
     *
     * @param geoJson geoJson文件
     * @param path    文件输出地址 .shp结尾
     * @throws IOException e
     */
    public static void geoJSON2Shp(File geoJson, String path) throws Exception {
        InputStream in = new FileInputStream(geoJson);
        geoJSON2Shp(in, path);
    }

    /**
     * geoJson转shp 流式
     *
     * @param input geoJson流
     * @param path  文件输出地址 .shp结尾
     * @throws IOException e
     */
    public static void geoJSON2Shp(InputStream input, String path) throws Exception {

        FeatureJSON fjson = new FeatureJSON(new GeometryJSON(15));

        FeatureIterator<SimpleFeature> jsonIt = fjson.streamFeatureCollection(input);

        if (!jsonIt.hasNext()) {
            throw new IllegalArgumentException(
                    "Cannot create shapefile. GeoJSON stream is empty");
        }

        FeatureWriter<SimpleFeatureType, SimpleFeature> writer = null;

        try {
            // 创建输出数据存储
            ShapefileDataStore shpDataStore = getShpDataStore(path);

            // use feature type of first feature
            SimpleFeature firstFeature = jsonIt.next();
            shpDataStore.createSchema(firstFeature.getFeatureType());

            writer = shpDataStore.getFeatureWriterAppend(
                    shpDataStore.getTypeNames()[0], Transaction.AUTO_COMMIT);

            addFeature(firstFeature, writer);

            while (jsonIt.hasNext()) {
                SimpleFeature feature = jsonIt.next();
                addFeature(feature, writer);
            }
        } finally {
            if (writer != null) {
                writer.close();
            }
        }
    }

    /**
     * 若文件存在，返回该shp；若不存在，创建新dataStore
     *
     * @param path 文件路径
     * @return ShapefileDataStore
     * @throws IOException e
     */
    private static ShapefileDataStore getShpDataStore(String path) throws Exception {
        File newFile = new File(path);
        ShapefileDataStore inputDataStore;
        if (newFile.exists()) {
            inputDataStore = (ShapefileDataStore) DataStoreFinder.getDataStore(
                    Collections.singletonMap("url", newFile.toURI().toURL()));
        } else {
            ShapefileDataStoreFactory dataStoreFactory = new ShapefileDataStoreFactory();
            inputDataStore = (ShapefileDataStore) dataStoreFactory.createNewDataStore(
                    Collections.singletonMap("url", newFile.toURI().toURL()));
        }
        inputDataStore.setCharset(ShapeFileReaderUtils.getShapeFileCharsetName(path));
        return inputDataStore;
    }

    private static void addFeatureTransaction(ShapefileDataStore dataStore, SimpleFeatureCollection featureCollection) throws IOException {
        Transaction transaction = new DefaultTransaction("create");
        String typeName = dataStore.getTypeNames()[0]; // shp文件名称？
        SimpleFeatureStore featureStore = (SimpleFeatureStore) dataStore.getFeatureSource(typeName);

        // 写入要素
        featureStore.setTransaction(transaction);
        try {
            featureStore.addFeatures(featureCollection);
            transaction.commit();
        } catch (Exception problem) {
            problem.printStackTrace();
            transaction.rollback();
        } finally {
            transaction.close();
        }
    }


    private static void addFeature(SimpleFeature feature, FeatureWriter<SimpleFeatureType, SimpleFeature> writer) throws IOException {

        SimpleFeature toWrite = writer.next();
        for (int i = 0; i < toWrite.getType().getAttributeCount(); i++) {
            String name = toWrite.getType().getDescriptor(i).getLocalName();
            toWrite.setAttribute(name, feature.getAttribute(name));
        }

        // copy over the user data
        if (!feature.getUserData().isEmpty()) {
            toWrite.getUserData().putAll(feature.getUserData());
        }

        // perform the write
        writer.write();
    }

}
