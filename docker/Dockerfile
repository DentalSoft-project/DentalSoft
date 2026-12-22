# Image Docker autonome pour la base de données DentalSoft (MySQL 8.0)
# Embarque directement le schéma complet (00 à 14) et les données de démonstration.
#
# Construction locale :
#   docker build -t dentalsoft-db:latest -f docker/Dockerfile .
#
# Publication sur Docker Hub :
#   docker login
#   docker tag dentalsoft-db:latest <votre-pseudo>/dentalsoft-db:latest
#   docker push <votre-pseudo>/dentalsoft-db:latest

FROM mysql:8.0

ENV MYSQL_ROOT_PASSWORD=dentalsoft \
    MYSQL_DATABASE=dentalsoftbd \
    TZ=Africa/Casablanca

# Copie du schéma SQL et des seeds directement dans l'image
COPY src/main/resources/db/ /db/
COPY docker/init-db.sh /docker-entrypoint-initdb.d/init-db.sh

# Garantit les fins de ligne Unix (LF) et les droits d'exécution même depuis Windows
RUN sed -i 's/\r$//' /docker-entrypoint-initdb.d/init-db.sh \
    && chmod +x /docker-entrypoint-initdb.d/init-db.sh

EXPOSE 3306

CMD ["--character-set-server=utf8mb4", "--collation-server=utf8mb4_unicode_ci"]
