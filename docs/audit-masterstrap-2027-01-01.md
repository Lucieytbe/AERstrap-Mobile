# Audit Masterstrap (lecture seule) - 2027-01-01

Source : https://github.com/Masterstrap/Masterstrap (consulte sans modification).

## Constats verifies
- Depot public sans code source applicatif : README, LICENSE, .github, image, icone. Aucune fonction verifiable depuis le depot.
- Licence proprietaire : usage personnel non commercial ; copie, modification, redistribution, retro-ingenierie et usage commercial interdits sans autorisation ecrite. Aucune reutilisation dans AERstrap.
- Releases : binaires Windows (zip/exe, ex. v3.4.2), pas d APK Android. Fonctions annoncees non verifiables faute de source.
- Limites : ferme, Windows, confiance dans le binaire, pas de tests publics.

## Comparaison
- Plateforme : Masterstrap Windows binaire / AERstrap Android Kotlin APK.
- Source : absente chez Masterstrap / publique chez AERstrap.
- FastFlags : annonces non verifiables / presets, editeur JSON, allowlist, validation.
- Application : non verifiable / Shizuku UserService lecture-ecriture ClientAppSettings.
- Tests CI : aucun visible / tests unitaires + GitHub Actions APK.

## Lot 0.2.0 AERstrap
1. Preset Test Ciel Gris (1 flag) : FFlagDebugSkyGray=true seul.
2. Backup/restore ClientAppSettings : manuel + auto avant application et restauration, 10 max, verification par relecture.
3. Historique local borne (100), effacable, stockage prive.
4. Import/export profil JSON aerstrap-profile v1, hors allowlist refuse, JSON brut accepte.
5. UI sections numerotees.

## Limites restantes
- Roblox peut ignorer des flags hors allowlist serveur : le preset 1 flag sert a le mesurer.
- Ecriture reelle dependante de Shizuku actif/autorise, non testable en CI.
- APK debug non signe Play Store.
