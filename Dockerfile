# 构建前请先执行：cd ui && npm install && npm run build
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY modules ./modules
COPY apps ./apps
RUN mvn -q -DskipTests -pl apps/uaa-server -am package

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd -r uaa && useradd -r -g uaa uaa
COPY --from=build /src/apps/uaa-server/target/uaa-server.jar app.jar
USER uaa
EXPOSE 9000
ENV JAVA_OPTS="-Xms256m -Xmx512m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
