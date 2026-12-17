# Règles R8 de la version publiée.
# L'application n'utilise ni réflexion ni sérialisation par réflexion : SQLite passe par
# l'API Android, les préférences et les signets par SharedPreferences et org.json (fournis
# par Android). Les règles par défaut d'AGP et des bibliothèques AndroidX suffisent.
# Les noms de classes sont conservés dans les traces d'erreur grâce au fichier de
# correspondance (mapping.txt), à garder avec chaque version envoyée à Google Play.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
