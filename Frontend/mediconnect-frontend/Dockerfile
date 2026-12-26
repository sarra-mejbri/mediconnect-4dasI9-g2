# Image du front Angular (format de l'atelier Docker)
# Avant : ng build  -> genere dist/mediconnect-frontend/browser
FROM nginx:alpine
EXPOSE 80
COPY nginx.conf /etc/nginx/conf.d/default.conf
ADD dist/mediconnect-frontend/browser /usr/share/nginx/html
