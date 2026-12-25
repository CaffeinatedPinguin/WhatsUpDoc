# Built from the repository root: docker build -f ops/app/frontend.Dockerfile .
FROM node:26-alpine AS build
WORKDIR /src/frontend
COPY frontend/package.json frontend/pnpm-lock.yaml ./
RUN npx --yes "$(node -p 'require("./package.json").packageManager')" install --frozen-lockfile
COPY frontend ./
# Types and tests belong to CI; the image build only bundles.
RUN npx --yes "$(node -p 'require("./package.json").packageManager')" exec vite build

FROM nginxinc/nginx-unprivileged:stable-alpine
# Lets the configuration use the DNS server of the container as nginx resolver.
ENV NGINX_ENTRYPOINT_LOCAL_RESOLVERS=1
ENV BACKEND_URL=http://backend:8080
COPY ops/app/nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /src/frontend/dist /usr/share/nginx/html
EXPOSE 8080
