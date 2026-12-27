## stage 1 : Install dependency and Build Next.js application
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

## Stage 2 : runtime image with Production dependencies
FROM node:20-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY --chown=node:node package*.json ./
RUN npm ci --only=production
COPY --chown=node:node --from=build /app/.next ./.next
COPY --chown=node:node --from=build /app/next.config.js ./next.config.js
EXPOSE 3000
USER node
CMD ["npm","run","start"]