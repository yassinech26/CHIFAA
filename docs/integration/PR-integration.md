Les modules E3 utilisaient une identité staff et un schéma séparés de ceux d'E1/E2.
Cette intégration les raccorde au backend commun et à l'application Java/XML :
annuaire public et cache Room, administration de l'annuaire, connexion staff,
accès B2/B3 selon le rôle, statistiques et journal d'audit. Bibliothèque et
Compagnon utilisent la connexion OTP E1 ; les jetons patient et staff restent séparés.

## Changements

- Fusion de `feature/directory` (`1341d88`) avec le travail E1/E2 de la PR #6
  (`642966b`), en conservant les services communs M4/M5/B2/B3.
- Sessions staff opaques de 30 minutes, bcrypt, MFA TOTP avec anti-rejeu,
  révocation et contrôles serveur des rôles ; accueil Android adapté au rôle.
- Annuaire M6/B4 intégré : recherche, filtres, cache par serveur, édition et
  vérification ; une modification invalide la vérification précédente.
- Nouvelle migration V004 sur une **base d'intégration neuve**. Les sept
  migrations E1/E2 déjà publiées restent inchangées ; V1/V2 E3 sont archivées
  hors de la chaîne Flyway active.
- Conservation testée de la copie E3 dans un schéma d'archive distinct, sans
  attribuer de correspondances, consentements ni validations cliniques fictifs.
- Corrections Android : accès M4/M5 via E1 sans collage de jeton, déconnexion
  staff envoyée avec le jeton capturé, protection contre les réponses 401 tardives.
- Recette reproductible HTTPS, annotation séparant les tests à serveur réel,
  retour explicite de la fiche dans le scénario de notation.

## Validation

- Backend : **98 tests réussis**, zéro échec/erreur/test ignoré.
- Android autonome : **37 tests réussis**, zéro échec/erreur/test ignoré,
  rapports XML vérifiés ; compilations debug, APK de test et Java release réussies.
- HTTPS sur émulateur : **6 scénarios réussis** (staff/annuaire, écran OTP,
  deux comptes et consentements, expiration/reconnexion, retrait santé, B2).
  Le retrait santé bloque M5 en 403 et laisse M4 accessible ; les comptes restent isolés.
- Archive E3 : **7 contrôles réussis** sous PostgreSQL 18.3, conservation des
  tables/séquences/historiques et validation Flyway de la cible après restauration.
- JVM Android : un test réussi, un test externe optionnel ignoré ; les vrais
  parcours HTTPS sont exécutés par leurs lanceurs dédiés.

Le bilan final de recette est documenté dans
[rapport de recette](https://github.com/yassinech26/CHIFAA/blob/codex/integration-e1-e2-e3/docs/integration/validation-integration.md), avec les commandes,
les environnements et la distinction entre les tests exécutés et les limites.

## Points à valider avant la migration finale et la mise en service

- E3 : confirmer les cibles des **27 identifiants**, les métadonnées cliniques,
  les canaux et relations de messages, AT-022/action `Exercice` et les historiques
  absents. Aucune ligne de l'archive n'a été promue dans les tables actives.
- Encadrant : fournir AT-022, AT-044, AT-007, AT-073 et confirmer AT-032.
  Les catalogues de laboratoire/provisoires restent explicitement signalés.
- Équipe : valider le déploiement sur une nouvelle base, le rôle applicatif,
  les secrets, TLS et le provisionnement MFA hors dépôt. Ne pas lancer cette
  chaîne sur une base E3/E2 existante sans plan dédié.
- E1/E2 : cette PR vers `develop` **inclut la PR #6**, encore ouverte.
  Coordonner leur ordre de fusion pour éviter une intégration concurrente.
  Aucun changement supplémentaire du contrat OTP E1 n'est requis par les
  parcours validés ; la livraison SMS réelle n'est pas testée ici.
- Docker Compose, PostgreSQL 17.12, appareil physique et charge multi-instance
  ne sont pas validés dans cette recette. Les jeux et questionnaires absents
  restent hors du périmètre demandé.

Guide : [intégration E1/E2/E3](https://github.com/yassinech26/CHIFAA/blob/codex/integration-e1-e2-e3/docs/integration/e1-e2-e3.md). Contrats :
[OpenAPI staff/annuaire](https://github.com/yassinech26/CHIFAA/blob/codex/integration-e1-e2-e3/backend/docs/openapi-staff-directory.yaml) et
[index des API](https://github.com/yassinech26/CHIFAA/blob/codex/integration-e1-e2-e3/docs/api/openapi.yaml). Aucun dump, jeton ou secret privé n'est inclus.
