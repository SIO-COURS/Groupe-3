#!/bin/bash
# Import des scripts SQL de app/Script bdd, dans l'ordre, en UTF-8 (sinon les accents sont cassés).
# Lancé automatiquement par MySQL au PREMIER démarrage du conteneur (volume vide).
set -e
importer() {
  echo "Import de $1"
  mysql --protocol=socket -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 < "/sql-sporteo/$1"
}
importer sporteo_mlr1.sql          # structure + jeu de test de l'équipe
importer jeu_test_mission1.sql     # comptes complémentaires (Mission 1)
importer compte_admin.sql          # compte admin root / root
importer code_vendeur.sql          # colonne du code demandé aux employés pour entrer dans l'espace vendeur
# Les codes eux-mêmes : fichier gardé sur le PC, jamais envoyé sur GitHub (.gitignore)
if [ -f /sql-sporteo/codes_vendeur.local.sql ]; then
  importer codes_vendeur.local.sql
fi
importer historique_ventes.sql     # 1 an de ventes pour les tableaux de bord (ne touche pas au stock)
# Facultatif : 35 produits de plus. Fausse les chiffres de la démo Mission 3 -> désactivé par défaut.
if [ "${DONNEES_ENRICHIES:-non}" = "oui" ]; then
  importer catalogue_enrichi.sql
fi
