# GenCash Reborn 4.0.0 — Paper 1.21.11

Nowy projekt źródłowy oparty na przesłanym GenCash 2.0.5 JAR oraz starterze Paper 1.21.11.
Java 21. Budowanie przez GitHub Actions lub lokalnie przez `mvn clean package`.

## Funkcje zaimplementowane w tej paczce
- Nowe GUI `/portfel` (54 sloty): saldo, bank, sklep, nagroda dzienna, topka.
- Bank: wpłata i wypłata po 100 vPLN.
- Sklep: zakup motyk 3x3, 5x5 i 7x7 za vPLN.
- Ekonomia zapisywana w `plugins/GenCash/players.yml`.
- `/kasa [gracz]`, `/przelej <gracz> <kwota>`.
- `/podloz <1-64>`: stawia szklane bloki pod graczem; admin ma darmowy dostęp.
- `/setspawn`, `/spawn`.
- `/gencash setkasa <gracz> <kwota>`, `/gencash dodaj <gracz> <kwota>`, `/gencash reload`.
- Permission nodes dla Helper, JrMod, Mod, Admin i HeadAdmin; grupy/prefixy można skonfigurować w LuckPerms.
- GitHub Actions buduje JAR dla Paper 1.21.11 / Java 21.

## Instalacja
1. Wgraj folder projektu do repozytorium GitHub.
2. Upewnij się, że plik workflow znajduje się w `.github/workflows/build.yml`.
3. Otwórz zakładkę Actions i uruchom `GenCash Reborn - Build`.
4. Pobierz artifact `GenCash-Reborn-Paper-1.21.11`.
5. Wgraj JAR do `plugins/` na serwerze Paper 1.21.11 i uruchom serwer.

## Ważne — uczciwy zakres
To jest przebudowany, działający zakres bazowy, a nie kompletna gotowa mapa/klon GOLDHC.
W tej paczce NIE ma jeszcze wygenerowanego świata/spawnu, wysp, pełnych farm i odrostów,
generatorów, własnych skinów NPC, systemu kar, pełnego systemu rang z GUI, ani wszystkich
mechanik ze starego JAR-a. Te elementy wymagają osobnych modułów i testów na serwerze.
Nie nadpisuj starego pluginu na produkcyjnym serwerze bez kopii zapasowej `plugins/GenCash/`
i testu na kopii serwera.

## Uwaga techniczna
Źródłowy JAR 2.0.5 nie zawiera kodu Java, więc nie da się bezpiecznie zachować i przenieść
wszystkich jego wewnętrznych mechanik przez zwykłą edycję. Ten projekt jest nową bazą,
a nie dekompilacją starego pluginu. Build nie został tutaj uruchomiony ani przetestowany
na serwerze; GitHub Actions powinien wykonać kompilację i zgłosić ewentualne błędy.
