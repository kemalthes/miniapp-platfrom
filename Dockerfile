FROM node:20-alpine AS frontend-builder
WORKDIR /app
COPY frontend/package*.json ./
RUN npm install
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk-jammy AS backend-builder
WORKDIR /build
COPY core/target/core-0.0.1-SNAPSHOT.jar app.jar
RUN java -Djarmode=layertools -jar app.jar extract

FROM eclipse-temurin:21-jre-jammy

RUN apt-get update && apt-get install -y nginx curl && rm -rf /var/lib/apt/lists/*

RUN rm /etc/nginx/sites-enabled/default
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf

WORKDIR /app

COPY --from=backend-builder /build/dependencies/ .
COPY --from=backend-builder /build/spring-boot-loader/ .
COPY --from=backend-builder /build/snapshot-dependencies/ .
COPY --from=backend-builder /build/application/ .

COPY --from=frontend-builder /app/dist/ /usr/share/nginx/html/

COPY docker/start.sh /app/start.sh
RUN chmod +x /app/start.sh

EXPOSE 80

ENTRYPOINT ["/app/start.sh"]