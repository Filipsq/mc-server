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
