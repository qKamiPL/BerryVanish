# BerryVanish 1.4.2

Plugin typu vanish dla **Paper 1.21.11**. To autorski plugin inspirowany typowymi funkcjami serwerów SMP; nie jest kopią prywatnego kodu BananSMP.

## Funkcje

- `/vanish` lub `/v` — włącza/wyłącza vanish graczowi.
- `/vanish on` i `/vanish off` — ręczne włączanie/wyłączanie.
- `/vanish gui` — otwiera menu ustawień.
- Podczas aktywnego vanisha na action barze wyświetla się komunikat `JESTEŚ NIEWIDOCZNY`; po wyłączeniu vanisha komunikat znika.
- GUI pozwala niezależnie włączać/wyłączać podnoszenie i wyrzucanie przedmiotów, niszczenie i stawianie bloków oraz bicie innych graczy podczas vanish.
- Każdy administrator ma własne ustawienia GUI przypisane do jego UUID: jeden może blokować podnoszenie, kopanie, stawianie, wyrzucanie lub bicie graczy, a inny może mieć inne opcje. Zmiany działają natychmiast tylko dla niego i nie zapisują się do `config.yml`.
- Początkowe wartości są wczytywane z `config.yml`; `/vanish reload` ponownie wczytuje te wartości.
- `/vanish <nick>` — przełącza vanish innemu graczowi.
- `/vanish list` — pokazuje osoby na vanishu.
- `/vanish reload` — przeładowuje `config.yml`.
- Gracze bez `berryvanish.see` nie widzą ukrytej osoby ani na świecie, ani na liście TAB.
- Osoby z `berryvanish.see` nadal widzą administratora na vanishu.
- Nowi gracze dołączający do serwera również nie widzą osób na vanishu.
- Uprawnienie `berryvanish.join` pozwala na automatyczny vanish po wejściu tylko wtedy, gdy `settings.auto-vanish-on-join: true` jest ustawione w configu. Domyślnie opcja jest wyłączona, więc każdy dołącza normalnie.
- Ciche wyjście z serwera, blokowanie wyrzucania itemów, interakcji i zadawania obrażeń (ustawienia można zmienić w configu).
- Action bar można wyłączyć przez `settings.actionbar-enabled: false`, zmienić tekst w `messages.actionbar-vanished` i częstotliwość w `settings.actionbar-interval-ticks`.
- Wiadomości i ustawienia są konfigurowalne.

## Uprawnienia

| Uprawnienie | Domyślnie | Opis |
|---|---|---|
| `berryvanish.use` | OP | Używanie vanish na sobie |
| `berryvanish.see` | OP | Widzenie osób na vanishu i `/vanish list` |
| `berryvanish.others` | OP | Przełączanie vanish innym graczom |
| `berryvanish.gui` | OP | Otwieranie i edytowanie ustawień w GUI |
| `berryvanish.reload` | OP | `/vanish reload` |
| `berryvanish.join` | false | Automatyczny vanish po dołączeniu |

## Budowanie pliku JAR

Projekt buduje się automatycznie przez GitHub Actions. Po udanym buildzie pobierz artifact `BerryVanish-1.4.2` z zakładki **Actions**.

Gotowy plik znajdziesz lokalnie w `target/BerryVanish-1.4.2.jar`.

## Instalacja

1. Wyłącz serwer Paper 1.21.11.
2. Wgraj `BerryVanish-1.4.2.jar` do folderu `plugins`.
3. Uruchom serwer.
4. Użyj `/vanish gui`, aby otworzyć ustawienia.

Nie wrzucaj ZIP-a projektu do folderu `plugins` — serwer potrzebuje pliku JAR.
