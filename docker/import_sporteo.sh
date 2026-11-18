#!/bin/bash
# Import des scripts SQL de app/Script bdd, dans l'ordre, en UTF-8.
# (Sans --default-character-set, les accents sont cassés : RandonnÃ©e.)
set -e
for f in /sql-sporteo/sporteo_mlr1.sql /sql-sporteo/jeu_test_mission1.sql /sql-sporteo/catalogue_enrichi_et_admin.sql; do
  echo "Import de $f"
  mysql --protocol=socket -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 < "$f"
done
