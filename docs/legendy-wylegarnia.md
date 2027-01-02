# Legendy: nowa Wylęgarnia, jajka, bronie, VFX i SFX (2026-12-20)

Brief Fiqa z 20.12.2026 21:44 PL (wątek „Przebudować Wylęgarnię i efekty walki”). Wspólne ustalenia dla
agentów pracujących naraz. Obowiązuje też `docs/legendy-przebudowa.md` (paleta, okna `Screen`, czcionki)
i `CLAUDE.md`. Kod i komentarze po angielsku, teksty dla graczy po polsku.

## Od 2.01.2027: 50 dużych jajek zamiast 100

Uwaga Fiqa: loch odblokowywał dwa jajka, więc tańszego nie opłacało się otwierać. Ta część jest ważniejsza niż
opisy niżej, które mówią o 100 jajkach.

- `Atlas`: 50 jajek, `id / 5` = region, `id % 5` = numer w regionie, jajko `id` otwiera loch `id`
  (`id <= roster.unlocked`). Cena `50 + 30 * id`, nagroda za komplet `10 * cena`, raz (`Roster.prized`).
- W jajku jest 7 pomocników, ostatni to gwiazda (`Atlas.star`), której nie ma w żadnym innym jajku. Lista:
  [legendy-zestawienie.md](legendy-zestawienie.md).
- Wygląd: `Atlas.look(id) = 2 * id + 1`, czyli bogatsze jajko z dawnej pary. W paczce zostają modele wszystkich 100,
  a numer w paczce i w `kolory.properties` to zawsze `look`, nie `id`.
- Plac: jeden rząd na promieniu 48,6, jajko 1,7 × 1,35 bloku na drugim stopniu. Jedno pole `Interaction` na jajko.
  Nowy układ klocków to nowy świat `legendy_koloseum_v14`.
- Zapis `Roster`: format 7. Ze starszych zostaje wszystko; licznik gwarancji pary to większy z dwóch. `last_egg`
  zapisuje nowe jajka jako `101 + id`, a wartości 1–100 czyta jako stary numer. Starsza wersja pluginu nie przeczyta
  formatu 7 (odmówi wejścia i nie ruszy zapisu), więc cofnięcie wersji wymaga dołożenia jej tego odczytu.

## Baza i gałęzie

- Baza: `claude/project-thread-q70px7` (stoi na `claude/project-thread-5jrz38` @ 191454e0, czyli PR 224).
- Każdy agent pracuje w swoim worktree na gałęzi `claude/wylegarnia-<obszar>`, commituje lokalnie, NIE wypycha.
- Nie scalamy do `main`, nie wgrywamy na serwer. Nie zmieniamy ekonomii, szans losowania ani balansu broni.
- Równoległy wątek „Przebudować Legendy i Koloseum” zmienia: LobbyHall, LobbyHalls, LobbyArmory, LobbyPalette,
  LobbyGround, LobbyWall, LobbyGate, LobbyBastions, Colosseum.SHOWPIECES, Plaza.build (ikonki), CompanionScreen,
  Roster (ewolucje), Menus/LegendyPlugin (nowy ekran kowadła). Tych miejsc nie ruszamy poza wyjątkami niżej.

## Fakty z kodu

- 100 jajek, `id / 10` = region (kolejność `Atlas.REGIONS`, zgodna z briefem), `id % 10` = numer w regionie.
- Jajko `id` jest odblokowane, gdy `id / 2 <= roster.unlocked`; każdy loch (50, po 5 na region) odblokowuje parę
  jajek. Kolumna ekspozycji = para z jednego lochu: dół `2c`, góra `2c + 1`.
- Cena: `Atlas.cost(id)` kryształów (◆, `roster.gems`). Pula: `Atlas.pool(id)` (5 pomocników), szanse
  `Atlas.weights(id)` (suma 70000 + 30000...; patrz `Atlas.pick`), gwarancja: `roster.pity`.
- Nazwa lochu: `Atlas.dungeon(level)`.

## Kontrakt geometrii: `HatcheryLayout` (czysta klasa)

`HatcheryLayout.slot(egg)` (środek podstawy jajka, yaw do środka), `stand(egg)` (miejsce gracza przed jajkiem,
patrzy na jajko), `stand(middle(region))`, `regionAt(x, z)`, `lookedAt(eye, dir, reach)` (na które jajko patrzy
gracz), stałe `RADIUS`, `BASE`, `FRONT`, `ALLEY`, `EGG_HEIGHT`, `EGG_WIDTH`. Właścicielem jest agent architektury;
może stroić liczby, ale nie zmienia sygnatur bez wpisu tutaj. Nikt inny nie liczy pozycji jajek po swojemu.

### Liczby po strojeniu (agent 1, `HatcheryLayout` + `LobbyHatchery` + `HatcheryDecor`)

Współrzędne lokalne: środek róży (0, 0), -z = północ, wysokość 0 = wierzch posadzki (stopy gracza).

| Co | Wartość |
|---|---|
| Zakres łuku | ±58° od północy (`HALF_SPAN` = `Colosseum.SECTOR`; Fiq proponował ±60°, 58° to sektor już wycięty w murze i 5 bloków zapasu do manekina i ogrodu ziół) |
| Region | 11,6° łuku = 9,5 bloku na przednim rzędzie, 5 kolumn po 2 jajka (liczone z `Atlas`, nie „100”) |
| Odstęp kolumn | 2,32° = 1,90 bloku (przód), 1,98 bloku (tył) |
| `RADIUS` | przód 47, tył 49 |
| `BASE` (wierzch stopnia) | przód 0,5 (płyta kwarcu), tył 2,0; jajko stoi na podstawce `PLATE` = 1/16 |
| `EGG_HEIGHT` / `EGG_WIDTH` | 1,2 / 0,95 |
| `FRONT` / `ALLEY` | 46 / 6: alejka na promieniu 40–46, płaska posadzka, nic na niej nie stoi |
| `stand(egg)` | promień 45, wzrok na środek jajka; `REACH` = 4,5 (górne jajko jest 4,1 bloku od oczu) |
| `stand(middle(region))` | promień 41, wzrok na środek regionu |
| `Stand.HATCHERY` | (0, -43), patrzy na północ |
| Tylna ściana | promień 50,2–52, wierzch na wysokości 8 (fryz w kolorze regionu na 6–7, gzyms 7–8, attyka do 9) |
| Sztandar regionu | `HatcheryDecor.banners()`: promień 49,4, górna krawędź na 7, skala 2 (2 × 3 bloki, dół na 4; górne jajko kończy się na 3,26) |
| Nazwa regionu | `HatcheryDecor.names()`: jeden TextDisplay na region, promień 49,4, dolna krawędź na 7,1, skala 3, kolor `COLOR[r]`, płasko na ścianie (bez billboardu) |
| Podstawki | `HatcheryDecor.plates()`: 100 płaskich BlockDisplay (`gold_block`, 0,8 × 1/16 × 0,8), bez ticków |
| Wolna strefa na stanowiska | promień 30–39,5 w sektorze północnym: sama posadzka (i niewidzialne bloki `light`) |
| Duży model „egg” / napis | (0, 21, -59) skala 7 / (0, 12, -51), nad siedziskami i attyką |

Jajko parzyste (dolne, z przodu) i nieparzyste (górne, z tyłu) stoją w tej samej kolumnie. Światło: ukryte bloki
`light` 14 nad obydwoma stopniami (co drugi blok), więc jajka są jasne także w nocy.

## Podział plików

| Agent | Pliki |
|---|---|
| 1 architektura | `HatcheryLayout`, `LobbyHatchery`, sekcje „hatchery amphitheatre” i „eggs” w `Colosseum` (+ `Stand.HATCHERY`, pozycja modelu „egg” w SHOWPIECES i znaku SIGN_HATCHERY), jedna linia z `FIRST_ROW` w `LobbyGround`, `LobbyDecor` (warunek hatchery), `ColosseumTest`, nowa klasa `HatcheryDecor` (sztandary i detale regionów jako dane) |
| 2 modele jajek | `resourcepack/legendy_eggs.py` (nowy), modele `legendy/egg<id>`, `legendy/region/*`, arkusz podglądów |
| 3 GUI i interakcje | `Plaza` (tylko jajka: `eggs`, `eggOf`, `hide`, tabliczki), `Showcase`, `EggScreen`, `HatcheryScreen`, `HatchAnimation`, `CompassScreen`, `Expedition` (tylko miejsca jajek), nowe klasy `Hatchery*`, zapis ostatniego jajka |
| 4 modele broni | `resourcepack/legendy_weapons.py`, `weapon_kit.py`, pozy w `WeaponItems` |
| 5 VFX | `VfxStage`, pakiet `vfx`, `resourcepack/legendy_fx.py`, `walka/efekty.yml`, w `Fray` tylko odpalanie efektów |
| 6 SFX | `Sfx`, `resourcepack/legendy_sfx.py`, `resourcepack/audio/legendy`, `audio/sounds.json`, w `Fray` tylko odpalanie dźwięków |
| 7 integracja | scalenie, wydajność, build, raport |

## Modele regionów (kontrakt agenta 2 dla agentów 1 i 3)

- `mchosting:legendy/region/sigil<r>` (r = 0..9): płaska ikona symbolu regionu do GUI (mapa lochów, kompas,
  wylęgarnia, kolekcja).
- `mchosting:legendy/region/banner<r>`: sztandar regionu z tym samym symbolem; model 16×24 px (1 × 1,5 bloku przy
  skali 1), punkt zaczepienia w środku górnej krawędzi, przód +z w pliku (w ItemDisplay obrócony o 180°).
- Kolory regionów (wspólne dla sztandarów, światła animacji, GUI): `HatcheryDecor.COLOR[r]` w Javie, ta sama
  tabela `REGION_COLORS` w `legendy_eggs.py`:
  0 `#4CAF50`, 1 `#E6B422`, 2 `#7FD4FF`, 3 `#FF7FA8`, 4 `#C0503C`, 5 `#FF6A1A`, 6 `#8BC34A`, 7 `#A46BFF`,
  8 `#4F8DFF`, 9 `#6A4BD8`.

## Budowanie

`export JAVA_HOME=/tmp/build/jdk-25.0.5.1 PATH=/tmp/build/jdk-25.0.5.1/bin:$PATH`, potem
`./gradlew :legendy:build --console=plain -q` (kompilacja -Werror, testy, spotlessCheck) i
`./gradlew :legendy:spotlessApply`. Paczka: generować tylko swoje pliki
(`cd resourcepack && python3 -c "import generator, <moduł>; <moduł>.build(generator)"`), nigdy pełnego
`generator.py`; na koniec `python3 generator.py --zip-only`.

## Wylęgarnia: interakcje (agent 3)

Gałąź `claude/wylegarnia-gui`. Wszystkie pozycje z `HatcheryLayout`, wszystkie dane jajek z `Atlas`/`Roster`.

### Trzy poziomy prezentacji

- **Z daleka**: 100 statycznych modeli (`Plaza.eggs`, skala `HatcheryLayout.MODEL_SCALE` = `EGG_HEIGHT * 16 / 14`, bez
  kołysania i obrotu, bez tabliczek), 10 sztandarów i 10 nazw regionów na tylnej ścianie oraz 100 złotych płytek
  pod jajkami (`HatcheryDecor`, wszystko statyczne).
- **Z bliska** (`Hatchery.step`, co klatkę lobby = 5 ticków, tylko dla graczy w strefie `regionAt >= 0`):
  `HatcheryLayout.lookedAt` z oczu gracza, zasięg `Hatchery.REACH` = 5. Dla jajka pod celownikiem gracz dostaje
  złoty obrys (kopia modelu z `glowColorOverride`, skala ×1,03) i JEDEN opis nad jajkiem; oba byty mają
  `setVisibleByDefault(false)` + `showEntity`, więc widzi je tylko on. Tekst opisu: `HatcheryInfo.lines`
  (nazwa, region, „Jajko 3 z 10”, cena ◆, ✓/🔒 z dokładnym wymaganiem, „Brakuje Ci N kryształów”, „PPM: otwórz
  okno jajka”). Te same linie są w opisie jajka w oknie.
- **Kliknięcie**: PPM i LPM na jajku otwiera okno jajka, nigdy nic nie kupuje. Jedno niewidzialne pole
  `Interaction` na kolumnę (50 sztuk, tag `legendy_egg_<kolumna>`) sięga od frontu ekspozycji ponad górne jajko,
  więc tylne jajko da się kliknąć z alejki; które z dwóch jajek, rozstrzyga celownik (`HatcheryInfo.aimed`).
  PPM w blok ekspozycji lub w powietrze z przedmiotem w ręce i LPM (machnięcie ręką) też działają
  (`LegendyPlugin.openEgg`).

Wymaganie: jajko `id` wymaga `id / 2 <= roster.unlocked`, czyli ukończenia lochu o numerze `id / 2`
(poziom `id / 2 - 1`, nazwa `Atlas.dungeon(id / 2 - 1)`), np. jajko 25 (id 24): „Ukończ loch 12 • Krypta • Kraina
Lodu”. Pierwsza para (id 0, 1) jest otwarta od początku.

### Okna (`legendy_gui_menu.py`, czcionka `mchosting:legendy_gui`)

| Okno | Indeks | Klasa |
|---|---|---|
| jajko (przemalowane) | 14 | `EggScreen` |
| półki regionu (+ pole symbolu regionu, slot 8) | 15 | `HatcheryScreen` |
| kompas → Wylęgarnia | 30 | `HatcheryTravelScreen` |
| wynik wyklucia | 31 | `HatcheryResultScreen` |

Nowe nakładki liczone w górę od U+E2DC (żeby nie spotkać się z liczonymi w dół od U+E2FF): `region0..9`
(U+E2DC–E2E5, nazwa regionu w rzędzie 0 okna jajka), `egg_need` U+E2E6, `egg_short` U+E2E7, `egg_ready` U+E2E8
(pasek stanu w dolnym rzędzie okna jajka; liczbę dopisuje Java cyframi z linii 6).

Okno jajka: rząd 0 = poprzednie jajko (slot 0), symbol i nazwa regionu (1–4, klik: półki regionu), saldo (5–7),
następne jajko (8); rzędy 1–3 = jajko z ceną, 5 pomocników z prawdziwymi szansami (`HatcheryInfo.chance`, przy
gwarancji 100% / 0%), odkryte kolorowe z zielonym ptaszkiem i słowem „✓ Odkryty”, brakujące jako cień ze słowem „○ Brakuje”,
gwarancja; rząd 4 = Wykluj ×1 / ×4 / ×10 (zielone tylko, gdy stać na nie i jajko jest odblokowane); rząd 5 = wróć, pasek stanu (🔒 „Ukończ loch N”, klik
otwiera mapę lochów na stronie tego lochu: `Menus.map(m, region)`; „Brakuje Ci ◆N”; „Odblokowane”), zamknij.

Symbole regionów w menu: `HatcheryScreen.sigil(player, region)` (`mchosting:legendy/region/sigil<r>`, bez paczki
zwykły przedmiot).

### Ostatnie jajko

`Hatchery.remember(m, egg)` przy otwarciu okna jajka i przy wykluciu; zapis w danych gracza obok rosteru
(`PersistentDataContainer`, klucz `plaza_last_egg`, wartość `id + 1`, 0 = brak), więc format `Roster.save` się
nie zmienił i stare zapisy wczytują się bez zmian (test `oldRosterSavesStillLoadBecauseTheLastEggLivesBesideThem`).
Po ponownym wejściu `Member.egg` dostaje zapamiętane jajko.

Kompas → Wylęgarnia otwiera `HatcheryTravelScreen`: „Wróć do ostatniego jajka” (`HatcheryLayout.stand(egg)`),
„Mój aktualny region” (`HatcheryInfo.currentRegion(unlocked)`, podświetla najnowszą parę), 10 regionów, lista
jajek. Skok: `Menus.travel(m, spot, nazwa, egg)`; jajko docelowe świeci 2,5 s (`Hatchery.mark`).

Po powrocie z lochu, który odblokował jajka (`Hatchery.unlocked`): wiadomość z podpowiedzią i turkusowy obrys
nowej pary (widzi go tylko ten gracz, do 3 minut albo do spojrzenia na jajko). Gracza nic nie teleportuje.

### Animacja wyklucia

`HatchTimeline` (czysta, testowana): aktywacja 20 t, napięcie 45 t, pęknięcie 10 t, prezentacja 40 t = 5,75 s;
kilka jajek pęka po kolei co 5 t. `HatchAnimation` rysuje OSOBNĄ kopię jajka przed graczem (w stronę jajka, nie
dalej niż front ekspozycji), jajko z ekspozycji się nie rusza i nie znika. Każdy gracz ma własną animację
(`Hatchery.shows`), więc dwie osoby mogą otwierać naraz, także to samo jajko. Kopię jajka, pomocnika i jego
podpis widzą wszyscy w lobby (partner z duetu); pęknięcia, odłamki, cząsteczki i dźwięki tylko otwierający.
Odłamki i pęknięcia to małe `TextDisplay` bez tekstu z kolorowym tłem (dowolny kolor bez nowych modeli):
4–10 odłamków zależnie od jakości efektów gracza, kolory z `jajka/kolory.properties` (`HatcheryColors`), a bez
pliku trzy odcienie koloru regionu. Dźwięki: przez `HatcherySfx` → `Sfx.egg*` (tabela „Dźwięki jajek” niżej); bez
paczki ciche dźwięki vanilla, przy głośności 0 (okno Broń, zębatka) cisza.
Losowanie i płatność bez zmian (`LegendyPlugin.hatch` → `Roster.hatch`, w tym samym miejscu co wcześniej).
Shift pomija do pęknięcia. Byty znikają po animacji, przy wyjściu gracza, starcie walki i wyłączeniu pluginu
(`Hatchery.clear`).

Po animacji otwiera się `HatcheryResultScreen` (jeśli gracz nie ma otwartego innego okna): pomocnik, rzadkość,
moc, synergie (`SynergyView`), porównanie z drużyną (`HatcheryResult`), przyciski WYPOSAŻ (`Roster.equip`; pełna
drużyna → okno „Za kogo?”, `WhomScreen`), OTWÓRZ PONOWNIE (jedno kliknięcie = jedno płatne jajko), POMOCNICY
(karta tego pomocnika, `menus.companion`), WRÓĆ DO JAJKA.

### Wydajność

100 statycznych `ItemDisplay` + 50 `Interaction` + 120 dekoracji (10 sztandarów, 10 nazw, 100 płytek), zero zadań
na tick dla ekspozycji. Na gracza: najwyżej 1 obrys +
1 opis (plus do kilku obrysów nowych jajek, tylko z bliska). Animacja: 1 model na jajko, do 3 pęknięć i do 10
odłamków na jajko, wszystko usuwane po zakończeniu.
## Modele jajek

Każde ze 100 jajek ma własny model `mchosting:legendy/egg<id>` (id jak dotąd: `id / 10` = region, `id % 10` = numer).
Pliki: `resourcepack/legendy_eggs.py` (zestaw narzędzi: skorupa, wzory, naklejki z wypukłymi częściami, ozdoby),
`legendy_eggs_art.py` (przepisy: jedna funkcja na region, po 10 jajek), `legendy_eggs_regions.py` (symbole i
sztandary regionów), `legendy_eggs_preview.py` (arkusze podglądów). `legendy.eggs(g)` w pełnym generatorze woła teraz
`legendy_eggs.build`; stare `legendy_creatures.eggs` zostało w kodzie, ale nie jest już używane.

- Generowanie tylko tych plików: `cd resourcepack && python3 -c "import generator, legendy_eggs; legendy_eggs.build(generator)"`.
  Zapisuje modele i definicje `legendy/egg<id>`, tekstury `textures/item/legendy/jajka/egg<id>.png` (128×64, jedna na
  jajko), `legendy/region/sigil<r>` i `banner<r>` oraz `legendy/src/main/resources/jajka/kolory.properties`.
- Jajka z daleka: `legendy_eggs_far.py` (woła go `legendy_eggs.build`) robi z każdego jajka lekki model
  `legendy/daleko/egg<id>`, który ma 30 ścianek zamiast około 330. Wystawa pokazuje go, gdy żaden gracz nie stoi
  bliżej niż 26 kratek (`Showcase.FINE`), a z bliska wraca pełny model. Po zmianie wyglądu jajka trzeba go zrobić od
  nowa; test `PackModelsTest` pilnuje, że jest. Podgląd obok siebie: `python3 legendy_eggs_far.py plik.png 0 39 99`.
- Podglądy: `python3 legendy_eggs_preview.py /mnt/project-files/legendy-wylegarnia/jajka/` (wszystkie arkusze) albo
  `... <folder> region 3` (tylko duży arkusz regionu o indeksie 3).
- Rozmiar: skorupa ma 14 px wysokości (y = 1..15), stoi na y = 1, oś w x = z = 8, przód +z w pliku. Szerokość skorupy
  10,5–12,25 px zależnie od regionu. Skala `EGG_HEIGHT * 16 / 14` daje jajko wysokie na `EGG_HEIGHT`. Ozdoby (korony,
  rogi, obręcze, kryształy) wystają poza skorupę: do ok. 2 px na boki i do y ≈ 19,5 w górę.
- Jajka rysuje się na siatce 16 komórek wysokości (współrzędne w przepisach: y = 1..17), a gotowy model jest
  pomniejszany o `SHRINK = 14/16` wokół stopy (8, 1, 8). W przepisach liczymy więc w „komórkach”, nie w pikselach modelu.
- Pary: jajka `2c` i `2c + 1` (jeden loch, jedna kolumna ekspozycji) mają wspólny motyw, drugie jest bogatsze; motywy
  rosną od gładkiej skorupy (jajka 1–2) do korony, rogów i obręczy (jajka 9–10).
- `display`: `gui` liczone z bryły (obrót 15°/30°, wypełnia slot, wyśrodkowane), `ground` dla upuszczonego przedmiotu.
  Celowo brak `fixed` i `head`, żeby ItemDisplay pokazywał model bez dodatkowej skali.
- `kolory.properties`: `id=#RRGGBB,#RRGGBB,#RRGGBB` (skorupa, drugi kolor, akcent), w przepisie pole `e.shards`.
- Sztandar `banner<r>`: 16×24 px, zaczep (środek górnej krawędzi) w punkcie (8, 8, 8) modelu, wisi w dół do y = −16,
  przód +z, grubość 2 px (z = 7..9), drążek na górze wystaje po 2 px na boki. Sigil `sigil<r>`: tarcza z symbolem, płaska ikona.
- Liczba brył: 20–109 na jajko (średnio 58); najbogatsze jajka (ostatnie w regionach) mają ok. 100.
## Dźwięki jajek

Pliki i zdarzenia należą do agenta SFX (`resourcepack/legendy_sfx.py`, szczegóły w `docs/legendy-sfx.md`);
animacja tylko je odtwarza. Najprościej przez gotowe metody `Sfx` (statyczne, słyszy tylko podany gracz):

| Faza | Metoda | Zdarzenie | Opis |
|---|---|---|---|
| celownik na jajku | `Sfx.eggHighlight(player)` | `mchosting:legendy.jajko.podswietlenie` | malutki dzwoneczek 0,2 s, bardzo cichy; grać raz przy zmianie jajka, nie co tick |
| 1 aktywacja | `Sfx.eggActivate(player, at)` | `mchosting:legendy.jajko.aktywacja` | delikatne magiczne migotanie, 0,95 s |
| 2 napięcie | `Sfx.eggTension(player, at)` | `mchosting:legendy.jajko.napiecie` | narastający pomruk z coraz szybszym pulsowaniem, 1,4 s, szczyt na samym końcu; puścić raz, 28 ticków przed pęknięciem |
| 2 kołysanie | `Sfx.eggWobble(player, at, progress)` | `mchosting:legendy.jajko.kolysanie` (3 warianty) | krótkie „stuk” przy każdym wychyleniu; `progress` 0..1 podnosi wysokość i głośność |
| 3 pęknięcie | `Sfx.eggCrack(player, at)` | `mchosting:legendy.jajko.pekniecie` (3 warianty) | 4–6 suchych trzasków skorupy, po 0,13 s (ok. 3 ticki) jasny rozbłysk; puścić 3 ticki przed błyskiem |
| 4 prezentacja | `Sfx.eggReveal(player, at, rank)` | `mchosting:legendy.jajko.odslona.0` … `.4` | akcent zależny od rzadkości (`Roster.rank`, 0–6): 0 dwa skromne tony (0,6 s), 1 trzy tony, 2 cztery tony z akordem, 3 fanfara z basem (1,2 s), 4 pełna fanfara z echem (1,45 s) |

Siedem rang dzieli pięć akcentów: ranga 0 → 0, rangi 1 i 2 → 1, ranga 3 → 2, ranga 4 → 3, rangi 5 i 6 → 4
(wyższa ranga z pary gra o ton wyżej). Przy otwieraniu wielu jajek naraz wystarczy jeden `eggTension` i jeden
`eggReveal` dla najrzadszego pomocnika; `eggCrack` można puścić dla każdego jajka.

## Integracja i kontrola jakości (agent 7)

### Co zostało połączone

- `Plaza.eggs` stawia teraz dekoracje z `HatcheryDecor`: 10 sztandarów (ItemDisplay, zaczep w pozycji bytu, obrót
  +180° jak jajka i modele placu, przód do róży), 10 nazw regionów (TextDisplay bez billboardu i bez tła, kolor
  regionu) i 100 złotych płytek. Płytki zostały, bo modele jajek nie mają własnej podstawy i stoją 1/16 bloku nad
  stopniem (bez płytek by wisiały), a brief prosi o „niewielkie płaskie podstawki”. Są tanie: jeden spłaszczony
  blok, bez modelu przedmiotu, bez animacji, nigdy nie tykane, zasięg rysowania 0,6 (klient rysuje je tylko z
  bliska), pojawiają się jako ostatnie. Wszystko idzie przez `Showcase` (pojawia się, gdy gracz jest bliżej niż 76
  bloków, najwyżej 96 bytów na sekundę, znika w `Plaza.clear`).
- Jedna tabela kolorów regionów: `HatcheryInfo.REGION_COLOR` = `HatcheryDecor.COLOR`.
- Jedna skala jajka: `HatcheryLayout.MODEL_SCALE` (14 px skorupy od piksela 1) i `MODEL_ORIGIN` (byt stoi dokładnie
  pół wysokości jajka nad `slot.y`). Test sprawdza, że stopa leży na `slot.y`, a czubek na `slot.y + EGG_HEIGHT`.
  Błędne `EGG_HEIGHT * 16 / 15` z `Colosseum` usunięte.
- Usunięte stare pośredniki tarasów: `Colosseum.egg`, `eggScale`, `pedestalTop`, `plaque`, `eggSpot`, `eggNear`,
  `floorRise` i `HatcheryLayout.nearest` (nikt ich już nie wołał poza testami).
- Dźwięki wyklucia: `HatcherySfx` woła `Sfx.eggActivate` (tick 0), `eggTension` (28 ticków przed pierwszym
  pęknięciem, czyli tick 37), `eggWobble` (każde wychylenie pierwszego jajka, coraz wyżej), `eggCrack` (3 ticki przed
  błyskiem każdego jajka), `eggReveal` (raz, dla najrzadszego pomocnika, według `Roster.rank`), `eggHighlight`.
  Shift ucina narastanie. Bez paczki grają ciche dźwięki vanilla. Usunięty podwójny dźwięk beaconu przy zakupie.
- `HatcheryColors` czyta prawdziwy `jajka/kolory.properties`; test sprawdza wszystkie 100 linii.
- `Menus`: wspólne sprawdzenie obu skoków kompasu w `mayTravel`.
- Tablica „WYLĘGARNIA” mówi „Spójrz na jajko i kliknij PPM” (dawniej „Podejdź do jaja”).
- `legendy.eggs(g)` woła tylko `legendy_eggs.build`; starego `legendy_creatures.eggs` nikt nie woła.
- Częściowa budowa GUI (`legendy_gui.build`) po scaleniu nie zmienia żadnego pliku.

### Co zostało sprawdzone (czytaniem kodu i testami)

- Ekonomia i losowanie: `Roster.java` i `Atlas.java` są identyczne z 191454e0; w `LegendyPlugin.hatch` zmieniło
  się tylko to, gdzie startuje animacja. Płatne losowanie jest tylko po kliknięciu „Wykluj” albo „Otwórz ponownie”.
- Byty: obrys, opis, kopie jajek, pęknięcia, odłamki i podpisy są usuwane po animacji, gdy gracz wychodzi z
  drużyny lub serwera, zmienia świat, zaczyna się walka i przy wyłączeniu pluginu; wszystkie są nietrwałe i mają
  znacznik `legendy_lobby` (pozostałość po awarii znika przy wczytaniu chunku).
- Widoczność na gracza: `setVisibleByDefault(false)` jest ustawiane przy tworzeniu bytu, potem `showEntity`.
- Cząsteczki z danymi: DUST dostaje `DustOptions`, FLASH kolor; efekty walki przepuszczają tylko cząsteczki bez
  danych albo pył (nowy test `everyParticleOfTheEffectBookCanBeSpawned`).
- Wydajność: próbkowanie celownika co 5 ticków i tylko w strefie Wylęgarni; `lookedAt` odrzuca jajka poza
  zasięgiem dwoma mnożeniami; `slot()` czyta gotową tablicę. Limity VFX są egzekwowane w `VfxStage` (`Ledger`,
  `Budget`, 24 błyskawice), sprzątanie w `tick`, `forget`, `clear`. Każdy dźwięk ataku idzie przez limiter.
- Synchronizacja walki: cios wręcz, pocisk i atak wielokrotny: obrażenia, efekt trafienia (`struck`) i dźwięk
  trafienia (`sfx.hit`) są w tym samym ticku; pudło nie daje ani efektu, ani dźwięku trafienia; ten sam dźwięk nie
  gra dwa razy w ticku.
- Stare zapisy: `Roster` (test agenta 3) i `Loadout` sprzed pola `@inni` (nowy test) wczytują się bez zmian.
- Modele: test sprawdza `egg0..99`, `region/sigil0..9`, `region/banner0..9`, wszystkie bronie i wszystkie kształty
  `legendy/fx/*` z `efekty.yml` w 4 stopniach gaszenia; `SfxPackTest` sprawdza wszystkie dźwięki.

### Naprawione błędy

- Jajka w `Colosseum` miały inną skalę (16/15) niż w `Plaza` (16/14): została jedna, poprawna.
- Wyklucie dało się wywołać w trakcie walki (animacja i okno wyniku by przepadły): teraz odmawia przed płatnością.
- Dźwięki animacji były tymczasowe: akcent odsłony szedł według miejsca w puli jajka zamiast rangi pomocnika,
  „napięcie” grało od nowa przy każdym pęknięciu, trzask skorupy startował razem z błyskiem zamiast 3 ticki
  wcześniej. Podpięte pod właściwe zdarzenia i czasy.
- Przy zakupie grały naraz głośny beacon i dźwięk aktywacji.

### Co zostaje otwarte

1. Nikt nie widział Wylęgarni na prawdziwym kliencie: obrót sztandarów, szerokość nazw regionów i wygląd płytek są
   policzone, nie obejrzane.
2. Dźwięki jajek nie skalują się z suwakiem głośności Legend (tylko 0 = cisza) i grają w kategorii „Główna”.
3. Czasy dźwięków zakładają, że klatka lobby trwa równo 5 ticków; przy lagach serwera mogą się rozjechać o 1–2 ticki.
4. Atak obszarowy (`BLAST`, `CHAIN`), który nikogo nie trafił, gra cichy dźwięk pudła, ale nie rysuje śladu pudła
   (ma własny efekt wybuchu). Niespójność kosmetyczna.
5. Dźwięki wrogów i bossów (vanilla, `Pack`, `Expedition`) nie przechodzą przez limiter; tak było przed zmianą.
6. Kopię jajka i pomocnika z animacji widzą wszyscy w pobliżu, nie tylko drużyna (lobby drużyn są daleko od siebie).
7. Komentarz w `LobbyWall.hatcheryGallery` wspomina jeszcze „top terrace”; plik zmienia równoległy wątek, więc
   został bez zmian.
8. Uwagi do grafik (Terron w kolorach ziemi, słabo widoczne ładowanie ultimate'a Noctisa) są w
   `docs/legendy-zestawienie.md`.
