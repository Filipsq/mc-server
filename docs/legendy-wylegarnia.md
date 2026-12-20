# Legendy: nowa Wylęgarnia, jajka, bronie, VFX i SFX (2026-12-20)

Brief Fiqa z 20.12.2026 21:44 PL (wątek „Przebudować Wylęgarnię i efekty walki”). Wspólne ustalenia dla
agentów pracujących naraz. Obowiązuje też `docs/legendy-przebudowa.md` (paleta, okna `Screen`, czcionki)
i `CLAUDE.md`. Kod i komentarze po angielsku, teksty dla graczy po polsku.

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
