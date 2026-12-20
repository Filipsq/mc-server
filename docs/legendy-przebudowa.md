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
- Stare menu (`m.menu`, `m.panel` -1..16) działają dalej, dopóki ich nie zastąpimy.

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
posadzka na y = `FLOOR` = 64): mur od promienia `WALL_INNER` = 64 do `WALL_RADIUS` = 72, wysokość
`WALL_HEIGHT` = 26 (wierzch muru y = 90), brama na południu (|x| ≤ 4). Cztery bastiony `BASTIONS` na
przekątnych w (±55, ±55), kwadrat 15×15, dach na y = 64 + 30 (stać na 95), `yaw` patrzy na środek.
Wylęgarnia: amfiteatr wokół punktu (0, -14) (`FOCUS_Z`), 10 tarasów co 3 bloki od odległości 16, każdy
2 bloki wyżej, tylna ściana do odległości 47. Modele nad stanowiskami: `Colosseum.SHOWPIECES`.
Świat: `legendy_koloseum_v6` (`LegendyPlugin.COLOSSEUM_WORLD`); pogoda wyłączona w każdym świecie `legendy_*`.

## Dane, których nie wolno zgubić

Roster (pomocnicy, gwiazdki, kopie, drużyna, kryształy), Loadout (bronie), dane gildii (członkowie,
role, saldo, ulepszenia, wpłaty, bossowie, kronika). Format zapisu można rozszerzać, ale stare zapisy
muszą się wczytać bez zmian (test na zapisie sprzed zmiany).
