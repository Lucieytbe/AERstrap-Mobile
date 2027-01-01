# AERstrap Mobile
Application Android native Kotlin, sans root, Shizuku, gestion FastFlags Roblox.
Cible Samsung Galaxy A21s Android 12.
Fonctions code: presets 30/60/120, éditeur JSON, contrôle compatibilité indicatif, sauvegarde profil, export ClientAppSettings.json, détection/permission Shizuku.
Limite honnête: écriture dossier privé Roblox via UserService Shizuku AIDL à finaliser/tester sur appareil; Roblox allowlist peut ignorer des flags.
Build: Android Studio ou Gradle wrapper + JDK17 + Android SDK34. APK non publié tant que build non vérifié.

## Lot 0.2.0
- Preset Test Ciel Gris (1 flag) : FFlagDebugSkyGray=true seul.
- Sauvegarde/restauration ClientAppSettings (auto avant application et restauration, verification par relecture, 10 max).
- Historique local (100 entrees max, effacable).
- Import/export profil JSON aerstrap-profile v1 (hors allowlist refuse a l import).
- UI en sections numerotees. Audit : docs/audit-masterstrap-2027-01-01.md

## Lot 0.3.0 - Interface neon
- Refonte sombre neon : en-tete degrade, cartes sections, boutons presets lisibles, diagnostic colore, journal mono.
- Fonctions 0.2.0 inchangees.
