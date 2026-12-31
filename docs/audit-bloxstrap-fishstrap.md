# Audit technique Bloxstrap et Fishstrap pour AERstrap Mobile

Date : 2026-12-31. Sources publiques uniquement, aucun code copié. Réimplémentation propre exigée.

## Licences
- Bloxstrap : MIT, dépôt bloxstraplabs/bloxstrap, C#, Windows, .NET 6 Desktop, WPF.
- Fishstrap : MIT, fork de Bloxstrap/Corestrap, dépôt fishstrap/fishstrap, LICENSE + LICENSE.Bloxstrap, Windows 10+.
- MIT permet réutilisation avec conservation copyright et licence, mais AERstrap ne copie pas le code : idées et architecture seulement.

## Bloxstrap
- Remplace le bootstrapper Roblox Windows : intercepte liens Roblox, télécharge/maintient sa copie du client, lance Player/Studio, canaux, arguments -version/-channel/-force.
- Architecture : managers JSON séparés (settings, FastFlags, mods), UI WPF par pages (Integrations, Bootstrapper, Modifications, FastFlags, Appearance), activity watcher logs pour Discord RPC, server location, game history.
- Mods : remplacement fichiers locaux curseur, son mort, police, écran chargement. Windows uniquement, dossier client accessible.
- FastFlags historique : FastFlagManager dictionnaire clé/valeur string, presets Rendering.* mappés vers vrais flags, éditeur JSON import/export, profils. Écrit ClientAppSettings.json avant lancement.
- Rupture 2025-09-29 : Roblox allowlist locale, 18 flags publiés, hors liste ignorés. Bloxstrap v2.10.0 retire éditeur Player et multi-instance ; v2.11.2 éditeur Studio avec avertissement allowlist. README : plus de développement actif.
- Presets historiques FPS, Vulkan, ombres, PostFx : majoritairement hors allowlist, donc morts côté Player. DFIntTaskSchedulerTargetFps retiré, FPS passe par GlobalBasicSettings.

## Fishstrap
- Fork actif, même base C#/WPF/Windows. Différences : éditeur FastFlags non caché mais limité allowlist Player, Studio non limité, Global Basic Settings editor (frame rate cap, qualité), infos serveur détaillées via API RoValra, invites Discord propres, cache cleaner, channel switcher, support Studio, multi-instance réputé propre selon comparatifs tiers non vérifiés ici.
- FastFlagManager hérité : presets dictionnaire, RenderingModes, MSAAModes, valeurs string, suppression par null, profils JSON.
- Limite identique : écrit un fichier, ne peut pas forcer un flag rejeté par Roblox.

## Allowlist 18 flags publiée 2025-09-29
Géométrie : DFIntCSGLevelOfDetailSwitchingDistance, L12, L23, L34.
Rendu : FFlagHandleAltEnterFullscreenManually, DFFlagTextureQualityOverrideEnabled, DFIntTextureQualityOverride, FIntDebugForceMSAASamples, DFFlagDisableDPIScale, FFlagDebugGraphicsPreferD3D11, FFlagDebugSkyGray, DFFlagDebugPauseVoxelizer, DFIntDebugFRMQualityLevelOverride, FIntFRMMaxGrassDistance, FIntFRMMinGrassDistance, FFlagDebugGraphicsPreferVulkan, FFlagDebugGraphicsPreferOpenGL.
UI : FIntGrassMovementReducedMotionFactor.
Roblox peut changer sans préavis, liste signée par canal. Studio hors allowlist.

## Windows vs Android transposable
Transposable Android/Shizuku :
- Gestionnaire profils JSON import/export, presets limités allowlist, éditeur avec validation type/plage, avertissement hors liste, sauvegarde/restauration, historique, diagnostics logs.
- Écriture ClientAppSettings.json dans dossier privé Roblox via Shizuku/ADB shell, force-stop avant relance, lecture retour pour vérification.
- GlobalBasicSettings frame rate si fichier accessible via Shizuku, à tester sur A21s Android 12, ne pas promettre 120 FPS écran 60 Hz.
- Détection version Roblox, changement allowlist par comparaison snapshot daté, cache cleaner prudent données externes seulement.
- UI moderne pages Presets, Éditeur, Profils, Diagnostics, Réglages.

Non transposable ou fictif Android :
- Remplacement bootstrapper Windows, protocole liens, téléchargement client, canaux desktop, Studio.
- Mods fichiers client curseur/police/son : APK scellé, dossier privé, signature, Play Integrity.
- Discord RPC desktop, multi-instance Windows, shaders injectés, mémoire process, FPS unlocker par hook.
- Flags D3D11, fullscreen Alt+Enter, DPI Windows : présents allowlist mais sans effet Android probable.
- Vulkan/OpenGL préférence : tester, pilote Mali A21s peut crasher, fallback obligatoire.

## Recommandations AERstrap
1. Base de données flags versionnée avec statut allowlisted, blocked, unknown, source, date vérification.
2. Presets honnêtes : Stable 60, Qualité basse textures/FRM/grass, Vulkan expérimental, jamais 120/240 promis sur A21s.
3. Validation avant écriture, diff avant/après, backup horodaté, rollback un tap.
4. Shizuku UserService ou shell commands limitées allowlist de chemins, aucun shell arbitraire exposé UI.
5. Tests unitaires JSON/validation/presets, tests instrumentés Shizuku mock, test manuel A21s documenté.
6. Avertissement conditions Roblox, aucun flag abusif noclip/fake lag/billboard.

## Sources
- https://github.com/fishstrap/fishstrap
- https://www.bloxstraphub.com/compare/bloxstrap-vs-fishstrap
- https://topblox.app/guides/is-bloxstrap-safe
- https://luczystrap.com/features/fastflags/allowlist/
- https://github.com/dyokism/sober-fastflags
