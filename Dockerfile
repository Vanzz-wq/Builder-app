FROM node:24-alpine
WORKDIR /app
COPY package.json ./
COPY server ./server
COPY frontend ./frontend
COPY assets ./assets
RUN chmod -R a+rX /app
USER node
EXPOSE 3000
CMD ["node", "server/index.js"]
