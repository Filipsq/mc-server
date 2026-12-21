# Legendy: przebudowa 2026-12 (Koloseum, menu, gildie, pomocnicy, modele)

Brief Fiqa z 20.12.2026 (wątek „Przebudować Legendy i Koloseum”). Ten plik to wspólne zasady dla
wszystkich osób i agentów, którzy pracują nad przebudową naraz. Kod i komentarze po angielsku,
teksty dla graczy po polsku.

## Baza i gałęzie

- Baza: `claude/ultimate-server-polish` (to chodzi na serwerze testowym; `main` stoi od 15.12).
- Gałąź zbiorcza: `claude/project-thread-5jrz38`. Każdy obszar ma swoją gałąź
  `claude/legendy-v4-<obszar>` i swój katalog roboczy; scala koordynator.
- Do `main` nic. Nie wgrywamy na serwer bez słowa Fiqa. Nie resetujemy danych graczy.

## Paleta (Python: `resourcepack/legendy_gui.py`, Java: `LegendStyle`)

| Rola | Kolor |
|---|---|
| Tło | `#10182C` (cienie `#0A1020`) |
| Panele | `#123548` (podniesiony `#1B4A5F`) |
| Turkus (akcent, aktywna zakładka) | `#20D6C7` |
| Szmaragd (drugi akcent) | `#2FBF8F` |
| Antyczne złoto (ramki, nagłówki, ceny) | `#F6C453` (ciemne `#A87A22`) |
| Tekst | `#F1F5FF`, drugorzędny `#9AA8C4` |
| Sukces / aktywne | `#64E99B` |
| Ostrzeżenie / brak środków | `#FFB454` |
| Błąd / utrata bonusu | `#FF6464` |
| Blokada | `#505A70` |
| Pasujący (synergia) | `#5AA9FF` |

Kolor nigdy nie jest jedyną informacją: zawsze też symbol (✓ ○ ✗ 🔒 ★) i słowo.

## Okna menu

- Każde nowe okno to skrzynia 6 rzędów. Tytuł rysuje cały namalowany obraz okna z czcionki
  `mchosting:legendy_gui` (4 ćwiartki rysowane 2x, jak `okna` w Łowcach), więc szarej skrzynki nie widać.
- Klikalne pola to przedmioty z niewidzialnym modelem `mchosting:legendy/empty` (obraz pod spodem
  widać) albo z naszymi ikonami `mchosting:legendy/ui/<obszar>/<nazwa>`.
- Bez paczki zasobów: zwykły tytuł i zwykłe przedmioty (fallback `Material`), wszystko nadal działa.
- Opis przedmiotu: nazwa, 1–3 krótkie linie, potem linie „» LPM: co się stanie” (`LegendStyle.Builder.action`).
- Standardowe przyciski dolnego rzędu: 45 wróć, 47 poprzednia strona, 49 menu Legend, 51 następna, 53 zamknij.
- Długie polskie nazwy: `legendy_gui.fit_text` zmniejsza napis, w Javie nazwy z danych tylko w opisie przedmiotu.

### Obsługa kliknięć: `Screen`

- Nowe okno implementuje `Screen` (`inventory()`, `click(Click)`) i otwiera się przez `Screens.show(member, screen)`.
- `LegendyPlugin.click` anuluje każde kliknięcie gracza w Legendach. Gdy otwarty jest `Screen`, kliknięcie
  (także w ekwipunku gracza, np. hotbar) trafia tick później do `screen.click`, tylko jeśli to okno jest
  nadal otwarte dla tego samego gracza. Przeciąganie jest anulowane osobno. `Click.hotbar` to wciśnięty
  klawisz numeryczny (zwykle ignorować), `Click.mouse()` = zwykłe LPM/PPM.
- Starych menu (`m.menu`, `m.panel`) już nie ma: każde okno Legend to `Screen`. Akcję uruchamia tylko zwykłe LPM/PPM
  (także z Shift); podwójne kliknięcie, klawisz numeryczny, Q, F i środkowy przycisk nic nie robią.

### Podział czcionki i modeli (żeby generatory się nie gryzły)

| Obszar | Moduł Pythona | Znaki | Modele ikon |
|---|---|---|---|
| menu (menu główne, kompas, mapa lochów, Próby Mistrzów, zbrojownia, wylęgarnia, statystyki) | `legendy_gui_menu.py` | U+E000–E3FF | `legendy/ui/menu/*` |
| team (pomocnicy, synergie) | `legendy_gui_team.py` | U+E400–E7FF | `legendy/ui/team/*` |
| guild (gildia) | `legendy_gui_guild.py` | U+E800–EBFF | `legendy/ui/guild/*` |
| common (nawigacja, ramki stanów) | `legendy_gui.py` | U+EC00–EFFF | `legendy/ui/common/*` |

Okno `i` obszaru zajmuje znaki `baza + 4i .. +3` (`LegendStyle.title(player, LegendStyle.MENU + 4 * i, ...)`).
Nakładki (paski, ramki rysowane w tytule) liczymy od końca bloku w dół.

Modele 3D: smok `legendy_aurelion.py` (`legendy/aurelion/*`), strażnicy `legendy_guardians.py`
(`legendy/guardian/*`), przeciwnicy `legendy_foes.py` + istniejące `legendy_creatures.py` (`legendy/foe*`),
modele nad stanowiskami Koloseum `legendy_plaza.py` (`legendy/plaza/*`). Przód modelu: +z w pliku,
w ItemDisplay rysowany obrócony o 180° (przód = -z w transformacji), stopy na y=0.

Budowanie tylko swoich plików (pełny `generator.py` w chmurze nie odtwarza paczki 1:1):

```
cd resourcepack
python3 -c "import generator, legendy_gui; legendy_gui.build(generator)"
python3 -c "import generator, legendy_aurelion; legendy_aurelion.build(generator)"
python3 generator.py --zip-only
```

## Kompas i stanowiska

`Colosseum.Stand` (SPAWN, CENTER, HATCHERY, ARMORY, COMPANIONS, GUILD, CHALLENGES, RANKING) i
`Colosseum.spot(stand)`: bezpieczne miejsce lądowania względem środka lobby, z kierunkiem patrzenia
na stanowisko. Menu używa tylko tych nazw; właściciel mapy ustawia wartości po przebudowie.

Wymiary Koloseum (`Colosseum.java`, współrzędne lokalne: środek róży wiatrów to (0, 0), -z to północ,
posadzka na y = `FLOOR` = 64, h = wysokość nad posadzką). Bloki rysują czyste klasy `Lobby*` na wspólnej
siatce `LobbyCanvas` (budowanej raz, ok. 0,2 s), generator chunków tylko ją czyta.

- Mur (`LobbyWall`): od promienia `WALL_INNER` = 68 do `WALL_RADIUS` = 75, 32 jednakowe moduły (łuk na
  północy w osi). Arkady dolne h 1–12, gzyms h 14–15 (podłoga galerii), arkady górne h 16–23, gzyms h 24,
  dach h 25, balustrada h 26, czapki słupków h 27 (`WALL_HEIGHT` = 27). W środku muru korytarz na dwóch
  piętrach (promień 70–73), jedna latarnia na łuk.
- Brama (`LobbyGate`): |x| ≤ 15, z od 63 do 77. Środkowy łuk 9 bloków szeroki (do h 12), boczne łuki 3 bloki
  (przy |x| = 11) prowadzą do korytarza w murze. Na zewnątrz zamknięta (drzwi i kraty). Dwie kolumny przy
  |x| = 7. Miejsce pojawienia się: (0, 42), patrzy na północ.
- Plac: róża wiatrów o promieniu 16,5 (`ROSE`), droga północ–południe 9 bloków, wschód–zachód 7, skośne do
  sal na południu 5.
- Wylęgarnia (`LobbyHatchery`, liczby w `HatcheryLayout`, od 20.12.2026): jedna ciągła, niska ekspozycja na
  północnym łuku, ±58° od północy, bez tarasów i schodów. Od środka: płaska alejka (promień 40–46, zwykła
  posadzka), niższy stopień z płyty kwarcu (wierzch 0,5; przednie jajka na promieniu 47), wyższy stopień
  (wierzch 2; tylne jajka na promieniu 49), tylna ściana 8 bloków z fryzem w kolorze regionu (promień 50,2–52),
  przejście za attyką z jednym znakiem każdego regionu (52–54) i 7 rzędów siedzisk do galerii muru (54–68).
  Między regionami nie stoi nic. Jajka: `HatcheryLayout.slot(id)`; sztandary, nazwy regionów i podstawki jako
  dane w `HatcheryDecor`. Szczegóły: `docs/legendy-wylegarnia.md`.
- Sale (`LobbyHall` + `LobbyArmory`, `LobbyGarden`, `LobbyGuild`, `LobbyChallenges`): front 25 bloków, łuk
  13 bloków szeroki, sala 15×9, dach h 15. Zbrojownia (-56, 0) frontem na wschód, Pomocnicy (56, 0) na
  zachód, Gildia (-38, 32) i Próby (38, 32) na północ. Manekin (-47, -17), ogród ziół (47, -17).
- Bastiony (`LobbyBastions`): `BASTIONS` na przekątnych w (±57, ±57), kwadrat 17×17, dach na h = 31 (stać
  na y = 64 + 32), niebo nad nimi wolne dla smoka. Kolejność: NW Kolos, SW Król Trolli, NE Lodowy Tytan,
  SE Władca Magmy (jak `GuardianIdle.Kind`).

Modele nad stanowiskami: `Colosseum.SHOWPIECES`, puchary na podium: `Colosseum.PROPS`.
[Plan Koloseum V9](koloseum-v9-plan.png) i [widok od strony bramy](koloseum-v9-widok.png) pokazują bloki generatora w przybliżonych kolorach. Widok od bramy pomija południowy mur. Hologramy i postacie pojawiają się w grze.

Koloseum V9 używa świata `legendy_koloseum_v9` (`LegendyPlugin.COLOSSEUM_WORLD`). Przy pierwszym wejściu plugin wygeneruje nowy układ. Poprzedni świat v8 pozostaje na dysku. Pogoda jest wyłączona w każdym świecie `legendy_*`.

- Pomarańczowa droga prowadzi do zbrojowni, limonkowa do pomocników, błękitna do gildii, a purpurowa do prób. Hale mają przeszklone dachy i dwa boczne przejścia.
- Przy fontannie widać obracający się kryształ i krótką wskazówkę o kompasie. Z punktu startowego nadal widać jaja.
- Dwa płaskie kręgi w punktach (−15, 46) i (15, 46) wyznaczają miejsca na pokazy kompanów. Każdy ma dwa pola startowe w odległości 4 bloków od środka. To dekoracja pod przyszłe pojedynki, bez obsługi PvP.
- Przed integracją uruchom `./gradlew :legendy:test :legendy:jar`. Sprawdź podgląd w lobby z poziomu gracza, zwłaszcza boczne wejścia, widok jaj i odległość pojawiania się hologramów.

## Dane, których nie wolno zgubić

Roster (pomocnicy, gwiazdki, kopie, drużyna, kryształy), Loadout (bronie), dane gildii (członkowie,
role, saldo, ulepszenia, wpłaty, bossowie, kronika). Format zapisu można rozszerzać, ale stare zapisy
muszą się wczytać bez zmian (test na zapisie sprzed zmiany).

## Gildie: dane

Wszystko leży w jednym pliku `plugins/Legendy/guilds.properties` (klasa `Guilds`, `java.util.Properties`).
`<g>` to nazwa gildii (małe litery, cyfry, `_`, 3–16 znaków), `<id>` to UUID gracza. Liczby to `long`.
Waluta gildii to **PG (punkty gildii)**: zdobywa się je za zwycięstwa w lochach i wyzwaniach,
nie ma ich w sklepie za mcoiny.

| Klucz | Znaczenie | Od kiedy |
|---|---|---|
| `owner.<g>` | UUID lidera; istnienie klucza = gildia istnieje | od początku gildii |
| `member.<id>` | nazwa gildii gracza; `""` = bez gildii (po odejściu/usunięciu) | od początku |
| `name.<id>` | ostatni nick gracza (zapis przy wejściu do Legend) | od początku |
| `points.<id>` | osobiste saldo PG gracza (portfel, z którego się wpłaca) | od początku |
| `bank.<g>` | saldo skarbca gildii | od początku |
| `tree.<g>` | maska bitowa drzewka: bit `i` = gałąź `i/7` (0 Furia, 1 Bastion, 2 Więź), węzeł `i%7` (0 Iskra, 1 Lewy szlak, 2 Prawy szlak, 3 Splot, 4 Lewy filar, 5 Prawy filar, 6 Korona) | od początku |
| `given.<g>.<id>` | suma wpłat gracza do tej gildii | **od aktualizacji panelu** (wcześniejsze wpłaty nie mają autora) |
| `bosses.<g>.<id>` | liczba zwycięstw gracza (każde wywołanie `reward`: wygrana w lochu / wyzwaniu) jako członka tej gildii | od aktualizacji panelu |
| `last.<g>.<id>` | dzień (epoch day, Europe/Warsaw) ostatniego zwycięstwa | od aktualizacji panelu |
| `seq.<g>` | licznik wpisów kroniki | od początku |
| `event.<g>.<n % 90>` | stary wpis kroniki: `dd.MM.yyyy HH:mm • nick • akcja` (czas polski) | stary format, pierścień 90 wpisów |
| `raid.<dzień>` | ile wcieleń Noxa pokonał cały serwer danego dnia (cel `Challenge.GOAL`) | od początku |
| `raidPlayer.<id>`, `claimed.<id>` | dzień udziału w rajdzie / dzień odebrania premii 1000 PG | od początku |

Akcje starego formatu kroniki: `Założenie gildii`, `Dołączenie`, `Odejście`, `Przekazanie władzy • NICK`,
`Usunięcie • NICK`, `+N PG` (wpłata), `−N PG • Gałąź / Węzeł` (zakup ulepszenia).

Koszt węzła zależy tylko od `i % 7`: 10 000, 25 000, 25 000, 60 000, 90 000, 90 000, 250 000 PG.
Zależności: Iskra → Lewy i Prawy szlak; Splot wymaga **dowolnego** szlaku; oba filary wymagają Splotu;
Korona wymaga **obu** filarów. Premia gałęzi liczy każdy kupiony węzeł (także Koronę):
Furia +3% obrażeń broni, Bastion +3 osłony na salę, Więź +5% mocy aktywnej pomocnika; Korona daje
dodatkowo Rozpęd / Aegis / Rezonans. Liczbę premii czyta `Expedition` przez `Guilds.rank` i `Guilds.crown`.

PG wchodzą do skarbca tylko wpłatą, wychodzą tylko zakupem ulepszenia. Dlatego:

- **Od aktualizacji** (to, co ma autora): suma `given.<g>.*` (także graczy, którzy już odeszli),
  suma `bosses.<g>.*`. Ranking wpłat liczy tylko to.
- **Cała historia**: saldo `bank.<g>` + koszt kupionych węzłów (`Guilds.spent`, liczony z maski) =
  łączne wpłaty od założenia. Różnica „łączne − zarejestrowane” to wcześniejsze środki bez autora;
  pokazujemy ją jako osobną liczbę i nigdy nie przypisujemy jej graczom. Kosztów nie doliczamy drugi raz.

### Nowe klucze (przebudowa 2026-12, dopisywane obok starych)

| Klucz | Znaczenie |
|---|---|
| `officer.<g>.<id>` = `1` | zastępca lidera (może zapraszać, usuwać zwykłych członków i ustawiać cel); brak klucza = zwykły członek |
| `goal.<g>` | wspólny cel rozwoju: numer węzła 0..20 wybrany przez lidera/zastępcę; znika po zakupie |
| `logFrom.<g>` | numer pierwszego wpisu kroniki w nowym formacie; starsze numery czytamy ze `event.*` |
| `log.<g>.<n % 240>` | nowy wpis kroniki: `n|sekunda epoki|typ|uuid lub -|nick|kwota|szczegół` |

Stare wpisy `event.*` zostają na miejscu i dalej się wyświetlają (rozpoznawane po tekście akcji,
nieznane pokazujemy ogólną ikoną bez dopisywania danych). Zapis pliku: zmiana trafia od razu do pamięci
w głównym wątku (wpłata = zdjęcie z portfela i dodanie do skarbca w jednym kroku), a plik zapisuje
osobny wątek (`guilds.tmp` + atomowa zamiana), najnowszy stan wygrywa; przy wyłączeniu pluginu czekamy na zapis.

## Menu Pomocników v2 (20.12, brief „UX pomocników”)

- `CompanionScreen` ma tryby MOJE, POSTAĆ (panel z prawej: duży portret `legendy/big/h<id>`, siła, WYPOSAŻ/ZAMIEŃ/ZDEJMIJ), KATALOG, SYNERGIE (karty: aktywne, brakuje 1–2, nie masz; klik podświetla pasujących), ZAMIANA (podgląd bez zmiany drużyny) i DOBIERZ (rekomendowany skład).
- Okna to `team` 0–5 w `legendy_gui_team.py` (sekcja „windows v2”); nakładki: `CHECK_ROWS` 0xE600, `ACTIONS` 0xE608, `BOND_NAMES` 0xE610, `BOND_STATES` 0xE640, `BANNERS` 0xE660; liczby przez `MenuArt` (linia 12 = nagłówek).
- `TeamPlanner` (czysta klasa, testy): siła + premie trio/par, ziarna + zamiany lokalne; liczony asynchronicznie, wynik wraca do głównego wątku.
- Kompas: LPM na stanowisku otwiera menu na miejscu, PPM teleportuje.

## Pętla gry przed i po (punkt 11 briefu, 20.12)

Pętla: koniec lochu → jajka → założenie nowego pomocnika → ulepszenie broni → następny loch. Odległości w linii prostej (prawdziwa droga jest dłuższa), z `Colosseum`.

| | Przed | Po |
|---|---|---|
| Gdzie lądujesz po lochu | brama (0, 42) | alejka przed jajkami (0, -43) |
| Do najbliższego jajka | 68 kratek | kilka kratek (nowa wylęgarnia R≈47) |
| Jajko → druid (pomocnicy) | 80 kratek | do stanowiska z księgą najwyżej 14,5 kratki (średnio ok. 10) albo 0 (kompas LPM) |
| Druid → kuźnia | 128 kratek | 0 (kowadło na tym samym stanowisku) |
| Razem chodzenia | ok. 276 kratek (~50–65 s) | ok. 15–25 kratek (~4–6 s), z kompasu 0 |
| Założenie pomocnika na wolne miejsce | kolekcja → klik → klik w slot drużyny | księga → klik → WYPOSAŻ (3 kliknięcia) |
| Zamiana przy pełnej drużynie | 2 kliknięcia na ślepo | klik → ZAMIEŃ → wybór miejsca → porównanie siły i synergii → ZAMIEŃ |
| Najlepszy skład | ręcznie | DOBIERZ → porównanie → USTAW (3 kliknięcia) |
| Ekrany do zarządzania | kolekcja + karta z gęstymi synergiami | MOJE / KATALOG / SYNERGIE + panel postaci |

Zamiana ma o 2 kliknięcia więcej, ale pokazuje, co tracisz (siła, bonusy) zanim cokolwiek się zmieni; podgląd nie rusza drużyny.

Stanowiska szybkiego dostępu w świecie `legendy_koloseum_v9` określają `LobbyStands` i `Colosseum.STATIONS`. Kowadło otwiera kuźnię, a stół z księgą otwiera Pomocników.
