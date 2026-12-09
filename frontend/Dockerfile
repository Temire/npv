# syntax=docker/dockerfile:1.7
# Static SPA image for either frontend (Vite bakes VITE_* into the bundle at build time):
#   docker build -f frontend/Dockerfile --build-arg APP=npv-web \
#     --build-arg VITE_API_BASE_URL=https://npv-api.pario.ng/api/v1/ -t npv/npv-web:<rev> frontend
# VITE_GOOGLE_MAPS_KEY is a *browser* key (public by design); pass it as a build arg,
# never commit it. Nothing secret may be passed here: every VITE_* value ships to browsers.
ARG NODE_IMAGE=node:20-alpine
ARG SERVE_IMAGE=nginxinc/nginx-unprivileged:1.27-alpine

FROM ${NODE_IMAGE} AS build
ARG APP
ARG VITE_API_BASE_URL=https://npv-api.pario.ng/api/v1/
ARG VITE_GOOGLE_MAPS_KEY=
WORKDIR /app
COPY ${APP}/package.json ${APP}/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY ${APP}/ ./
RUN VITE_API_BASE_URL="$VITE_API_BASE_URL" VITE_GOOGLE_MAPS_KEY="$VITE_GOOGLE_MAPS_KEY" npm run build

FROM ${SERVE_IMAGE}
COPY spa-nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 8080
