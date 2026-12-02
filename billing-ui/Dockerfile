# VULNERABLE A PROPOSITO (laboratorio, ADR-0017). Node 18 (EOL), corre como root.
FROM node:18
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY server.js ./
EXPOSE 8080
CMD ["node", "server.js"]
