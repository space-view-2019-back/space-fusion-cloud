# 使用最新的 OpenJDK 21-jre 镜像作为运行时镜像
FROM eclipse-temurin:21 AS builder
WORKDIR /build

# 改为每个微服务对应的名字
ARG JAR_FILE=target/sat-space-dynamics-1.0-SNAPSHOT.jar

# 复制 JAR 文件到工作目录并进行解压
COPY ${JAR_FILE} app.jar
RUN java -Djarmode=layertools -jar app.jar extract && rm app.jar

# 使用最新的 OpenJDK 21-jre 镜像作为运行时镜像
FROM eclipse-temurin:21-jre
LABEL maintainer="qxsj@szhtdfh.com"
ENV TZ=Asia/Shanghai

# 改为每个微服务对应的名字
WORKDIR sat-space-dynamics

# 从构建阶段复制解压后的文件
COPY --from=builder /build/dependencies/ ./
COPY --from=builder /build/snapshot-dependencies/ ./
COPY --from=builder /build/spring-boot-loader/ ./
COPY --from=builder /build/application/ ./

# 改为每个微服务对应的端口
EXPOSE 8091

# 设置容器启动命令
ENV JAVA_OPTS="-Djava.security.egd=file:/dev/./urandom -Dfile.encoding=utf-8 -XX:+UseZGC -XX:+ZGenerational -XX:+ExitOnOutOfMemoryError"
CMD sleep 5; java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher