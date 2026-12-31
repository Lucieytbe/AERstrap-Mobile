# Audit Voidstrap et Froststrap pour AERstrap Mobile

Date : 2026-12-31. Sources publiques seulement. Aucun code copié. Fonction annoncée ≠ fonction vérifiée sur Android.

## Résumé exécutif
Voidstrap et Froststrap sont des forks Windows C#/WPF de Bloxstrap/Fishstrap. Même moteur : écrire `ClientSettings/ClientAppSettings.json` avant lancement, copier des mods fichiers, Discord RPC. Aucun des deux n'est une app Android. Leur valeur pour AERstrap Mobile : UX presets/profils/éditeur, avertissements allowlist, import/export JSON, nettoyage flags invalides. Leur limite commune décisive : depuis le 2025-09-29, Roblox Player n'honore localement qu'une allowlist courte (~18 flags initiaux) ; le reste est ignoré, FPS inclus. Sur Android, écrire dans le dossier privé Roblox exige Shizuku/root ; sans cela, profil local seulement.

## Voidstrap
- Origine : fork Bloxstrap, propriétaires KloBraticc/midaskira selon sources publiques, dépôt github.com/voidstrap/Voidstrap, MIT rapporté.
- Architecture : C# bootstrapper hérité, `FastFlagManager : JsonManager<Dictionary<string,object>>`, `FileLocation = ClientSettings/ClientAppSettings.json`, dictionnaire `PresetFlags` clé lisible → nom FFlag, catégories Rendering/Geometry/Network/UI/System/Telemetry. UI WPF MVVM, pages FastFlags/Mods/Integrations/Appearance/Hub/AI Chat.
- FastFlags : 100+ presets rapportés, DeepWiki parle 450+ flags configurables, éditeur recherche, indicateurs preset, Copy Better JSON, Find FFlags via JSON communautaire GitHub, previews avant/après et undo/redo rapportés en 2.0, allowlist lue depuis Roblox rapportée en 2.0.
- Presets : bibliothèque intégrée, profils, optimisation par matériel via `GetSystemInfo` kernel32 nombre de processeurs pour flags parallèles. Windows uniquement.
- Autres : multi-instance rapporté, channel switcher production/zlive, mods curseurs/sons/fonts/skyboxes copiés dans dossier installation, Discord RPC, thèmes, Hub mods/presets, AI chat beta.
- Limites : jeune, releases rapides/chaotiques, installer non signé rapporté, domaines sosies voidstrap.org/.net/.pro suspects, presets vieillissent vite, pas plus rapide que Bloxstrap à flags égaux.

## Froststrap
- Origine : fork Bloxstrap/Fishstrap, Meddsam/RealMeddsam, dépôt github.com/Meddsam/Froststrap, créé 2025-05-10 selon GitHub indexé.
- Architecture : même squelette C# bootstrapper, même écriture ClientAppSettings.json, même dossier mods. UI plus d'onglets, thèmes gradients.
- FastFlags : profils, presets nombreux (584 rapportés par comparatif tiers, non vérifié ici), recherche, listes intégrées, Public Flag Lists, Find Flag, colonne Preset, Clean List suppression flags invalides/défaut et mise à jour obsolètes, undo/redo Ctrl+Z/Y, avertissements flags risqués/ban, sélecteur de valeurs. Ancienne version retirait warnings/validation éditeur : à ne pas reproduire.
- Autres : import réglages Bloxstrap/Fishstrap, blocage mises à jour Roblox/channel, server selector ping rapporté, personnalisation.
- Limites : fork de fork, correctifs amont plus lents, cadence plus lente, froststrap.com signalé non officiel par le projet, presets massifs = beaucoup de flags morts hors allowlist.

## Matrice
| Fonction | Voidstrap | Froststrap | Android/Shizuku |
|---|---|---|---|
| Écriture ClientAppSettings.json | Oui Windows | Oui Windows | Oui si Shizuku écrit dossier privé, sinon non |
| Presets/profils | Oui | Oui | Oui, réimplémenter |
| Éditeur JSON/recherche | Oui | Oui | Oui |
| Allowlist check | Rapporté 2.0 | Warnings/Clean | Oui, indispensable |
| Import/export | Oui JSON compatible | Oui import bootstrappers | Oui |
| Mods fichiers curseur/son/skybox | Oui dossier install | Oui | Non sans root/build intégré, dossier privé fermé |
| Multi-instance | Rapporté | Non clair | Non, Android sandbox |
| Discord RPC | Oui | Hérité probable | Partiel, pas priorité |
| Channel switcher/block update | Oui | Oui | Non, Play Store gère |
| AI chat/Hub | Oui beta | Public lists | Optionnel, risque contenu |
| FPS unlock flag | Historique, hors allowlist | Historique | Non garanti, ne pas promettre |

## Allowlist initiale rapportée
Geometry : DFIntCSGLevelOfDetailSwitchingDistance, L12, L23, L34. Rendering : FFlagHandleAltEnterFullscreenManually, DFFlagTextureQualityOverrideEnabled, DFIntTextureQualityOverride, FIntDebugForceMSAASamples, DFFlagDisableDPIScale, FFlagDebugGraphicsPreferD3D11, FFlagDebugSkyGray, DFFlagDebugPauseVoxelizer, DFIntDebugFRMQualityLevelOverride, FIntFRMMaxGrassDistance, FIntFRMMinGrassDistance, FFlagDebugGraphicsPreferVulkan, FFlagDebugGraphicsPreferOpenGL. UI : FIntGrassMovementReducedMotionFactor. Liste évolutive, à revérifier à chaque version Roblox. D3D11/AltEnter/DPI sont Windows, inutiles Android. Pertinents Android potentiels : Vulkan/OpenGL, texture quality, MSAA, voxelizer, FRM quality, grass distance, CSG LOD, sky gray.

## Recommandations AERstrap Mobile
1. Reprendre : profils, presets catégorisés, éditeur avec recherche, badge allowlist/inconnu/risqué, Clean List, undo/redo, import/export, previews textuelles, diagnostics.
2. Ne pas reprendre : suppression warnings, presets 500 flags morts, promesse FPS 120/240, mods fichiers, multi-instance, channel switcher.
3. Architecture Android : Kotlin/Compose, Shizuku API écriture atomique ClientAppSettings.json + backup/restauration, force-stop Roblox, lecture version Roblox, journal, presets limités allowlist + mode expert averti.
4. Test A21s Android 12 : vérifier Shizuku wireless debugging, écriture, relance, effet visible flag par flag, rollback.

## Sources
- https://deepwiki.com/voidstrap/Voidstrap/5.1.2-fastflag-configuration
- https://bloxstrap.com/bloxstrap-vs-voidstrap/
- https://fpsunlocker.co/voidstrap-review/
- https://github.com/Meddsam/Froststrap
- https://bloxstrap.com/bloxstrap-vs-froststrap/
- https://github.com/Anonymouscoderman/allowlist
- https://www.bloxstraphub.com/features/fast-flags
