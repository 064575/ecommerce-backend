# Dockerfile for Spring Boot E-commerce Backend
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/ecommerce-backend-*.jar app.jar

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=default
ENV SERVER_PORT=8080

ENTRYPOINT ["java","-jar","app.jar"]
