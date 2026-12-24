# Serves the built React app with nginx. Build the app first: cd frontend, npm install, npm run build.
FROM nginx:alpine
COPY docker/frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY frontend/dist /usr/share/nginx/html