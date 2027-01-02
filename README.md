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
| `legendy` | [Legendy](docs/legendy.md), wyprawy solo lub w duecie, kolekcja bohaterów i trzy krainy. Wymaga Core i Hub. |
| `znajomi` | Plugin `MchostingZnajomi`: znajomi (zaproszenia, lista z tym, gdzie kto gra, dołączanie do znajomego). Wymaga `MchostingCore`, działa na serwerze huba. |
| `rangi` | Plugin `MchostingRangi`: rangi graczy (Właściciel, Admin, Moderator i inne) na czacie, nad głową i w Tab, `/ranga`. Działa sam, bez innych pluginów. |
| `uwagi` | Plugin `MchostingUwagi`: `/pomysl`, zapis czatu na tydzień i wieczorna lista tego, co mówią gracze. Wymaga `MchostingCore`. [Jak działa](docs/uwagi.md). |

Więcej: [docs/architektura.md](docs/architektura.md).  
Lista komend i uprawnień: [docs/komendy.md](docs/komendy.md).

## Jak zbudować

Potrzebna Java 25.

```
./gradlew build
```

Gotowe pluginy są w `core/build/libs/`, `hub/build/libs/`, `minigry/build/libs/`, `lowy/build/libs/`, `znajomi/build/libs/` i `rangi/build/libs/`. GitHub buduje je też przy każdym pull requeście (zakładka Actions, plik „pluginy”).

Lokalny serwer testowy z hubem: `./gradlew :hub:runServer`, z hubem i minigrami: `./gradlew :minigry:runServer`.

## Serwer testowy i serwer graczy

Są dwa serwery na mchosting.pl i oba są prywatne: niczego z nich nie publikujemy.

- **Serwer graczy** (ProjektMinecraft): na nim się gra.
- **Serwer testowy** (kopia do testów): ma te same światy, pluginy i postęp graczy co serwer graczy, ale wchodzi na niego tylko obsługa. Robi się go i odświeża w panelu: Admin → Serwery → ProjektMinecraft → „Kopia do testów”. Nie ma klucza do mcoinów, więc zakupy ze strony na niego nie trafiają. Mcoiny do prób daje `/konto <gracz> mcoin <ile>`.

Każda zmiana idzie najpierw na serwer testowy, a dopiero po sprawdzeniu w grze na serwer graczy. Robi to workflow „Wgraj na serwer” (`deploy-test.yml`): buduje pluginy i paczkę, wgrywa je, restartuje serwer i sprawdza w konsoli, czy pluginy się włączyły.

| `serwer` | Co wgrywa |
|---|---|
| `testowy` (domyślnie) | wybraną gałąź |
| `gracze` | tylko wersję, która już dobrze uruchomiła się na testowym: ostatnio wgraną albo podaną w polu `wersja` |

`konsola` pokazuje konsolę wybranego serwera i nic nie zmienia. Repozytorium jest publiczne, więc z konsoli serwera graczy widać tylko start i błędy. `reset` to pełny reset wszystkich trybów na wybranym serwerze: [docs/pelny-reset.md](docs/pelny-reset.md).

- Gdy na testowy wgrywa kilka osób, przy `gracze` podaj `wersja`, czyli numer tej wersji, którą ktoś naprawdę sprawdził w grze.
- Powrót serwera graczy do starszej wersji: zrób gałąź z tej wersji i uruchom z niej wgrywanie na `gracze` z jej numerem w polu `wersja`. Plugin dodany później zostaje w `plugins/`, trzeba go usunąć w panelu.
- Po „Odśwież kopię” na testowym są pluginy z serwera graczy. Zmiany do sprawdzenia trzeba tam wgrać jeszcze raz.
- Miesięczny wyścig w Łowcach na kopii też ogłosi zwycięzcę. Liczy się tylko ten z serwera graczy.

Klucze do wgrywania robi się w panelu, na stronie każdego serwera („Klucz do wgrywania”), i zapisuje w sekretach repozytorium: `KLUCZ_SERWER_TESTOWY` i `KLUCZ_SERWER_GRACZY`. Klucz może tylko wgrywać pliki do `plugins/`, restartować ten jeden serwer i czytać jego konsolę. Dopóki tych dwóch sekretów nie ma, wszystko działa po staremu: jeden serwer z kluczem `TEST_SERVER_DEPLOY_KEY`, a `gracze` jest zablokowane. Starego sekretu nie usuwaj także później: po nim workflow poznaje, że ktoś wkleił klucze na odwrót.

## Jak ustawić minigry (dla obsługi)

1. `/minigryadmin swiat minigry` tworzy pusty świat na areny i przenosi Cię tam.
2. Zbuduj arenę (Spleef: podłoga ze śniegu, bloki `SNOW_BLOCK`; TNT Run: piętra z piasku lub żwiru, pod nimi może być TNT).
3. `/minigryadmin arena utworz spleef1 spleef` (albo `tntrun`).
4. `/minigryadmin arena spawn spleef1` w kilku miejscach startu, `rog1` i `rog2` w dwóch przeciwległych rogach areny, `wysokosc` pod areną (kto spadnie niżej, odpada).
5. `/minigryadmin arena wlacz spleef1`. `/minigryadmin arena lista` pokazuje, czego jeszcze brakuje.
6. W hubie: `/hubadmin brama spleef rog1` i `rog2` w rogach bramy w dzielnicy Minigry. Wejście w bramę lub kliknięcie gry w kompasie = kolejka.

Gracze: `/graj spleef`, `/graj tntrun`, `/opusc` (wyjście z kolejki albo z meczu).

## Znajomi

- `/znajomi` (albo przedmiot „Znajomi” w hotbarze huba): menu z głowami znajomych. Przy każdym widać, gdzie jest (Lobby, „W kolejce: Spleef”, „Gra: TNT Run”, „Parkour: …”, „Łowcy Okazów” albo kiedy był online). Lewy klik dołącza do znajomego, prawy usuwa (z potwierdzeniem).
- Dodawanie: przycisk „Dodaj znajomego” w menu (lista graczy online), `/znajomi dodaj <nick>` albo kucnięcie i kliknięcie gracza w lobby. Zaproszenie ważne 5 minut, w czacie są przyciski [Akceptuj] [Odrzuć].
- Pozostałe komendy: `/znajomi akceptuj|odrzuc|usun|dolacz <nick>`, `/znajomi lista`. Limit: 100 znajomych.
- Dołączyć można z lobby: do znajomego w lobby (teleport obok), w kolejce albo meczu minigry (ta sama kolejka, czyli następny mecz razem), na parkourze (ta sama trasa) i w Łowcach Okazów (obok niego).
- Zapis: `plugins/MchostingZnajomi/znajomi.txt` (zwykły tekst).
- Tryb, który chce pokazywać znajomym, gdzie są gracze, rejestruje `ActivitySource` z `core-api`.

## Rangi

- Rangi od najwyższej: Właściciel (złoty, korona), Admin (czerwony, tarcza), Moderator (niebieski, miecz), Opiekun (zielony, krzyżyk; dawniej Pomocnik), Architekt (pomarańczowy, młotek; dawniej Budowniczy), Twórca (różowy, trójkąt „play”), OG (fioletowy ze złotą gwiazdą, dla graczy od samego początku), Przyjaciel (błękitny, serce; dawniej Zasłużony), Gracz (szary, bez plakietki). Plakietki rysuje `resourcepack/rank_badges.py`, kolejność taka sama jak w `Rank.java`.
- Ranga jest widoczna na czacie, nad głową i na liście graczy (Tab, posortowana od najwyższej rangi).
- `/ranga`: Twoja ranga i lista rang. `/ranga <gracz>`: ranga gracza. `/ranga <gracz> <ranga>`: nadanie (`gracz` zdejmuje rangę). `/ranga lista`: wszyscy z rangami. Gracz musi choć raz wejść na serwer.
- Kto może nadawać: konsola, operatorzy i Właściciel wszystkie rangi; Admin tylko rangi niższe niż Admin i tylko graczom poniżej Admina.
- Uprawnienia: Właściciel i Admin mają komendy Minecrafta do prowadzenia serwera (`/gamemode`, `/tp`, `/kick`, `/ban`, `/pardon`, `/banlist`, `/time`, `/weather`, `/give`, `/clear`, `/effect`) oraz `/konto`, `/hubadmin`, `/lowyadmin`, `/minigryadmin` i budowanie w hubie. Właściciel, Admin i Architekt mają też pełny WorldEdit i WorldGuard (`worldedit.*`, `worldguard.*`, z omijaniem ochrony regionów). Architekt ma budowanie w hubie, `/lowyadmin` i `/minigryadmin`. `/fly` (latanie) mają Właściciel, Admin, Moderator, Opiekun i Architekt. Pozostałe rangi to tylko wyróżnienie.
- Zapis: `plugins/MchostingRangi/rangi.txt` (zwykły tekst).
- Czat pilnuje sam siebie (`ChatGuard`): nowy gracz pisze dopiero po minucie w grze, to samo zdanie od wielu graczy naraz przechodzi najwyżej dwa razy, świeże konta nie wysyłają linków, a przekleństwa zamieniają się w gwiazdki. `/czat` (Właściciel, Admin, Moderator, konsola): `wylacz` i `wlacz`, `wyczysc`, `boty` (wyrzuca na godzinę świeże konta, które pisały naraz to samo albo mają nicki z serii, np. bot1, bot2).
- Rangi nie dają przewagi w grach. Jeśli dojdą rangi kupowane (VIP), mogą dawać tylko wygląd.

## Łowcy Okazów (dla obsługi)

1. `/lowyadmin generuj` tworzy świat `lowy`, buduje mapę (podest, tunel z 16 strefami, 12 zagród z własnymi strzelnicami) i przenosi Cię do gry. Mapę buduje się raz; po restarcie świat wczytuje się sam.
2. Gracze: `/lowy` (wejście do gry, w grze otwiera menu), `/lowy wyjdz` albo czerwone łóżko na pasku (powrót do huba).
3. Do testów (tylko op, zmienia własną grę): `/lowyadmin monety <ile>`, `/lowyadmin zasieg <ile>`, `/lowyadmin reset`.

Jak działa gra: [docs/lowcy-okazow.md](docs/lowcy-okazow.md).

## Zasady

Zasady pisania kodu są w [CLAUDE.md](CLAUDE.md). `./gradlew build` sprawdza formatowanie i testy, więc kod, który przechodzi build, spełnia podstawowe zasady.
