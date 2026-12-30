# Conteneur du front étudiant (CSR) : Nginx et les fichiers HTML, CSS et JavaScript
FROM nginx:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY static /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=5s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1/etudiant/index.html || exit 1
