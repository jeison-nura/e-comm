FROM node:24-alpine AS build
WORKDIR /src
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
ARG VITE_API_URL=/api
ARG VITE_LOCALE=es-CO
ARG VITE_CURRENCY=USD
ARG VITE_MAX_ITEM_QUANTITY=1000
ARG VITE_MAX_RESTOCK_QUANTITY=1000000
RUN npm run build

FROM nginx:alpine
ENV BACKEND_URL=http://backend:8080
# The image replaces ${BACKEND_URL} in this template at startup.
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /src/dist /usr/share/nginx/html
