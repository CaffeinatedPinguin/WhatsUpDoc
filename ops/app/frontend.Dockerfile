# Built from the repository root: docker build -f ops/app/frontend.Dockerfile .
FROM node:26-alpine@sha256:5f34ae846dc28d3666d2929d94301a3cf79ca946c36f467525ee869dfb171e33 AS build
WORKDIR /src/frontend
COPY frontend/package.json frontend/pnpm-lock.yaml ./
RUN npx --yes "$(node -p 'require("./package.json").packageManager')" install --frozen-lockfile
COPY frontend ./
# Types and tests belong to CI; the image build only bundles.
RUN npx --yes "$(node -p 'require("./package.json").packageManager')" exec vite build

FROM nginxinc/nginx-unprivileged:stable-alpine@sha256:f5116ed4606f3eb015dd4a8e28cb9b351476dc0ad4bc6e9f93b19cec130cdf03
# Lets the configuration use the DNS server of the container as nginx resolver.
ENV NGINX_ENTRYPOINT_LOCAL_RESOLVERS=1
ENV BACKEND_URL=http://backend:8080
COPY ops/app/nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /src/frontend/dist /usr/share/nginx/html
USER 101:101
EXPOSE 8080
