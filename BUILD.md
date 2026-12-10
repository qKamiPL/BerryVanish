# Budowanie BerryVanish

Projekt jest budowany przez GitHub Actions z wykorzystaniem JDK 21 i Maven.

Workflow: `.github/workflows/build.yml`
Komenda budowania: `mvn --batch-mode clean package`
Oczekiwany plik: `target/BerryVanish-1.4.0.jar`

Po udanym przebiegu Actions udostepnia artefakt ZIP o nazwie `BerryVanish-1.4.0`.
