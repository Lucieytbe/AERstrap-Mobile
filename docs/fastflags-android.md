# FastFlags Roblox Android — état vérifié pour AERstrap Mobile

Date de recherche : 2026-12-31. Cible : Samsung Galaxy A21s, Android 12, sans root, via Shizuku.

## 1. Vérité centrale

- Le 2025-09-29, Roblox a activé une **allowlist** pour la configuration locale du client Player via `ClientAppSettings.json`. Tout flag hors liste est **silencieusement ignoré**, sans erreur. Studio n'est pas concerné.
- La liste publiée compte **18 flags**. Elle est livrée au client sous forme signée par canal (`DFStringAllowedPublicFlags`) et peut changer sans préavis. AERstrap doit donc la relire à chaque lancement depuis la source clientsettings du canal Android, la mettre en cache avec date, et marquer tout flag absent comme « ignoré par Roblox », jamais comme actif.
- Écrire le fichier ne prouve rien : seul un test avant/après en jeu, un flag à la fois, prouve un effet.
- Sur Android, le fichier doit se trouver dans le dossier privé de Roblox (`/data/data/com.roblox.client/.../ClientSettings/ClientAppSettings.json`, chemin exact à confirmer sur l'appareil). Une app normale ne peut pas y écrire : Shizuku (ADB sans root) ou root requis. Les chemins publics type `Android/data/...` ne sont pas honorés par les clients récents (2.650+ selon Chipstrap).
- Contourner l'allowlist (injection mémoire, patch binaire) = risque de sanction Hyperion/Byfron. AERstrap ne le fera pas.

## 2. Les 18 flags allowlistés (liste publiée 2025-09-29)

### Géométrie / LOD
| Flag | Type | Effet attendu | Android |
|---|---|---|---|
| `DFIntCSGLevelOfDetailSwitchingDistance` | int | Distance de bascule LOD CSG | plausible, à tester |
| `DFIntCSGLevelOfDetailSwitchingDistanceL12` | int | LOD niveau 1→2 | plausible, à tester |
| `DFIntCSGLevelOfDetailSwitchingDistanceL23` | int | LOD niveau 2→3 | plausible, à tester |
| `DFIntCSGLevelOfDetailSwitchingDistanceL34` | int | LOD niveau 3→4 | plausible, à tester |

### Rendu
| Flag | Type | Effet attendu | Android |
|---|---|---|---|
| `DFIntDebugFRMQualityLevelOverride` | int 1–21 | Force le niveau de qualité FRM (graphismes) | levier principal low-end |
| `DFFlagTextureQualityOverrideEnabled` | bool | Active le forçage qualité textures | à tester |
| `DFIntTextureQualityOverride` | int 0–3 | Niveau de texture forcé (0 = plus bas) | à tester |
| `FIntDebugForceMSAASamples` | int | Force l'anti-aliasing MSAA | rapports contradictoires, coût GPU |
| `FFlagDebugSkyGray` | bool | Ciel gris (coupe le rendu du ciel) | gain possible, visuel dégradé |
| `DFFlagDebugPauseVoxelizer` | bool | Gèle les mises à jour d'éclairage voxel | gain CPU possible, éclairage figé |
| `FIntFRMMaxGrassDistance` | int | Distance max de l'herbe | gain GPU/CPU |
| `FIntFRMMinGrassDistance` | int | Distance min de l'herbe | gain GPU/CPU |
| `FFlagDebugGraphicsPreferVulkan` | bool | Préfère Vulkan | Android : souvent déjà Vulkan par défaut |
| `FFlagDebugGraphicsPreferOpenGL` | bool | Préfère OpenGL | fallback si Vulkan buggé sur Mali |
| `FFlagDebugGraphicsPreferD3D11` | bool | Direct3D 11 | **Windows uniquement, inutile Android** |
| `DFFlagDisableDPIScale` | bool | Désactive le scaling DPI | **Windows uniquement** |
| `FFlagHandleAltEnterFullscreenManually` | bool | Alt+Entrée plein écran | **Windows uniquement** |

### Interface
| Flag | Type | Effet attendu | Android |
|---|---|---|---|
| `FIntGrassMovementReducedMotionFactor` | int | Réduit le mouvement de l'herbe | mineur |

Donc sur Android : **15 flags potentiellement utiles, 3 morts** (D3D11, DPI, Alt+Entrée).

## 3. Flags populaires désormais bloqués / obsolètes

Ne jamais les présenter comme fonctionnels dans AERstrap ; les afficher en « historique, ignoré » si importés.

| Flag | Ancien usage | Statut |
|---|---|---|
| `DFIntTaskSchedulerTargetFps` | Cap FPS 120/240/9999 | Hors allowlist, ignoré |
| `FFlagTaskSchedulerLimitTargetFpsTo2402` | Débrider au-delà de 240 | Hors allowlist |
| `FFlagGameBasicSettingsFramerateCap5` | Menu FPS dans les réglages | Hors allowlist |
| `FIntRenderShadowIntensity` | Ombres à 0 | Hors allowlist |
| `FFlagDisablePostFx` | Couper post-processing | Hors allowlist |
| `FFlagNewLightAttenuation` | Ancien éclairage | Hors allowlist |
| `DFFlagDebugDisableTelemetryEphemeralCounter` | Couper télémétrie | Bloqué |
| `FFlagAdServiceEnabled` | Couper les pubs | Bloqué |
| `DFIntConnectionMTUSize` | Tuning réseau MTU | Bloqué (réseau) |
| `FFlagMovePrerender` | Threading rendu | Bloqué |
| `DFIntDebugDynamicRenderKiloPixels` | Résolution dynamique | Bloqué |
| `FFlagDebugDisableDRS` | Couper résolution dynamique Android | Hors allowlist (demandé par la communauté) |
| Flags noclip / fake-lag / billboard / interpolation visualizer | Abusifs | Exclus d'AERstrap, risque sanction |

Conséquence directe : les anciens presets du pack initial (`120fps` avec TargetFps, ombres, PostFx, NewLightAttenuation) sont **majoritairement inertes**. À remplacer par les presets §5.

## 4. FPS sur mobile : ce qui est vrai

- Aucun flag allowlisté ne change le cap FPS. Le débridage FPS par FastFlag est mort sur Player depuis l'allowlist.
- Le réglage officiel « Maximum Frame Rate » (60/120/144/240) est un réglage **desktop** (Windows, 2024-05-30). Sur mobile, les rapports 2026 convergent : client ciblant **60 FPS max**, même sur écran 90/120 Hz. Certaines sources parlent d'un menu Frame Rate mobile 30/60/(90/120 flagships) : **contradictoire, non vérifié sur A21s**.
- Galaxy A21s : écran 60 Hz. Même un cap à 120 ne servirait à rien visuellement. Objectif honnête AERstrap sur cet appareil : **tenir 60 FPS stables** en baissant la charge (FRM, textures, herbe, LOD, ciel gris, voxelizer), pas « débloquer 120 ».
- Leviers officiels complémentaires : Graphics Mode Manuel niveau 1–3 en jeu, Game Booster Samsung (profil performance, pas d'économie), batterie sans restriction pour Roblox, téléphone frais, Wi-Fi stable.
- Toute app promettant 120/240 FPS Roblox Android sans root en 2026 : placebo ou arnaque, sauf preuve mesurée sur l'appareil.

## 5. Presets AERstrap corrigés (allowlist uniquement)

Valeurs de départ à valider par test A/B sur l'A21s, un preset à la fois.

### Stable 60 (défaut recommandé A21s)
```json
{
  "DFIntDebugFRMQualityLevelOverride": 2,
  "DFFlagTextureQualityOverrideEnabled": true,
  "DFIntTextureQualityOverride": 1,
  "FIntFRMMaxGrassDistance": 24,
  "FIntFRMMinGrassDistance": 0,
  "FIntDebugForceMSAASamples": 1
}
```

### Ultra low-end (max fluidité, visuel dégradé)
```json
{
  "DFIntDebugFRMQualityLevelOverride": 1,
  "DFFlagTextureQualityOverrideEnabled": true,
  "DFIntTextureQualityOverride": 0,
  "FIntFRMMaxGrassDistance": 0,
  "FIntFRMMinGrassDistance": 0,
  "FFlagDebugSkyGray": true,
  "DFFlagDebugPauseVoxelizer": true,
  "FIntDebugForceMSAASamples": 1
}
```

### Équilibré qualité
```json
{
  "DFIntDebugFRMQualityLevelOverride": 5,
  "DFFlagTextureQualityOverrideEnabled": true,
  "DFIntTextureQualityOverride": 2,
  "FIntFRMMaxGrassDistance": 64,
  "FIntFRMMinGrassDistance": 8
}
```

### Backend graphique (test séparé, jamais combiné d'office)
```json
{ "FFlagDebugGraphicsPreferVulkan": true }
```
ou, si Vulkan pose problème sur le Mali de l'A21s :
```json
{ "FFlagDebugGraphicsPreferOpenGL": true }
```
Ne jamais mettre les deux à true. Tester crash, chauffe et fluidité avant de garder.

### LOD agressif (test séparé)
Réduire les distances LOD CSG baisse la charge géométrie au loin mais peut créer du pop-in. Valeurs exactes à calibrer sur l'appareil ; ne pas inventer de défaut « optimal » sans mesure.

## 6. Règles de validation pour AERstrap

1. **Allowlist dynamique** : récupérer la liste signée du canal Android, comparer chaque flag du profil, étiqueter : allowlisté / ignoré / inconnu. Hors-ligne : utiliser le cache daté et l'afficher.
2. **Types stricts** : booléens JSON vrais (`true/false`), entiers pour les `*Int*`. Les anciennes listes en chaînes `"True"` sont tolérées par certains éditeurs mais le format canonique est typé ; AERstrap normalise à l'import et signale la conversion.
3. **Application** : écrire via Shizuku dans le dossier privé Roblox, fermer Roblox avant, relancer après. Sauvegarder l'ancien fichier, bouton « restaurer » toujours visible.
4. **Preuve d'effet** : journal de test intégré (preset, version Roblox, jeu, FPS ressenti/mesuré, chauffe, crash oui/non). Sans ce journal rempli, l'UI dit « non vérifié sur cet appareil ».
5. **Détection de changement Roblox** : stocker versionCode de Roblox à chaque application ; si elle change, marquer les presets « à retester » et relire l'allowlist.
6. **Import/export** : JSON plat uniquement, rejet des objets imbriqués, limite de taille, rapport d'import listant les flags ignorés (anciens presets Bloxstrap/Masterstrap inclus).
7. **Aucun flag abusif**, aucun contournement d'allowlist, avertissement conditions Roblox à la première application.

## 7. Incertitudes restantes (à lever sur l'appareil)

- Chemin exact honoré par le client Android actuel et persistance après mise à jour Roblox.
- Effet réel de chaque flag allowlisté sur A21s (FRM, textures, herbe, ciel gris, voxelizer, MSAA, Vulkan vs OpenGL sur Mali-G52).
- Existence d'un menu Frame Rate mobile sur la build A21s.
- Valeurs LOD par défaut et plages sûres.
- Contenu exact et actuel de l'allowlist du canal Android (peut différer de la liste desktop publiée).

## Sources

- Annonce Roblox DevForum 2025-09-29, allowlist Fast Flags (citée par toutes les sources ci-dessous).
- https://github.com/Anonymouscoderman/allowlist
- https://github.com/dyokism/sober-fastflags
- https://exopanda.com/guides/roblox-fastflags
- https://macmyths.com/allowlist-for-local-client-configuration-via-fast-flags-announcements-developer-forum/
- https://github.com/luohoa97/cordial/issues/446
- https://www.rbxfpsunlocker.org/guides/roblox-fps-unlocker-android/
- https://fpsunlocker.co/roblox-fps-mobile/
