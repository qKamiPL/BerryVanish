# BerryVanish 1.0.0

Plugin typu vanish dla **Paper 1.21.11**. To autorski plugin inspirowany typowymi funkcjami serwerow SMP; nie jest kopia prywatnego kodu BananSMP.

## Funkcje

- `/vanish` lub `/v` — wlacza/wylacza vanish graczowi.
- `/vanish on` i `/vanish off` — reczne wlaczanie/wylaczanie.
- `/vanish <nick>` — przelacza vanish innemu graczowi.
- `/vanish list` — pokazuje osobe/osoby na vanishu.
- `/vanish reload` — przeladowuje `config.yml`.
- Gracze bez `berryvanish.see` nie widza ukrytej osoby ani na swiecie, ani na liscie TAB.
- Osoby z `berryvanish.see` nadal widza administratora na vanishu.
- Nowi gracze dolaczajacy do serwera rowniez nie widza osob na vanishu.
- Uprawnienie `berryvanish.join` pozwala administratorowi automatycznie dolaczac na vanishu bez komunikatu wejscia.
- Ciche wyjscie z serwera, blokowanie podnoszenia/wyrzucania itemow, interakcji i zadawania obrazen (ustawienia mozna zmienic w configu).
- Wiadomosci i ustawienia sa konfigurowalne.

## Uprawnienia

| Uprawnienie | Domyslnie | Opis |
|---|---|---|
| `berryvanish.use` | OP | Uzywanie vanish na sobie |
| `berryvanish.see` | OP | Widzenie osob na vanishu i `/vanish list` |
| `berryvanish.others` | OP | Przelaczanie vanish innym graczom |
| `berryvanish.reload` | OP | `/vanish reload` |
| `berryvanish.join` | false | Automatyczny vanish po dolaczeniu |

## Budowanie pliku JAR

Projekt buduje sie automatycznie przez GitHub Actions. Po dodaniu projektu do repozytorium GitHub otworz zakladke **Actions**, wybierz workflow **Build BerryVanish**, a po udanym buildzie pobierz artifact `BerryVanish-1.0.0`.

Gotowy plik znajdziesz lokalnie w `target/BerryVanish-1.0.0.jar`.

## Instalacja

1. Wylacz serwer Paper 1.21.11.
2. Wgraj `BerryVanish-1.0.0.jar` do folderu `plugins`.
3. Uruchom serwer.
4. Edytuj `plugins/BerryVanish/config.yml` wedlug potrzeb.

Nie wrzucaj ZIP-a projektu do folderu `plugins` — serwer potrzebuje pliku JAR.
