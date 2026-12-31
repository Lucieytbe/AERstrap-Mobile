# Audit Chevstrap et Chipstrap Android

Date : 2026-12-31. Sources : dépôts GitHub FrosSky/Chevstrap et TheStrongestOfTomorrow/Chipstrap lus en texte, README et structure du code. Aucun code tiers exécuté, aucun APK installé. Statuts : CONFIRMÉ = lu dans le code/README, NON VÉRIFIÉ = annoncé sans test sur appareil, CASSÉ/ABANDONNÉ = déclaré par le projet.

## 1. Chevstrap

### Architecture CONFIRMÉE
- Launcher Roblox et Roblox VN Android inspiré de Bloxstrap, Java/Kotlin, Gradle multi-modules : `app`, `common`, `gateway`.
- `app` : UI fragments XML, ViewModels, Bootstrapper, LaunchHandler, Installer, ConfigManager, JsonManager, Paths, ActivityWatcher, RobloxDiscordRPC.
- `common` : PrefsManager, FLKVManager, FileTool, EncryptionManager.
- `gateway` : DiscordWsManager, DiscordWsImplementation, présence Discord.
- Fonctions : config réseau, fidélité graphique, UI, historique serveurs, rejoin dernier serveur, localisation serveur via ipinfo.io, Discord Rich Presence.
- Exigence : Android 9+, Roblox installé, application virtuelle de confiance.

### Injection ClientAppSettings
- Méthode historique : écrire les flags dans les dossiers Roblox accessibles via Virtual Space, Roblox et Chevstrap dans le même espace isolé à répertoire partagé.
- Pas de Shizuku dans l'architecture lue. Pas d'écriture privilégiée dans `/data/data/com.roblox.client` sans root ni espace virtuel.
- Roblox 2.650+ ne lit plus ClientAppSettings.json hors dossier privé, scoped storage durci. README Chipstrap cite Chevstrap : FFLAGS DISABLED BY ROBLOX ITSELF. DISCONTINUED.
- Verdict : injection Chevstrap CASSÉE sur client actuel, projet ABANDONNÉ pour les flags. Rejoin déclaré broken, localisation serveur not working.

### Presets et limites
- Pas de bibliothèque de presets comparable à Chipstrap dans les sources lues, réglages graphiques/réseau/UI surtout.
- Virtual Space : risque confiance, l'app hôte peut accéder aux données des apps clonées, performance et compatibilité variables.
- Discord RPC annulé pour sécurité selon FAQ d'un fork, alors que gateway existe dans le code : fonction NON VÉRIFIÉE, incohérence à ne pas reproduire aveuglément.
- Sites tiers chevstrap.net, bloxstrap.dev/chevstrap : non officiels, promesses root/non-root et anti-cheat non prouvées, à ignorer.

## 2. Chipstrap

### Architecture CONFIRMÉE
- Fork/réécriture Chevstrap, 100 % Kotlin + Jetpack Compose, Material 3, Android 8.0 API 26+, build JDK 17, Android SDK 35, Kotlin 2.1, licence MIT.
- Layout : ChipstrapApp, MainActivity, core/Logger, data/AppPaths + SettingsStore DataStore, fflags/presets + repository JSON + strategies, optimization, roblox packages/launcher/cache, server info, activity tracker, foreground service, ui Compose.
- Écrans : Home, FFlags, Integrations, Optimizations, Server, About, ViewModels séparés.
- Packages : com.roblox.client, com.roblox.client.vnggames, package personnalisé.
- Fonctions : import/export JSON compatible Bloxstrap, backup/restore, ajout/édition/suppression par flag, serveur JobID/place/universe/ping, activité, rejoin, cache clear, wakelock anti-Doze, DNS 1.1.1.1, optimisations CPU/GPU/mémoire, certaines root seulement.

### Shizuku et injection CONFIRMÉS dans le code
- ShizukuManager : listeners binder/permission, pingBinder, checkSelfPermission, requestPermission, runShellCommand via IShizukuService.newProcess, uid shell 2000 ou root si Shizuku root.
- UI Integrations : polling statut toutes les 2 s, états NOT_INSTALLED, NOT_RUNNING, NO_PERMISSION, READY.
- Stratégies : Shizuku, Root, Virtual Space, Local Profile export seulement, résolution automatique.
- ShizukuInjectionStrategy : vérifie binder + permission, résout dossier Roblox vivant via pm path à chaque lancement, copie ClientAppSettings.json local dans dossier privé Roblox avant lancement, timeout 15 s, logs succès/échec.
- Aucune interaction directe avec le processus Roblox, pas d'injection mémoire. Écriture fichier avant lancement seulement.
- Survit aux mises à jour Roblox en théorie par résolution pm path à chaque lancement, NON VÉRIFIÉ sur Galaxy A21s Android 12.

### Presets lus dans FFlagPresets.kt
- 6 presets : Ultra FPS, Balanced, Battery Saver, High Quality, Low-End Device, Competitive uncapped.
- Socle alwaysOff ajouté à tous : Vulkan False, DisablePostFx True, AltEnter False, FutureIsBright False, FastGPULightCulling True, FIntTaskSchedulerTargetFps 60.
- Ultra FPS : cible 120, ombres 0, MSAA 0, textures 0, grass 0, bloom/depth off, dynamic sky off.
- Balanced : Vulkan True, MSAA 2, textures 2, cible 60. High Quality : Vulkan True, MSAA 4, textures 3, cible 60.
- Battery Saver : cible 30, tout bas. Low-End : cible 60, tout bas, streaming réduit. Competitive : FInt et DFInt cible 1000, tout bas.
- Défauts relevés : doublons de flags dans Ultra FPS et Battery Saver, contradictions preset + alwaysOff, ex Balanced/High Quality Vulkan True puis alwaysOff Vulkan False, Competitive 1000 puis alwaysOff 60 selon ordre de déduplication du repository. Efficacité réelle NON VÉRIFIÉE, allowlist Roblox septembre 2025 peut ignorer la plupart des flags, FIntTaskSchedulerTargetFps présenté comme contournement sans preuve.

## 3. Matrice

| Fonction | Chevstrap | Chipstrap | Android sans root | AERstrap |
|---|---|---|---|---|
| Éditeur flags | réglages, cassé | oui CRUD JSON | oui local | reprendre propre |
| Presets | non clair | 6 | oui | reprendre idées, corriger doublons/contradictions |
| Import/export | non vérifié | oui Bloxstrap JSON | oui | oui |
| Backup/restore | non vérifié | oui | oui | oui |
| Shizuku | absent | oui binder+shell | oui Android 11+ wireless | cœur AERstrap |
| Root | non requis virtuel | stratégie root | non | optionnel jamais requis |
| Virtual Space | requis | optionnel | risqué | éviter par défaut |
| Injection dossier privé | cassée 2.650+ | Shizuku avant lancement | possible si Shizuku actif | tester A21s |
| Discord RPC | code gateway, statut flou | absent, SDK instable | difficile | hors périmètre v1 |
| Serveur/rejoin | cassé/not working | annoncé | logs Roblox requis | v2 seulement si prouvé |
| Optimisations système | limitées | cache wakelock DNS CPU | partiel | seulement sûres et réversibles |
| Allowlist flags | non | non démontrée | Roblox décide | contrôle compatibilité obligatoire |

## 4. Limites communes et risques
- Roblox peut ignorer tout flag hors allowlist, verrouiller FPS côté serveur, changer chemins ou lecture du fichier à chaque mise à jour.
- Shizuku s'arrête au redémarrage, peut être tué par batterie Samsung, exige débogage sans fil ou ADB, permission à accorder.
- Écrire dans les données d'une autre app via shell peut violer les conditions Roblox, risque compte à annoncer, jamais promettre aucun ban.
- Flags anciens, doublons, valeurs hors plage, Vulkan instable selon GPU Mali du Galaxy A21s, cible 120/1000 irréaliste sur écran 60 Hz et Helio P35.
- Optimisations agressives kill background, governor CPU, DNS, trim mémoire : effets secondaires, à exclure ou rendre opt-in réversible.

## 5. Décisions pour AERstrap Mobile
1. Base Kotlin + Compose, modules data, fflags repository, strategies, shizuku, roblox, diagnostics, ui, comme Chipstrap mais réimplémentation propre, licence MIT respectée si reprise de code.
2. Stratégie unique v1 : Shizuku sans root, fallback local export seulement, pas de Virtual Space par défaut, root jamais requis.
3. Pipeline : profil JSON validé, déduplication dernière valeur gagne affichée, contrôle allowlist connu/inconnu/bloqué, backup avant écriture, résolution package et dossier à chaque lancement, écriture atomique, relecture hash, force-stop Roblox optionnel, lancement, journal.
4. Presets AERstrap : Stable 60, Low-End A21s, Battery 30, Quality, Expérimental 90/120 seulement si écran et allowlist le permettent, aucun 1000 FPS promis.
5. Diagnostics : Shizuku installé/actif/permis, Roblox version/package, chemin cible, dernier résultat, flags ignorés probables, restauration un tap.
6. Tests obligatoires Galaxy A21s Android 12 : Shizuku wireless, écriture, relecture, lancement, FPS mesuré, redémarrage, mise à jour Roblox, restauration. Sans ces tests, fonction = NON VÉRIFIÉE.

## Sources
- https://github.com/thestrongestoftomorrow/chipstrap/blob/HEAD/README.md
- https://github.com/FrosSky/Chevstrap/wiki/Introducing-Virtual-Space
- https://github.com/dfbro/Chevstrap
