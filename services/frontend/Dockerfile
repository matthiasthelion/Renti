# ---- Giai đoạn 1: build bằng Node ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Biến VITE_* được "đóng" vào file JS lúc build, không đổi được khi container đã chạy
ARG VITE_USE_MOCK=false
ARG VITE_API_BASE_URL=/api/v1
ENV VITE_USE_MOCK=$VITE_USE_MOCK \
    VITE_API_BASE_URL=$VITE_API_BASE_URL
RUN npm run build

# ---- Giai đoạn 2: phục vụ file tĩnh bằng Nginx ----
# Cấu hình Nginx (SPA fallback + proxy /api → gateway) nằm ở deploy/nginx/nginx.conf,
# được docker-compose gắn vào /etc/nginx/conf.d/default.conf
FROM nginx:1.29-alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
