FROM node:20-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci --omit=dev
COPY server ./server
COPY docs/v3 ./docs/v3
ENV NODE_ENV=production
EXPOSE 3000
CMD ["npm", "start"]
