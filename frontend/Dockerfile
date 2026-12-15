FROM node:22-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM node:22-alpine AS build
WORKDIR /app
ARG BACKEND_URL=http://backend:8080
ARG MODO_DEMO=false
ENV BACKEND_URL=$BACKEND_URL NEXT_PUBLIC_MODO_DEMO=$MODO_DEMO NEXT_TELEMETRY_DISABLED=1
COPY --from=deps /app/node_modules node_modules
COPY . .
RUN npm run build

FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3000 HOSTNAME=0.0.0.0
RUN addgroup -S nutria && adduser -S nutria -G nutria
COPY --from=build --chown=nutria:nutria /app/.next/standalone ./
COPY --from=build --chown=nutria:nutria /app/.next/static ./.next/static
COPY --from=build --chown=nutria:nutria /app/public ./public
USER nutria
EXPOSE 3000
CMD ["node", "server.js"]
