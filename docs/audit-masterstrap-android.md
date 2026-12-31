# Audit Masterstrap et autres Android — AERstrap Mobile

Date : 2026-12-31
Périmètre : Masterstrap, RbxFPS, FastStrap, Chipstrap, Chevstrap.
Méthode : README et pages officielles GitHub/site lus le 2026-12-31, analyse tierce Stringers, listes allowlist communautaires. Aucun APK installé, aucun test sur Galaxy A21s dans cet audit. Distinction stricte : **annoncé** ≠ **vérifié**.

## Verdict en une phrase

Sur Android sans root, la seule voie propre et reproductible est **Shizuku (shell ADB) écrivant `ClientAppSettings.json` dans le dossier privé de Roblox avant lancement**, et seuls les flags de l'**allowlist Roblox (~18 flags, depuis le 2025-09-29)** ont un effet sur le client officiel. Tout le reste — FPS 120/240/illimité, shaders temps réel, flags « OP » — exige soit un **APK Roblox modifié**, soit **Magisk/Zygisk (root)**, soit un **executor Lua** : trois voies qu'AERstrap ne doit pas reproduire (risque compte, ToS, sécurité).

## 1. Le mur technique commun à tous

1. **Sandbox Android** : une app ne peut pas écrire dans `/data/data/com.roblox.client/` d'une autre app sans privilège (shell via Shizuku/ADB, ou root).
2. **Roblox 2.650+** ne lit plus `ClientAppSettings.json` placé hors de son dossier privé (Chipstrap FAQ). L'ancien contournement par espace virtuel/clonage (Chevstrap) est mort avec ça.
3. **Allowlist du 2025-09-29** : le client Player ne honore localement qu'environ 18 flags (`DFStringAllowedPublicFlags`). Le reste est silencieusement ignoré. `DFIntTaskSchedulerTargetFps` et `FFlagTaskSchedulerLimitTargetFpsTo2402` n'en font **pas** partie : le déblocage FPS par fichier est mort sur le client officiel.
4. **Shizuku ≠ root** : Shizuku donne un shell ADB (uid 2000). Il peut écrire des fichiers via shell, force-stop, lancer des apps, changer certains réglages système. Il ne peut **pas** injecter du code natif dans le processus Roblox, ni contourner l'allowlist, ni modifier la mémoire.

Conséquence : écrire le fichier ≠ effet. Un outil honnête doit afficher trois états par flag : écrit / allowlisté / effet non vérifiable sans test en jeu.

## 2. Masterstrap — architecture en couches

### Ce que montre le dépôt public
- Dépôt `Masterstrap/Masterstrap` : **aucun code source applicatif**, seulement README, images, LICENSE (licence « Other », badge propriétaire). 841 stars, 51 commits, 7 releases au 2026-12-31. « Open source » est donc un argument marketing : seule l'interface serait ouverte selon l'analyse Stringers, le cœur d'injection ne l'est pas.
- README annonce : Windows, Linux, Android, iOS, macOS ; presets par jeu (Rivals, Blox Fruits, Blade Ball…), Shader temps réel, FastFlag Manager/Settings, Mods visuels, Optimizer, Macro, Console « Live FastFlag injection », licence payante, Shop intégré.

### Play vs injection — le point central
- **Version Google Play** (`com.masterstrap.app`, « FFlag Manager & Boost Game », sans mention Roblox) : éditeur JSON, presets, import/export, lancement, pubs, achats intégrés. Elle **ne peut pas modifier le Roblox officiel** : sandbox + allowlist. C'est un configurateur et une vitrine.
- **Hors store** (masterstrap.org/download, page lue le 2026-12-31) : deux apps séparées — Masterstrap APK (éditeur) et **« Roblox Support FastFlag APK » = un Roblox modifié** qui lit le profil Masterstrap. Plus : injection Zygisk pour root, scripts Lua pour executors, IPA sideload, et même les executors MasterCutor/Delta promus sur la même page.
- Citation rapportée du code frontend : « Native injection needs Magisk Zygisk or an integrated Roblox build; Shizuku can assist launch and force-stop only. » Donc chez Masterstrap, **Shizuku ne sert qu'à lancer/force-stop**, pas à appliquer les flags.
- Modèle économique : clés payantes par « couverture de flags » (50 % gratuit avec pubs, 75 %, 100 %), paiements hors Play. Les avis Play signalent pubs longues, crashes, échecs d'injection, fonctions pleines derrière clé payante.

### Presets
Presets par jeu et pages SEO par jeu : bonne idée UX, à reprendre comme **organisation**, pas comme contenu. Les valeurs de flags des presets ne sont pas publiques/vérifiables ; une grande partie est forcément hors allowlist, donc sans effet sur client officiel, effet seulement dans leur build modifié.

### Limites et risques
- Build Roblox modifié + executors = violation ToS, risque de ban, risque malware (téléchargement via raccourcisseur avec pubs).
- Aucune preuve publique reproductible des FPS annoncés (120/144/240/illimité) sur client officiel.
- Licence non libre : ne rien copier.

**À reprendre pour AERstrap** : presets par usage, éditeur JSON propre, filtrage blacklist/allowlist visible, sauvegarde/restauration en un tap, diagnostics. **À rejeter** : APK modifié, Zygisk, Lua/executors, macros de jeu, clés payantes, pubs, promesses FPS.

## 3. RbxFPS — le minimal honnête

- `HomuHomu833/RbxFPS`, MIT, créé 2026-10-19, 85 stars, 18 commits, 3 releases. App Android Gradle/Kotlin.
- Fonction unique : écrire l'override FPS dans `ClientAppSettings.json` via **Shizuku ou root** (root écrit aussi dans les données Roblox), force-close Roblox pour relecture, Status, Remove (réversion), « Mark Roblox as game » pour Samsung Game Booster.
- Flags utilisés : `FFlagGameBasicSettingsFramerateCap`, `DFIntTaskSchedulerTargetFps` — **hors allowlist**, donc effet probable nul sur client actuel ; le README le reconnaît honnêtement (« Roblox only honours FFlags on its own allowlist… may stop working »).
- Valeur pour AERstrap : modèle d'honnêteté et de réversibilité (status/remove), astuce Game Booster Samsung pertinente pour le A21s. Licence MIT : réimplémentation libre, attribution si copie.

## 4. FastStrap — éditeur Shizuku jeune

- `chardxDev/FastStrap`, MIT, créé 2026-10-18, 27 stars, 4 commits, 27 releases (cadence suspecte : releases automatiques probables).
- Annoncé : éditeur FFlags, presets, import/export JSON, intégration Shizuku, vérification compatibilité appareil.
- Non vérifié : aucun détail technique dans le README sur le chemin d'écriture, l'allowlist, ni la réversion. À traiter comme **annoncé, non prouvé**.
- Valeur : confirme la demande pour un éditeur Shizuku propre ; rien à copier sans lecture du code.

## 5. Chipstrap — la référence architecture Android

- Fork de Chevstrap abandonné, réécriture **Kotlin + Jetpack Compose**, MIT, Android 8+, Roblox global et VNG, package custom.
- **Multi-stratégie d'injection** choisie au runtime : Shizuku (recommandé, sans root), Root, espace virtuel (Parallel Space/DualSpace, peu fiable), profil local (export seulement). Écrit `ClientAppSettings.json` dans le dossier privé Roblox à chaque lancement, résout le dossier via `pm path` donc survit aux mises à jour.
- Fonctions : 6 presets (Ultra FPS, Balanced, Battery Saver, High Quality, Low-End, Competitive uncapped), import/export JSON compatible Bloxstrap, backups/restore, édition par flag, optimisations (cache, wakelock anti-Doze, DNS 1.1.1.1, trim mémoire…), infos serveur, activity tracker, rejoin.
- Structure de code documentée : `fflags/presets`, `fflags/repository`, `fflags/strategies`, `roblox/`, `optimization/`, `service/`, UI Compose Material 3. C'est le meilleur modèle d'architecture à réimplémenter proprement.
- Limites : les presets « Ultra FPS/uncapped » contiennent forcément des flags hors allowlist (effet non garanti), optimisations agressives (kill background, governor CPU root) à ne pas reprendre telles quelles, aucune détection allowlist documentée.

## 6. Chevstrap — mort, instructif

- Premier port Android (2025), launcher Roblox/VNG, exigeait une app virtuelle de clonage. README final : « FFLAGS DISABLED BY ROBLOX ITSELF. DISCONTINUED ».
- Leçon : toute voie reposant sur un contournement fragile (clonage, fichier externe) meurt au prochain patch Roblox. AERstrap doit dégrader proprement : si l'écriture échoue ou si le flag est hors allowlist, le dire, ne pas simuler un succès.

## 7. Matrice comparative Android

| Fonction | Masterstrap Play | Masterstrap hors store | RbxFPS | FastStrap | Chipstrap | Chevstrap |
|---|---|---|---|---|---|---|
| Éditeur JSON/flags | Oui | Oui | Non (FPS seul) | Annoncé | Oui | Oui (mort) |
| Presets | Par jeu | Par jeu | Non | Annoncé | 6 usages | Oui |
| Import/export | Oui | Oui | Non | Annoncé | Oui Bloxstrap | Partiel |
| Écriture dossier privé via Shizuku | Non (launch/force-stop) | Non | Oui | Annoncé | Oui | Non |
| Root/Zygisk | Non | Oui | Option root | Non dit | Option root | Détection |
| APK Roblox modifié | Non | **Oui** | Non | Non | Non | Non |
| Effet sur client officiel | Config seule | Via build modifié | Allowlist seulement | Non vérifié | Allowlist seulement | Aucun (mort) |
| Détection allowlist | Blacklist annoncée | — | Avertissement | Non | Non documentée | Non |
| Réversion/status | Restore annoncé | — | Oui | Non dit | Backup/restore | — |
| Licence | Propriétaire | Propriétaire | MIT | MIT | MIT | Open source |
| Monétisation | Pubs + clés | Clés hors store | Aucune | Aucune | Aucune | Aucune |

## 8. Allowlist connue (à revérifier à chaque version Roblox)

Source communautaire `Anonymouscoderman/allowlist`, cohérente avec les guides 2026. Environ 18 flags :

- Géométrie : `DFIntCSGLevelOfDetailSwitchingDistance` (+ L12/L23/L34)
- Rendu : `DFFlagTextureQualityOverrideEnabled`, `DFIntTextureQualityOverride`, `FIntDebugForceMSAASamples`, `FFlagDebugSkyGray`, `DFFlagDebugPauseVoxelizer`, `DFIntDebugFRMQualityLevelOverride`, `FIntFRMMaxGrassDistance`, `FIntFRMMinGrassDistance`, `FFlagDebugGraphicsPreferVulkan`, `FFlagDebugGraphicsPreferOpenGL`
- Windows seulement, inutiles Android : `FFlagHandleAltEnterFullscreenManually`, `DFFlagDisableDPIScale`, `FFlagDebugGraphicsPreferD3D11`
- UI : `FIntGrassMovementReducedMotionFactor`

Donc les leviers réels sans root sur A21s : qualité textures, MSAA, ciel gris, voxelizer, niveau FRM, distance d'herbe, LOD CSG, backend Vulkan/OpenGL. **Pas** les ombres, **pas** PostFx, **pas** le cap FPS : les anciens presets « booster » sont en grande partie inertes sur client officiel.

## 9. Cible Galaxy A21s / Android 12

- Écran 60 Hz, Exynos 850, Mali-G52, 720×1600 : un preset 120 FPS n'a **aucun effet visible** (dalle 60 Hz) et chauffe pour rien. Objectif réel : 60 FPS stable, moins de saccades, thermique tenue.
- Android 12 : Shizuku par débogage sans fil possible (Android 11+), mais le service Shizuku meurt au redémarrage sans root : l'app doit détecter « Shizuku arrêté » et guider le redémarrage, jamais échouer en silence.
- Samsung Game Booster : reprendre l'astuce RbxFPS (catégorie jeu) et guider le réglage Max FPS / pas d'économie pendant le jeu, c'est un levier réel sans flag.
- Vulkan sur Mali-G52 : à tester prudemment, peut crasher ; OpenGL en repli. Ne jamais forcer sans bouton retour.

## 10. Recommandations d'implémentation AERstrap

1. **Stratégie unique propre** : Shizuku shell → écrire `ClientAppSettings.json` dans le dossier privé Roblox (résolu dynamiquement), backup avant, force-stop, lancement, journal de chaque étape. Root en option secondaire seulement si déjà présent, jamais requis.
2. **Allowlist embarquée versionnée** : chaque flag affiché avec statut allowlisté / hors allowlist (inerte probable) / Windows seulement. Refuser de promettre un effet hors allowlist.
3. **Presets honnêtes A21s** : Stable 60 (textures basses, MSAA 1, FRM bas, herbe courte, ciel gris), Équilibré, Qualité. Pas de preset 120/240 sur dalle 60 Hz ; sur écran 90/120 Hz, afficher « cible demandée, effet dépend de Roblox ».
4. **Éditeur JSON avancé** : validation, types, diff avant/après, import/export compatible Bloxstrap/Chipstrap, profils nommés, historique et restauration.
5. **Diagnostics** : état Shizuku, version Roblox détectée, chemin résolu, fichier écrit relu et hashé, derniers logs exportables. Détection de changement de version Roblox → re-vérification allowlist.
6. **Jamais** : APK modifié, injection native, mémoire, Lua, macros, contournement allowlist, promesse anti-ban. Avertissement ToS clair dans l'app.
7. **Tests** : unitaires sur parsing/validation/allowlist/presets ; test d'écriture simulé ; le seul test d'effet réel est en jeu sur l'appareil, à documenter comme tel.

## Sources

- https://github.com/Masterstrap/Masterstrap
- https://masterstrap.org/download/
- https://stringers.io/en/apps/play_com.masterstrap.app.html
- https://github.com/HomuHomu833/RbxFPS
- https://github.com/chardxDev/FastStrap
- https://github.com/thestrongestoftomorrow/chipstrap/blob/HEAD/README.md
- https://github.com/dfbro/Chevstrap
- https://github.com/Anonymouscoderman/allowlist
- https://github.com/dyokism/sober-fastflags
