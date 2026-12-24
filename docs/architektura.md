# Architektura

## Jak wygląda sieć

```
gracz → ochrona DDoS → Velocity (proxy) → Hub (Paper, menu gier i gry)
serwery klientów mchosting.pl ⇄ hub przez /transfer (plugin mchosting-link)
```

Każdy serwer Paper ma `MchostingCore` (konto gracza) i pluginy gier, które na nim działają (`MchostingHub`, `MchostingMinigry`, `MchostingLowy` itd.).

## Moduły i zależności

```
core-api  ←  core (implementacja, rejestruje usługi)
   ↑
  hub, minigry, lowy, znajomi, ... (tylko przez interfejsy z core-api)
```

- `core-api`: rekordy i interfejsy (`PlayerProfile`, `ProfileService`, `LevelCurve`, `StatKey`/`Stats`, `DailyReward`, `MatchRewards`). Bez zależności od Paper, w pełni testowany.
- `core`: implementacje usług. Klasy `core-api` są wbudowane w jar `core`, więc inne pluginy dostają je w czasie działania przez `join-classpath`.
- `Figures` (`core-api`): ruchome postacie z paczki zasobów (sprzedawcy i aktorzy scenek), rysuje je `core`. Opis: [postacie.md](postacie.md).
- `SteadyGlide` (`core-api`): czysta logika płynnego lotu obiektów i kamer, używają jej Łowcy i Legendy.
- Pluginy gier: `compileOnly(project(":core-api"))` i zależność `MchostingCore` w `paper-plugin.yml`.

## Serwery klientów: /hub i /wroc (mchosting-link)

Plugin `link` (jar `mchosting-link`) panel wgrywa na serwery klientów, które mają włączone połączenie z hubem. Kompiluje się pod Java 21 i Paper 1.20.6 (konwencja `mcserver.client-plugin`), bo klienci mają różne wersje; nowsze serwery też go wczytają.

```
serwer klienta: /hub
  1. podpisuje bilet powrotu swoim kluczem Ed25519 (id serwera z panelu, nick, czas)
  2. zapisuje go w grze gracza jako cookie mchosting:return
  3. /transfer do huba
hub: gracz wchodzi
  4. czyta cookie (poza głównym wątkiem)
  5. pyta panel: GET <panel>/api/link/servers/<id> → nazwa, adres, port, klucz publiczny
  6. sprawdza podpis, nick (bez wielkości liter) i wiek biletu (do 6 h)
  7. daje drzwi „Wróć na <serwer>” i /wroc → /transfer na adres z panelu
```

Bezpieczeństwo:
- Adres powrotu nigdy nie pochodzi z cookie, tylko z panelu, i musi być w domenie z `link.allowed-domains` w hubie (domyślnie `mchosting.pl`, tam są adresy serwerów klientów, np. `ekipa.mchosting.pl`). Podrobione cookie nie wyśle nikogo na obcy serwer.
- Każdy serwer ma własny klucz. Klient widzi swój klucz prywatny w plikach serwera, ale może nim podpisać tylko powrót na swój własny serwer.
- Bilet jest związany z nickiem, więc skopiowane cookie innego gracza nie działa. Hub zna tylko klucze publiczne.
- Format biletu i sprawdzanie: moduł `link-protocol` (czysta Java 21, wbudowany w jary `link` i `hub`).

Do sprawdzenia na żywym serwerze: czy Velocity przed hubem przepuszcza prośbę o cookie i transfer z huba (Velocity 3.3+ powinien), oraz gracze Bedrock (Geyser nie obsługuje cookies, więc nie dostaną przycisku powrotu).

## Dane gracza

Konto gracza (`PlayerProfile`) jest wspólne dla całej sieci: XP i poziom, monety huba, seria nagrody dnia, statystyki trybów, data pierwszego wejścia i to, czy gracz widział powitanie.

Jak tryb (np. minigra) korzysta z konta, przez `ProfileService` z `ServicesManager`:
- po meczu: `grant(id, MatchRewards.rewardFor(new MatchResult(gracze, miejsce, zabójstwa)))`, te same zasady nagród w każdej minigrze,
- statystyki: `recordStat(id, Stats.wins(Stats.SPLEEF), 1)`; liczniki się sumują, rekordy (`Stats.bestTimeMillis`) zostają najlepsze,
- nic nie da się kupić za prawdziwe pieniądze i nic nie daje przewagi w walce.

Teraz: jeden plik na gracza w `plugins/MchostingCore/profiles/<uuid>.properties` (`FileProfileStore`). Konto wczytuje się w `AsyncPlayerPreLoginEvent` (poza głównym wątkiem), zapisuje przy wyjściu i co 5 minut, wszystko w jednym wątku w tle. Jeśli konta nie da się wczytać, gracz nie wchodzi, żeby puste konto nie nadpisało prawdziwego. Doba dla nagrody dnia liczy się po czasie polskim.

Docelowo:
- MariaDB zamiast plików (`ProfileStore` ma już ten kształt): profile, kosmetyki, statystyki, kary. Migracje schematu w repo, dostęp przez pulę połączeń, zawsze poza głównym wątkiem.
- Redis: szybka wymiana między serwerami (kto jest online gdzie, party, wiadomości między trybami).

## Mcoiny ze strony

Gracz kupuje mcoiny na mchosting.pl/mcoiny (repo mc-host): wybiera pakiet, wpisuje nick i płaci. `MchostingCore` (`McoinDelivery`) pyta panel `POST <panel>/api/mcoins/claim` (klucz `mcoins.key` w `plugins/MchostingCore/config.yml`, ten sam co `MCOIN_SERVER_KEY` na stronie), gdy gracz wchodzi i co minutę dla wszystkich online, poza głównym wątkiem. Panel wydaje każde zamówienie raz, a plugin dodaje mcoiny przez `ProfileService.changeMcoins` w głównym wątku. Jeśli gracz zdążył wyjść, mcoiny czekają w pamięci do jego powrotu i są w logu (po restarcie trzeba je dodać ręcznie `/konto`). Bez klucza nic nie dochodzi.

## Minigry

Plugin `MchostingMinigry` (moduł `minigry`). Na start działa na tym samym serwerze co hub, a areny są w osobnym świecie (np. `minigry`). Zasady huba (brak obrażeń, ochrona bloków) obowiązują tylko w świecie huba, więc w arenach działają zasady gry.

- Hub rozmawia z minigrami tylko przez `MinigameService` z `core-api` (dołącz do kolejki, wyjdź, ilu czeka i gra). Minigry odsyłają graczy do huba przez `LobbyService`, które rejestruje hub. Gdy minigry przeniosą się na osobny serwer, wystarczy nowa implementacja tych dwóch interfejsów (kolejka przez Redis i przeniesienie gracza), bez zmian w grach.
- Gry bez kolejki (np. Łowcy Okazów) rejestrują w `ServicesManager` własne `PlayableGame` z `core-api` (id, ilu gra, dołącz). Hub pokazuje je w menu gier (`/graj`, kompas) razem z minigrami. Oceny gier (lubię / nie lubię) trzyma hub w `plugins/MchostingHub/ratings.txt`.
- Kolejka: wejście w bramę albo kliknięcie w kompasie. Gracz dalej chodzi po hubie, na pasku nad ekwipunkiem widzi stan kolejki.
- Dobieranie (`Matchmaker`, `SkillRating`): ocena gracza 0–1000 liczona z dwóch liczników na koncie (`games` i `skill_points`, czyli jaką część przeciwników pokonał w każdym meczu). Nowi gracze (mniej niż 10 meczów w danej grze) grają z nowymi, dopóki nie poczekają 45 s. Dopuszczalna różnica ocen rośnie z czasem czekania, po minucie każdy gra z każdym.
- Mecz (`Match`): 10 s odliczania na arenie, potem gra do ostatniego gracza; po 5 minutach remis bez zwycięzcy. Odpadnięci oglądają mecz jako widzowie albo wracają przez `/opusc`. Kto wyjdzie z serwera w trakcie, przegrywa i nie dostaje nagrody.
- Nagrody i statystyki przez `ProfileService` (`MatchRewards`, `Stats`), te same zasady w każdej minidze.
- Areny w `plugins/MchostingMinigry/arenas.yml`, ustawiane komendą `/minigryadmin`. Po meczu zmienione bloki wracają na miejsce.

### Duels

- 1 na 1, pięć zestawów (`DuelKit`, przedmioty w `DuelKits`): miecz, łuk, mace, netheryt, UHC. Obaj gracze zawsze dostają ten sam zestaw, nic nie da się kupić.
- Każdy zestaw ma dwie kolejki (`QueueId`): zwykłą i rankingową. `/graj duels` albo kompas otwiera menu zestawów.
- Ranking (`EloRating`): start 1000 punktów, wygrana z mocniejszym daje więcej. Pierwsze 10 meczów rankingowych w zestawie liczy się podwójnie (K=40, potem 20). Na koncie są tylko rosnące liczniki, więc punkty to `elo_gain_<zestaw>` minus `elo_loss_<zestaw>` (`DuelStats`). Rangi od Brązu do Mistrza (`DuelRank`). Mecze rankingowe dobierają graczy po punktach.
- Cios, który by zabił, kończy pojedynek (nikt naprawdę nie ginie i nic nie wypada). W UHC nie ma naturalnej regeneracji, a gracze mogą budować w obszarze areny; wszystko wraca po meczu, woda i lawa nie wylewają się poza arenę.
- Arena Duels potrzebuje co najmniej 2 punktów startowych (naprzeciw siebie). Odliczanie 5 s, limit czasu 5 min (netheryt 6, UHC 10), potem remis.

### Parkour

- Bez kolejki: gracz wybiera trasę w menu (`/parkour`, kompas). Można biegać, czekając w kolejce do innej gry; gdy mecz jest gotowy, gracz trafia na arenę.
- Trasa (`ParkourCourse`): start, punkty kontrolne po kolei, meta. Czas rusza po zejściu ze startu (`ParkourRun`). Spadnięcie poniżej wysokości punktu (każdy punkt ma swoją) albo w pustkę = powrót do ostatniego punktu. W pasku: przedmioty „wróć do punktu”, „od nowa”, „wyjdź”.
- 10 gotowych tras od łatwych do bardzo trudnych buduje `/parkouradmin generuj` (`CourseGenerator`, `DefaultCourses`). Każdy skok jest z tabeli skoków możliwych w zwykłym Minecrafcie (najtrudniejsze: 4 bloki przerwy po płaskim, 3 w górę o blok, z rozbiegiem). Ta sama trudność i ziarno dają zawsze tę samą trasę, więc rekordy po przebudowie są dalej uczciwe. Własne trasy można też ustawić ręcznie komendami `/parkouradmin`.
- Rekordy: najlepszy czas gracza na koncie (`Stats.bestTimeMillis`), a 10 najlepszych na trasie w `plugins/MchostingMinigry/parkour.yml` (`Leaderboard`), `/parkour top <trasa>`. Rekord trasy ogłaszany na całym serwerze.
- Nagroda tylko za pierwsze ukończenie trasy, 30 XP i 15 monet za każdy poziom trudności. Powtórki są dla rekordów, więc nie da się farmić XP na najłatwiejszej trasie.
- Później: duchy najlepszych przejść.

## Kolejne moduły (plan)

| Moduł | Etap |
|---|---|
| `link` + `link-protocol` (mchosting-link na serwerach klientów, Paper 1.20.6+): gotowe | 1 |
| kolejne gry w stylu Robloxa (każda jako osobny plugin w menu gier) | 2 |
