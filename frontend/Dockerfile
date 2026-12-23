# ---- ビルド用 ----
FROM node:26-alpine AS build
WORKDIR /app

# この 2 つが変わらない限り、npm ci はキャッシュが使われる
COPY package.json package-lock.json ./
# package-lock.json に書かれたバージョンをそのまま入れる
RUN npm ci

COPY . .
RUN npm run build

# ---- 実行用 ----
FROM nginx:stable-alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html