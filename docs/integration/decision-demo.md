# Livraison sur base neuve — décision du 5 décembre 2026

Le propriétaire du projet autorise la fusion de la PR #7 dans `develop` avec
une base de démonstration neuve et fictive. L'import actif de l'ancien volume E3
est exclu de cette livraison. Il ne bloque donc plus la fusion du code intégré.

Le ZIP E3 reçu, son rapport et la sauvegarde d'archive restent privés et séparés
de la base active. Ne pas supprimer ces fichiers ni réutiliser les identités,
consentements ou approbations de cette archive comme données de démonstration.
Les 27 rapprochements ne seront nécessaires que si un import est demandé ensuite.

Le démarrage de la démonstration utilise les huit migrations de production sur
une base vide, le profil `demo-seed`, les comptes staff fictifs et le script
`database/demo.sql`, selon le guide `e1-e2-e3.md`. Les catalogues de laboratoire
doivent rester explicitement fictifs. Cette décision ne les rend pas officiels.

## Périmètre vérifiable

- E1 : inscription/connexion OTP, profil, consentements, bilans et demandes « Mes données ».
- E2 : bibliothèque M4, chat M5, validation/versionnement B2, suivi des alertes B3.
- E3 présent : annuaire M6, authentification staff B1, administration annuaire B4,
  statistiques et journal d'audit, avec rôles contrôlés au serveur.

La recette automatisée distingue les tests backend, les écrans instrumentés et
les parcours HTTPS réels. Les tests ne prouvent pas une absence universelle de
défauts. Le traitement administratif complet des demandes de suppression, les
jeux et questionnaires bonus absents ne sont pas livrés par cette intégration.
SMS réel, MFA provisionnée pour des utilisateurs réels, hébergement de production
et catalogues officiels restent des sujets distincts de la démonstration.

## Préparation reproductible d'une base privée

Après `mvn verify`, exécuter depuis la racine :

```powershell
python backend/tools/e3-archive/prepare_demo.py --state-dir 'C:/dossier-prive/nouvelle-demo' --pg-bin 'C:/Program Files/PostgreSQL/18/bin'
```

Le dossier doit être inexistant. Le script crée son propre cluster, applique les
huit migrations, ajoute trente organisations fictives et vérifie que les tables
d'utilisatrices et de messages sont vides. Il arrête ensuite PostgreSQL en gardant
la base sur disque. Il ne restaure pas l'archive E3.

`resultats.json` indique le port ; `private-environment.json` contient les secrets
locaux et doit rester privé. Pour utiliser cette base, démarrer son cluster avec
`pg_ctl -D <dossier>/postgres -o "-h 127.0.0.1 -p <port>" -l <dossier>/postgres.log start`,
charger ces variables dans le processus Spring Boot et configurer TLS selon le
guide. Le profil `demo-seed` crée alors les comptes fictifs. Les placeholders sont
`at044Source1..5=TEST_SOURCE_1..5` et `at022Type1..7=TEST_TRIGGER_1..7` ; conserver
exactement ces valeurs pour ce cluster. L'OTP de démonstration nécessite une
console interactive. La base préparée n'est pas un serveur applicatif hébergé.

La recette préalable à la fusion a révélé une fixture de migration utilisant la
date locale près de minuit. Elle utilise désormais la date UTC, comme la vue de
visibilité des fiches ; aucune migration de production n'a été modifiée.
