# Recette de l'intégration E1/E2/E3

Nouvelle vérification préalable à fusion le 5 décembre 2026 : les 98 tests
backend et les 37 tests Android autonomes réussissent. La fixture de migration
B2 utilise désormais UTC, afin de rester correcte autour de minuit local.
Une base persistante de démonstration neuve a été créée et contrôlée : huit
migrations, trente organisations fictives, zéro utilisatrice et zéro message
avant le premier démarrage du profil `demo-seed`. Aucun import E3.
Voir [la décision de livraison sur base neuve](decision-demo.md).

Recette locale des 3 et 4 décembre 2026, finalisation HTTPS le 4 décembre.
Branche `codex/integration-e1-e2-e3`, basée sur la PR #6 (`642966b`) et la branche
E3 `feature/directory` (`1341d88`). Toutes les identités et données de recette
sont fictives. Aucun serveur partagé ni base originale n'a été modifié.

## Backend

`mvn -B -ntp verify` : **98 tests réussis, zéro échec, erreur ou test ignoré**.
Résultats contrôlés dans les XML Surefire, pas seulement dans le code retour Maven.
Les bases sont éphémères (PostgreSQL embarqué 14.15).

Les tests couvrent OTP et consentements E1, fiches et conversations M4/M5,
versions et validation B2, alertes B3, annuaire public/admin, séparation des
sessions patient/staff, rôles, révocation, MFA et anti-rejeu, et audit.
`StaffIntegrationTest` emploie uniquement les migrations de production.
Les sept migrations historiques E1/E2 et les deux fichiers historiques E3
ont été comparés à leurs parents Git et sont conservés.

## HTTPS sur l'émulateur

Émulateur `Medium_Phone_API_37.0`, Android 17/API 37, ADB autorisé.
Spring Boot réel, PostgreSQL éphémère, Retrofit/OkHttp réels, TLS avec certificat
temporaire limité à localhost et redirection ADB. Le transport ne désactive pas
la vérification du certificat ni du nom d'hôte.

**Six tests instrumentés réussis**, chacun vérifié dans sa sortie
`INSTRUMENTATION_STATUS_CODE: 0` et `OK (1 test)` :

| Cas | Résultat observé |
| --- | --- |
| Connexion staff et annuaire | Connexion par formulaire, navigation B4, création/vérification par le vrai Retrofit B4, rafraîchissement et détail public, téléphone fictif désactivé, déconnexion puis 401, écritures d'audit présentes |
| Écran OTP E1 → M4/M5 | Saisie téléphone et vrai code temporaire, profil, Guide Alpha visible, création d'une conversation, retrait santé par le vrai Retrofit E1, message de refus M5 puis bibliothèque encore accessible |
| Deux comptes, état initial | A accède à M4/M5 ; B sans accord santé accède à M4 mais M5 renvoie 403 ; le cache d'A n'est pas lisible par B |
| Expiration et reconnexion | Après avance de 31 minutes, ancien jeton refusé ; reconnexion OTP par API, nouveaux jetons et mêmes UUID ; conversations et caches isolés, accès croisé refusé en 404 |
| Retrait santé | Liste, création, historique, envoi et notation M5 refusés en 403 ; écran vidé et saisie désactivée ; liste, détail et cache M4 accessibles ; B reste fonctionnel |
| Validation clinique B2 | Édition Android, décision clinique et conservation des versions sur le serveur HTTPS |

La vérification SQL du parcours à deux comptes confirme deux sessions, deux
messages pour A, quatre pour B et aucune modification de la note d'A après retrait.
Le retrait ultérieur de `Service use` refuse M4/M5 en 401 pour A sans bloquer B.
Le parcours B2 utilise un JWT staff de laboratoire ; le jeton opaque natif est
vérifié dans la recette staff et dans les tests backend des rôles B2/B3.

Commandes reproductibles, après Maven, depuis la racine :

```text
python backend/tools/integration-ui/run.py <adb.exe> emulator-5554 staff
python backend/tools/integration-ui/run.py <adb.exe> emulator-5554 e1
python backend/tools/integration-ui/run.py <adb.exe> emulator-5554 b2
```

`staff` construit les APK de recette ; les deux autres lanceurs les réutilisent.
Les sorties détaillées restent dans `backend/target/integration-ui/*.log`.
Les mots de passe, jetons, codes OTP et certificats privés ne sont pas publiés.
Les fixtures privées sont retirées de l'appareil après les tests et les serveurs
temporaires sont arrêtés.

## Suite Android autonome

`gradlew --offline :app:connectedDebugAndroidTest :app:testDebugUnitTest
:app:compileReleaseJavaWithJavac` : **37 tests instrumentés réussis**, zéro échec,
erreur ou test ignoré, confirmés dans `TEST-emulator-5554.xml`.
Compilation des APK debug et de test et du Java release réussie.
Les tests JVM comptent une réussite et un test externe optionnel ignoré :
`LivePatientApiTest` nécessite un serveur fourni séparément ; il ne constitue
pas une réussite de recette HTTPS.

Les quatre cas E1/B2 qui nécessitent une fixture HTTPS portent l'annotation
`RequiresLiveBackend`, exclue du lancement Gradle autonome avec `notAnnotation`,
et sont exécutés explicitement ci-dessus. Le filtre précédent par liste de classes
laissait encore B2 s'exécuter sans fixture. Cela corrige l'ancien
résultat trompeur « BUILD SUCCESSFUL » accompagné de quatre
`AssumptionViolatedException` dans le XML.

Le scénario de notation utilise maintenant le bouton de retour visible de la
fiche puis attend la liste du chat. Le retour système pouvait laisser le test
sur la fiche, dont le texte de source ressemble à celui de la carte dans le chat.
La vérification couvre toujours les notes 1 puis 5 après réouverture de l'historique.
L'attente des vues du chat observe l'activité reprise ayant le focus, sur le
thread principal, avant l'assertion Espresso finale. Elle ne recycle plus des
échecs d'assertion pour sonder les transitions d'écran. Après cette correction,
la suite complète est verte, pas seulement le test de notation isolé.

## Copie E3 reçue

Le script `backend/tools/e3-archive/verify_archive.py` a réussi **sept contrôles**
sur PostgreSQL **18.3**, avec arrêt et suppression de son cluster temporaire :

1. Empreintes identiques des dix tables après restauration dans `e3_archive`.
2. Conservation des deux séquences.
3. Aucune identité, consentement, approbation clinique ou conversation promu dans les tables actives.
4. Historiques Flyway source (deux migrations) et cible (huit migrations) indépendants.
5. Une seconde restauration refuse le schéma existant sans changer ses lignes.
6. `migrate` et `validate` de la cible restent valides après restauration de l'archive.
7. Le seed annuaire intégré est répétable ; le prochain code ne collisionne pas.

La copie conserve deux utilisatrices, trois staff, cinq fiches, une organisation,
deux sessions, douze messages, deux alertes et sept traces d'audit. Les rapports
détaillés et la sauvegarde restent privés sous `backend/target/e3-archive-final`.
SHA256 du SQL source contrôlé :
`4ae27b75864c7d9e0f033f2a1fd7da81247d3a70c1198bbf3fad4a980b7cffc9`.

## Points encore en attente

- **Migration active E3** : les 27 identifiants source n'ont toujours aucune cible
  confirmée. Valider les correspondances staff/fiches/utilisatrices, métadonnées
  cliniques, canal, `reply_to`, `reply_kind`, action `Exercice` et historiques
  manquants avant une promotion des lignes. L'archive conservée ne vaut pas
  migration finale des données dans les modules actifs.
- **Catalogues** : obtenir AT-022, AT-044, AT-007, AT-073 et confirmer AT-032.
  Les valeurs de laboratoire/provisoires ne constituent pas un catalogue officiel.
- **Déploiement** : nouvelle base d'intégration nécessaire ; ne pas exécuter V004
  sur une ancienne base E3/E2 sans plan dédié. Fournir TLS et secrets hors dépôt,
  provisionner la MFA réelle, séparer rôle applicatif et propriétaire d'archive.
- **Environnements** : Docker Compose et PostgreSQL 17.12 n'ont pas été rejoués
  dans cette recette ; 17.12 est la restauration déclarée par E3. Aucun test SMS
  réel, serveur de production, appareil physique ou charge multi-instance.
- **Coordination Git** : PR #6 est incluse dans cette branche et reste ouverte.
  Coordonner l'ordre de fusion avec E1/E2 ; PR #5 reste une répétition historique
  de migration. Les modules bonus absents restent hors périmètre.
