# CineBox en Render (plan gratis, 512 MB). Render construye esta imagen desde GitHub.
# La base de datos sigue siendo MySQL en Clever Cloud: sus datos llegan por las variables MYSQL_ADDON_*.

# 1) Compilar con Maven
FROM maven:3.9-eclipse-temurin-17 AS compilacion
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# 2) Imagen liviana solo con el JRE y el .jar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=compilacion /app/target/cinebox-0.0.1-SNAPSHOT.jar app.jar
# Memoria ajustada a los 512 MB del plan gratis de Render
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
# Render indica el puerto en la variable PORT (application.properties usa ${PORT:8080})
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
