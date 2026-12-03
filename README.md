# mc-server

Kod własnej sieci Minecraft mchosting.pl: hub, tryby i wspólne konto gracza.

Plan i decyzje: [Plan serwera: hub, tryby i pluginy](https://claude.ai/artifact/SWphDg5njDh8RDNwj7Kach) oraz [analiza rynku](https://claude.ai/artifact/7DzuPaJwXSwADQswabQ3EM).

## Moduły

| Moduł | Co to jest |
|---|---|
| `core-api` | Wspólne typy i interfejsy (profil gracza, poziomy). Czysta Java, bez Paper. |
| `core` | Plugin `MchostingCore`: konto gracza dla całej sieci. Wgrywany na każdy serwer sieci. |
| `hub` | Plugin `MchostingHub`: wszystko, co dzieje się w hubie. Wymaga `MchostingCore`. |
| `minigry` | Plugin `MchostingMinigry`: kolejki, dobieranie graczy i mecze (na razie Spleef i TNT Run). Wymaga `MchostingCore`, działa na serwerze huba. |
| `lowy` | Plugin `MchostingLowy`: gra „Łowcy Okazów” (strzelanie do zwierząt, zagroda, sklep). Wymaga `MchostingCore`, działa na serwerze huba we własnym świecie `lowy`. |
| `maps/hub` | Mapa huba „Dolina”: dolina otoczona górami, generator i paczka danych ([opis](maps/hub/README.md)). |
| `maps/boxpvp` | Mapa BoxPvP „Serwerownia”: generator, paczka danych i koordynaty stref dla przyszłego pluginu ([opis](maps/boxpvp/README.md)). |

Więcej: [docs/architektura.md](docs/architektura.md).  
Lista komend i uprawnień: [docs/komendy.md](docs/komendy.md).

## Jak zbudować

Potrzebna Java 25.

```
./gradlew build
```

Gotowe pluginy są w `core/build/libs/`, `hub/build/libs/`, `minigry/build/libs/` i `lowy/build/libs/`. GitHub buduje je też przy każdym pull requeście (zakładka Actions, plik „pluginy”).

Lokalny serwer testowy z hubem: `./gradlew :hub:runServer`, z hubem i minigrami: `./gradlew :minigry:runServer`.

## Serwer testowy

Prywatny serwer do naszych testów: ProjektMinecraft na mchosting.pl (`projektminecraft.mchosting.pl`). Niczego z niego nie publikujemy.

Workflow „Wgraj na serwer testowy” (zakładka Actions → Run workflow, można wybrać gałąź) buduje `MchostingCore`, `MchostingHub`, `MchostingMinigry` i `MchostingLowy`, wgrywa je do `plugins/` serwera testowego, restartuje go i sprawdza w konsoli, czy pluginy się włączyły. Potrzebny sekret `TEST_SERVER_DEPLOY_KEY`: klucz do wgrywania z panelu admina (Admin → Serwery → ProjektMinecraft → „Klucz do wgrywania”). Klucz może tylko wgrywać pliki do `plugins/`, restartować ten jeden serwer i czytać jego konsolę.

## Jak ustawić minigry (dla obsługi)

1. `/minigryadmin swiat minigry` tworzy pusty świat na areny i przenosi Cię tam.
2. Zbuduj arenę (Spleef: podłoga ze śniegu, bloki `SNOW_BLOCK`; TNT Run: piętra z piasku lub żwiru, pod nimi może być TNT).
3. `/minigryadmin arena utworz spleef1 spleef` (albo `tntrun`).
4. `/minigryadmin arena spawn spleef1` w kilku miejscach startu, `rog1` i `rog2` w dwóch przeciwległych rogach areny, `wysokosc` pod areną (kto spadnie niżej, odpada).
5. `/minigryadmin arena wlacz spleef1`. `/minigryadmin arena lista` pokazuje, czego jeszcze brakuje.
6. W hubie: `/hubadmin brama spleef rog1` i `rog2` w rogach bramy w dzielnicy Minigry. Wejście w bramę lub kliknięcie gry w kompasie = kolejka.

Gracze: `/graj spleef`, `/graj tntrun`, `/opusc` (wyjście z kolejki albo z meczu).

## Łowcy Okazów (dla obsługi)

1. `/lowyadmin generuj` tworzy świat `lowy`, buduje mapę (podest, pola sześciu stref, strzelnica, 12 zagród) i przenosi Cię do gry. Mapę buduje się raz; po restarcie świat wczytuje się sam.
2. Gracze: `/lowy` (wejście do gry, w grze otwiera menu), `/lowy wyjdz` albo czerwone łóżko na pasku (powrót do huba).
3. Do testów (tylko op, zmienia własną grę): `/lowyadmin monety <ile>`, `/lowyadmin zasieg <ile>`, `/lowyadmin reset`.

Jak działa gra: [docs/lowcy-okazow.md](docs/lowcy-okazow.md).

## Zasady

Zasady pisania kodu są w [CLAUDE.md](CLAUDE.md). `./gradlew build` sprawdza formatowanie i testy, więc kod, który przechodzi build, spełnia podstawowe zasady.
