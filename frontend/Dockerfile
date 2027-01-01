# Étape 1 : construire les fichiers statiques
FROM node:24-alpine AS construction
WORKDIR /construction
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# Étape 2 : image livrée, nginx sans droits root
FROM nginxinc/nginx-unprivileged:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=construction /construction/dist/ /usr/share/nginx/html/
EXPOSE 8080