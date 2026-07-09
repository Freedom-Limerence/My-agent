# ============================================
# 阶段 1：构建前端
# ============================================
FROM node:22-alpine AS frontend-builder

WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json* ./
RUN npm ci --registry=https://registry.npmmirror.com

COPY frontend/ ./
RUN npm run build

# ============================================
# 阶段 2：构建后端
# ============================================
FROM maven:3.9-eclipse-temurin-21-alpine AS backend-builder

WORKDIR /app
# 先复制 pom.xml 下载依赖（利用 Docker 缓存层）
COPY pom.xml ./
RUN mvn dependency:go-offline -B -q

# 复制源码并打包
COPY src/ ./src/
RUN mvn clean package -DskipTests -B -q

# ============================================
# 阶段 3：运行环境（Nginx + JDK）
# 微信云托管只暴露 80 端口，Nginx 负责：
#   - /         → 前端静态文件
#   - /api/*    → 反向代理到后端 localhost:8123
# ============================================
FROM nginx:alpine

# 安装 JDK21 和 curl（用于启动脚本检测后端就绪）
RUN apk add --no-cache openjdk21-jre-headless curl

# 复制 Nginx 配置
COPY nginx.conf /etc/nginx/nginx.conf

# 复制前端构建产物
COPY --from=frontend-builder /app/frontend/dist /usr/share/nginx/html

# 复制后端 JAR
COPY --from=backend-builder /app/target/yupi-ai-agent-0.0.1-SNAPSHOT.jar /app/app.jar

# 启动脚本：先启动后端，轮询端口就绪后再启动 Nginx
RUN echo '#!/bin/sh' > /app/start.sh && \
    echo 'echo "[start] launching backend..."' >> /app/start.sh && \
    echo 'java -jar /app/app.jar --spring.profiles.active=prod &' >> /app/start.sh && \
    echo 'echo "[start] waiting for backend..."' >> /app/start.sh && \
    echo 'for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15; do' >> /app/start.sh && \
    echo '  if curl -s -o /dev/null http://127.0.0.1:8123/; then' >> /app/start.sh && \
    echo '    echo "[start] backend ready"' >> /app/start.sh && \
    echo '    break' >> /app/start.sh && \
    echo '  fi' >> /app/start.sh && \
    echo '  sleep 2' >> /app/start.sh && \
    echo 'done' >> /app/start.sh && \
    echo 'echo "[start] launching nginx..."' >> /app/start.sh && \
    echo 'exec nginx -g "daemon off;"' >> /app/start.sh && \
    chmod +x /app/start.sh

EXPOSE 80

CMD ["/app/start.sh"]