FROM eclipse-temurin:21-jdk-jammy

RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

RUN addgroup spring && adduser --ingroup spring spring

WORKDIR /app
RUN chown spring:spring /app

USER spring:spring