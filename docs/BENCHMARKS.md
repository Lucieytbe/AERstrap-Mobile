# Benchmarks AERstrap Mobile

## Protocole (Run13, Samsung Galaxy A21s)

1. Ouvrir AERstrap Mobile, choisir un preset.
2. Appuyer sur « Benchmarks ».
3. Noter chaque ligne : itérations, ms total, µs/op.
4. Répéter 3 fois et garder la médiane.

Mesures : validate allowlist, filtered allowlist, toJson,
parse JSON, compareMaps. Échauffement de 10 itérations inclus.

Ces benchmarks mesurent le traitement local des FastFlags,
pas les FPS en jeu Roblox.
