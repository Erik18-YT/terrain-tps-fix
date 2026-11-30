# Terrain TPS Fix (Fabric 1.21.11)

Compilar:  ./gradlew build   -> build/libs/terraintpsfix-1.0.0.jar
(Necesitas Java 21 y generar el wrapper con `gradle wrapper` si no lo tienes,
o crear el proyecto desde el template de https://fabricmc.net/develop/template y copiar src/.)

Las versiones de gradle.properties ya estan verificadas (Mojang mappings, sin Yarn).

## Compilar sin instalar nada (GitHub Actions)
1. Crea un repo en github.com y sube TODA esta carpeta (incluida .github).
2. Pestaña Actions -> espera a que termine "build" (o dale Run workflow).
3. Entra a la ejecucion -> Artifacts -> descarga terraintpsfix-jar (dentro esta el .jar).
Si falla, abre el log y copiame el error.
