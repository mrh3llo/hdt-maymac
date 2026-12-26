# Giai đoạn 1: Biên dịch mã nguồn bằng Maven
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
COPY scripts ./scripts
COPY supabase ./supabase
RUN mvn -B clean verify

# Giai đoạn 2: Chạy ứng dụng trên môi trường JRE nhẹ
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx384m", "-jar", "app.jar"]
