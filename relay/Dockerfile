FROM node:24-alpine
WORKDIR /app
COPY relay/src ./relay/src
EXPOSE 8080
ENV HOST=0.0.0.0 PORT=8080
CMD ["node", "relay/src/server.mjs"]
