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
| menu (menu główne, kompas, mapa lochów, wylęgarnia, statystyki) | `legendy_gui_menu.py`, mapa lochów (okna 3–12) `legendy_gui_maps.py` | U+E000–E3FF, nakładki mapy w czcionce `legendy_mapa` | `legendy/ui/menu/*` |
| team (okna kompanów i broni) | `legendy_gui_squad.py`, ustawienia `legendy_gui_companions.py`, broń `legendy_gui_weapons.py` | U+E400–E7FF, reszta w czcionkach `legendy_druzyna` i `legendy_bron` | brak, tylko portrety |
| guild (gildia) | `legendy_gui_guild.py`, obrazki `legendy_gui_guild_art.py` | U+E800–EBFF, reszta w czcionce `legendy_gildia` | tylko `legendy/ui/guild/ring` i `head` |
| common (nawigacja, ramki stanów) | `legendy_gui.py`, okna 0–9 `legendy_gui_bestiary.py`, okna 10–13 `legendy_gui_trials.py` | U+EC00–EFFF | `legendy/ui/common/*` |

Okno `i` obszaru zajmuje znaki `baza + 4i .. +3` (`LegendStyle.title(player, LegendStyle.MENU + 4 * i, ...)`).
Nakładki (paski, ramki rysowane w tytule) liczymy od końca bloku w dół.

Modele 3D: smok `legendy_aurelion.py` (`legendy/aurelion/*`), czempioni na bastionach
`legendy_guardians.py` (`legendy/champion_*`), przeciwnicy `legendy_foes.py` + istniejące `legendy_creatures.py` (`legendy/foe*`),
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

`Colosseum.Stand` (SPAWN, CENTER, HATCHERY, ARMORY, ARMOR, COMPANIONS, GUILD, CHALLENGES, RANKING) i
`Colosseum.spot(stand)`: bezpieczne miejsce lądowania względem środka lobby, z kierunkiem patrzenia
na stanowisko. Menu używa tylko tych nazw; właściciel mapy ustawia wartości po przebudowie.

Wymiary Koloseum (`Colosseum.java`, współrzędne lokalne: środek placu to (0, 0), -z to północ, posadzka na
y = `FLOOR` = 64, h = wysokość nad posadzką). Bloki rysują czyste klasy `Lobby*` na wspólnej siatce `LobbyCanvas`
(budowanej raz), generator chunków tylko ją czyta.

### Koloseum V10: miasteczko w starych ruinach (21.12.2026)

Fiq o V9: „troszeczkę naćbane”, kolorystyka „dość słaba”. Zasady V10: stare kamienie, ciemne drewno i dużo zieleni;
jedna spokojna gwiazda na środku zamiast wielu mozaik; każdy budynek ma inną bryłę i dach; jedyne świecące kolory to
turkus (lampy, kryształ, cewka) i fiolet, ale tylko przy próbach. Materiały są w `LobbyPalette`, mieszanie faktur
w `LobbyTexture`, wspólne części budynków (dachy, stożki, ściany szachulcowe, drzewa) w `LobbyCraft`.

- Mur (`LobbyWall`): promień 68–75, 32 arkady, dwa piętra. Góra jest zniszczona (`crest`), cała tylko przy bastionach
  i na północy. Z zewnątrz zawsze ma co najmniej 17 bloków, żeby nikt nie wyszedł z górnego przejścia. Bluszcz.
- Brama (`LobbyGate`): dwie okrągłe wieże z turkusowymi stożkami, wejście zamknięte. Pojawienie się: (0, 42).
- Plac (`LobbyGround`): gwiazda o promieniu 16,5 (`ROSE`), alejki z bruku i trawniki. Za murem wzgórza i świerki.
- Wylęgarnia (`LobbyHatchery`, liczby w `HatcheryLayout`): jajka stoją tam, gdzie w V9. Za nimi mur z drewnianą belką
  i trawiasta skarpa. Wielkie drzewo (`greatTree`) przebija mur na północy.
- Budynki (`LobbyHall`): rusznikarz (-56, 0), szklarnia pomocników (56, 0), karczma gildii (-38, 32), wieża prób
  (38, 32). W środku ta sama sala (u -7..7, v 2..10), szerokie wejście i dwa boczne przejścia. Obok rusznikarza stoi
  cewka energii (`LobbyDecor`).
- Drzewa i lampy nie mogą stać na linii wzroku między startem a jajkami; pilnuje tego `ColosseumTest`.
- Bastiony (`LobbyBastions`): (±57, ±57), kwadrat 17×17, dach na h = 31. Strażnicy i smok bez zmian.

- Ołtarz tęczowego jajka (`LobbyStands.rainbow`, `Colosseum.RAINBOW`, 23.12.2026): na drodze z placu do Wylęgarni,
  (0, -32). Płyta z dziesięcioma kolorowymi światłami, a jajko unosi się tak wysoko, że nie zasłania żadnego ze stu
  jajek; tego też pilnuje `ColosseumTest`.
- Kryształ nad „Źródłem Legend” (23.12.2026, uwaga Fiqa „trochę płaski”): model `legendy/plaza/crystal` z
  `resourcepack/legendy_crystal.py`. To zamknięta bryła z 24 trójkątnych ścianek, a wokół niej krążą trzy odłamki.
  Wcześniej był tu płaski obrazek `legendy/fx/gem`, który z boku znikał. `fx/gem` zostaje tylko w efektach i przy jajkach.

- Zbrojmistrz (23.12.2026, Fiq: „odzielnie zbrojowego npc”): trzecia płyta w `Colosseum.STATIONS`, środek (13, 24), po
  prawej stronie drogi od bramy, przodem do niej. Płytę, ukośną ścieżkę i stół kowalski układa `LobbyStands`, postać i
  manekin stawia `Armourer`, ruch młota i głowy liczy `ArmourerMotion`. Modele rysuje `resourcepack/legendy_armorer.py`
  (budują się razem ze zbrojami w `legendy_armor.build`), a manekin w całych zestawach `legendy_armor_icons.stands`.
  `ColosseumTest` pilnuje, że nikt z nich nie zasłania jajek. Po drugiej stronie drogi stoi Alchemik.
- Alchemik (23.12.2026, Fiq: „nowy NPC-tka alchemika trzeba dać”): czwarta płyta, środek (-13, 24). `LobbyStands` układa
  płytę z zielonej miedzi i statyw alchemiczny, a `Alchemist` stawia postać, kociołek i stragan (dalej od drogi,
  żeby nie zasłaniał jajek). Ruch liczy `AlchemistMotion`: łyżka krąży cały czas, a co 12 sekund kolba wlewa się do
  kociołka i wywar bierze jej kolor. Kto patrzy na kogo, liczy wspólne `Armourer.look`. Modele rysuje
  `resourcepack/legendy_alchemist.py` (razem ze zbrojami w `legendy_armor.build`).

Świat nazywa się `legendy_koloseum_v13` (`LegendyPlugin.COLOSSEUM_WORLD`, v13 = V10 z ołtarzem, Zbrojmistrzem i Alchemikiem) i powstaje przy
pierwszym wejściu. Poprzednie światy zostają na dysku. Pogoda jest wyłączona w każdym świecie `legendy_*`.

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

## Okna kompanów od nowa (24.12, „zaprojektować od nowa”)

Zastępują Menu Pomocników v2 z 20.12 (`CompanionScreen` z sześcioma trybami w jednym oknie). Wzór wyglądu: okno Duet.

- Każde okno to osobna klasa z bazą `SquadScreen`: `TeamScreen` (Twoja drużyna), `CompanionCard`, `CollectionScreen`
  (kolekcja, „Kogo bierzesz?”, „Którą kopię dajesz?”), `AlbumScreen`, `SwapScreen`, `WhomScreen` („Za kogo?”), `PlanScreen`
  (najlepszy skład albo skład z bonusem), `BonusScreen`, `TradeScreen`. Drzwi cofają o jeden krok (`Way`), po zmianie
  drużyny wraca się do Twojej drużyny.
- `Squad` robi wszystko, co zmienia dane: drużyna, ulepszenia, wymiana kopii w duecie. Okna tylko go wołają.
- Siła drużyny to jedna liczba we wszystkich oknach (`TeamPlanner.strength`): siła kompanów i to, ile warte są bonusy
  (trio 60% siły trójki, para 80% siły słabszego z dwóch). `TeamPlanner.best` sprawdza wszystkie sensowne trójki.
- Rysunki: `resourcepack/legendy_gui_squad.py`. Imiona, liczby i przyciski to obrazki czcionki `legendy_druzyna`; tabela
  `SHEETS` musi mieć tę samą kolejność co `SquadArt.Sheet` (pilnuje `SquadFontTest`). Podgląd bez gry:
  `python3 legendy_gui_squad.py FOLDER`.
- Portrety: `resourcepack/legendy_portraits.py` (`legendy/big` na kartach, `legendy/spin` obraca się w 12 krokach na karcie
  kompana, `legendy/show` w oknie wyklucia), po trzy wyglądy na postać.

## Okna broni od nowa (24.12)

Zastępują Zbrojownię (`ArmoryMenu`) i okno kowadła (`ForgeScreen`). Broń w menu, kompas, kowal i kowadło otwierają to samo
okno: `Menus.weapons`.

- `WeaponCard`: jedna broń. Po lewej ulepszenie i jego cena, w środku broń i jej siła, po prawej następny ruch, na pasku
  wszystkie ruchy z klawiszami. Broń z ręki ma przyciski „Zmień broń” i zębatkę, każda inna „Weź do ręki” i różnicę siły.
- `WeaponRack`: wszystkie bronie, najpierw te gracza od najsilniejszej, potem ciemne kształty tych do zdobycia.
- `EffectsScreen`: efekty swojej broni, efekty innych graczy i głośność, każdy wybór to jedno kliknięcie.
- Baza to `WeaponScreen`, a wspólne z kompanami rzeczy (tytuł z obrazków, drzwi, strzałki, duży przycisk) ma `PaintedScreen`.
- Siła to jedna liczba (`WeaponSpec.strength`): ile obrażeń na sekundę zadaje samo combo jednemu wrogowi, z krytykami i z tym,
  co broń na nim zostawia (podpalenie, porażenie, znak). `Sparring` liczy ją raz, przy starcie, prawdziwymi zasadami walki
  (`Fighter`, `Damage`, `Afflictions`), więc po zmianie broni w `bronie.yml` poprawia się sama. Walka mnoży obrażenia
  jeszcze razy 0,6 i dodaje do 30% za serię, dlatego manekin pokazuje około 78% tej liczby.
- Dane zmienia tylko `Smith` (weź do ręki, ulepsz), liczy `WeaponBook`.
- Rysunki: `resourcepack/legendy_gui_weapons.py`, czcionka `legendy_bron`. Tabela `SHEETS` musi mieć tę samą kolejność co
  `WeaponArt.Sheet` (pilnuje `WeaponFontTest`), a bronie kolejność z `walka/bronie.yml`. Podgląd bez gry:
  `python3 legendy_gui_weapons.py FOLDER`.

## Okna gildii od nowa (24.12, „menu gildi text low quality oraz ikonki”)

- 16 okien z obszaru guild. Klasy: `GuildMenu` (gildia, brak gildii, zarządzanie, pytania), `GuildTreeScreens` (drzewko i
  jedno ulepszenie), `GuildMoneyScreens` (skarbiec, wpłata, ranking), `GuildPeopleScreens` (członkowie, profil, zaproszenia),
  `GuildRecordScreens` (statystyki, bossowie), `GuildChronicleScreen`. Dane zmienia tylko `Guilds`.
- Rysunki: `resourcepack/legendy_gui_guild.py`, czcionka `legendy_gildia`. Tabela `SHEETS` musi mieć tę samą kolejność co
  `GuildArt.Sheet` (pilnuje `GuildFontTest`). Przedmiotami są tylko złota ramka, która miga w drzewku, i głowy graczy.
  Podgląd bez gry: `python3 legendy_gui_guild.py FOLDER`.
- Napisy, które się zmieniają (nicki, liczby, zdania), pisze `Letters`: te same litery co na namalowanych przyciskach, trzy
  rozmiary, czcionki `legendy_litery/<rozmiar><wysokość>` z `resourcepack/legendy_letters.py`. Gra przesuwa pióro o całe
  piksele, więc litery stawiamy znakami przesunięcia co 1/3 piksela, żeby odstępy były równe. Litera istnieje tylko na
  wysokościach z tabeli `HEIGHTS` (każda czcionka kosztuje pamięć u gracza): nowy wiersz w oknie = nowa wysokość w tabeli.
  Tych samych liter używają Duet, okna zbroi i długie salda u Alchemika.
- Okno otwiera się z kursorem na polu 49, więc nic, co płaci, usuwa albo opuszcza gildię, nie może tam leżeć.

## Okna zbroi od nowa (24.12)

Zastępują jedno okno z 24 ciemnymi ikonami, w którym cena, brakujące fragmenty i bonusy były tylko w opisie pod kursorem.

- `ArmorSets`: wszystkie zestawy obok manekina w tym, co gracz ma na sobie, a pod nimi suma bonusów. Znaczek na zestawie mówi
  tylko jedno, najważniejsze (`ArmorArt.badge`): można wykuć część, od którego lochu zestaw się zdobywa, ile jego części jest
  na sobie (zielony), a gdy żadnej, ile gracz ich ma.
- `ArmorCard`: jeden zestaw. Po lewej cała postać i fragmenty, po prawej cztery części, każda z własnym przyciskiem. Duży
  przycisk zakłada resztę, a gdy czegoś brakuje, otwiera mapę na właściwej krainie.
- Baza obu to `ArmorScreen`: zapis i wiadomość po zmianie, pominięcie drugiego kliknięcia z dwukliku. Co gracz ma i co może
  zrobić, liczy `ArmorBook`, bez Bukkita. Zdjęta (schowana) zbroja liczy się tu jak nieubrana.
- Rysunki: `resourcepack/legendy_gui_armor.py`, czcionka `legendy_zbroja`. Kolejność arkuszy musi być taka sama jak w
  `ArmorArt.Sheet` (pilnuje `ArmorFontTest`). Podgląd bez gry: `python3 legendy_gui_armor.py FOLDER`.
- Postacie w zestawach rysuje `legendy_armor_portraits.py` z prawdziwych modeli zbroi, na tle mapy krainy. Po zmianie modeli
  albo mapy trzeba więc przebudować też te okna.

## Bestiariusz i Próby Mistrzów od nowa (24.12, po zrzutach Fiqa z gry)

- Minecraft obcina przedmiot do ramki swojego pola. Dlatego boss i przeciwnicy w Bestiariuszu to część namalowanego okna, a
  pola nad nimi niosą tylko opisy. Każda kraina ma swoje okno (`BestiaryScreen.window`).
- Postacie rysuje `legendy_figures.py` z tych samych modeli, które widać w grze. Bossowie stoją w pozach ze swoich ruchów;
  pozy zapisuje do `legendy_boss_poses.json` klasa testowa `BossPoseDump` (uruchomić po zmianie szkieletu albo ruchu bossa).
- Sceny prób (`legendy_scenes.py`) i światło w nich (`legendy_voxels.py`: słońce, cienie, lampy, mgła) to małe światy z
  klocków. Podgląd bez gry: `python3 legendy_gui_bestiary.py FOLDER`, `python3 legendy_gui_trials.py FOLDER`.
- `TrialsScreen` ma okno dla każdej próby: lista po lewej, duża scena, nagrody, rekord Wieży albo dzisiejszy cel Rajdu.
  Dopóki gracz nie ukończy 50 lochów, zielony przycisk przykrywa szary z jego wynikiem.
- Małe litery: przy skali 3 gra pomija co czwarty rząd obrazka, więc kropka nad „i” potrafiła zniknąć. `G.steady` przesuwa
  napis o najwyżej dwa rzędy tak, żeby kropki i kreski zostały.

## Mapa lochów od nowa (24.12, „mapki też do poprawy”)

- Każda z 10 krain to mały świat z klocków (`legendy_maps.py`, światło z `legendy_voxels.py`): droga prowadzi przez pięć
  miejsc, które wyglądają jak ich nazwy (brama z portalem, krypta między grobami, labirynt, skarbiec ze złotą kopułą,
  cytadela), a przed cytadelą stoi boss krainy. Podgląd: `python3 legendy_maps.py FOLDER [krainy]`.
- Okno i to, co na nim leży, rysuje `legendy_gui_maps.py` (podgląd całych okien: `python3 legendy_gui_maps.py FOLDER`).
  Nakładki są w czcionce `legendy_mapa`: złoty pierścień, złota nazwa, przycisk z nazwą wybranego lochu, Koszmar
  (`MapArt`, kolejność arkuszy pilnuje `MapFontTest`).
- Miejsca lochów: `TEMPLATES` w `legendy_maps.py` i te same w `DungeonMap`. Do lochu należą też pola nad nim (budynek) i pod
  nim (nazwa), a do cytadeli jeszcze boss obok (`DungeonMap.area`).
- Okrągłe znaczki to przedmioty 64×64 (`icon_node` w `legendy_gui_menu.py`): zielony ukończony, złoty następny (miga),
  szary zamknięty, pomarańczowy, gdy partner w duecie jest niżej. Drzwi, X i strzałki (`legendy_gui.nav_icon`) też są
  teraz 64×64, we wszystkich oknach.
- Rysunek na obrazku RGBA przez `ImageDraw` zastępuje przezroczystość zamiast ją mieszać, więc pół widoczne płatki śniegu
  robiły w oknie dziury. Takie rzeczy rysować na osobnej warstwie; `legendy_maps.scene` sprawdza, że mapa jest pełna.

## Kompas i plan placu

- Kompas: LPM na stanowisku otwiera menu na miejscu, PPM teleportuje. Tabliczki na planie to miejsca na placu (rząd 4:
  Alchemik 36–38, Wejście 39–41, Zbroja 42–44), a pod planem stoją Ranking (46–48) i Lochy (50–52).

## Czytelność okien (23.12, „przejrzeć menusy w Legendach”)

- Podgląd kompana na jego karcie: LPM na postaci zatrzymuje obracanie, PPM obraca o krok. Wybór zapisuje się na stałe obok
  rosteru (`Plaza`, klucz `portrait_still`).
- Stanowiska mają własne okna (`legendy_gui_stations.py`, indeksy menu 18–21, Bestiariusz osobno) zamiast wspólnej pustej tablicy.
- Zasada przycisków: tło namalowane jest szare, a zielona nakładka (`HATCH_*`, `AGAIN`, `DAILY_CLAIM`) pojawia
  się tylko wtedy, gdy kliknięcie naprawdę zadziała. Cena stoi na przycisku, czerwona, gdy brakuje kryształów.
- Okno zbroi (23.12, Fiq: „przycisk żeby zdjąć i założyć zbroje albo rzeczy z sklepu”): dwa przyciski na dole `ArmorSets`.
  Zbroję chowa `Wardrobe.hide`, rzeczy ze sklepu `Wardrobe.strip`; oba wybory są w zapisie zbroi. Rzeczy ze sklepu rysuje
  plugin kosmetyków, więc `ArmorLook` prosi go o to przez `Outfits.hideBought` z `core-api`, tylko na czas gry w Legendach. Gdy gracz
  założy w sklepie coś innego, plugin kosmetyków pokazuje wszystko znowu (`Suits.boughtHidden`), a Legendy zapisują to u siebie.
- Pod kursorem leży pomoc (24.12, Fiq: „nie widze zbroji na mapie w legendach”): okno z sześcioma rzędami otwiera się z kursorem
  na slocie 49, więc tam nie może stać nic, co coś zmienia. Okno zbroi pomija też kliknięcia z pierwszych 8 ticków
  (`MenuScreen.early`), żeby drugi klik w Zbrojmistrza albo w kafelek menu niczego nie zdjął.
- Własna zbroja nie wchodzi w kadr (24.12, Fiq: „troche denerwuje że widać barki w zbroja w legendach”): każda część na ciele ma
  drugą wersję `_own` tylko dla właściciela, bez ścianek, które w jakiejkolwiek pozie patrzą na jego oczy (gra nie rysuje
  ścianki oglądanej od tyłu). Wycina je `resourcepack/legendy_armor.py` (pozy z `moves`), pilnuje `ArmorViewTest`. Dlatego tkaniny
  właściciela latają niżej niż u innych (`ArmorMotion.next(…, own)`). Rękawica z własnych oczu to osobna, mała rzeźba
  (`hand` w `legendy_armor_sets.py`), a nie ta z ramienia.
- Strzałki są tylko od stron (Fiq 23.12: dwie strzałki w lewo były „nie intuicyjne”). „Wróć” to otwarte drzwi (`common/back`),
  zawsze w lewym dolnym rogu. W kolekcji i albumie kompanów strony zmieniają strzałki na slotach 46 i 49. Na pierwszej
  i ostatniej stronie strzałka jest wygaszona (`previous_off`, `next_off`).
- Imiona na belce tytułu pisze `MenuArt.Heading`: zwykłymi literami gry, a gdy się nie mieszczą, literami okien gildii (dwa
  rozmiary). Okna kompanów i broni mają nazwy narysowane we własnych czcionkach.
- Cyfry na żywo to pogrubione cyfry z ciemną krawędzią: duże (`LINES`, 6 px na znak) i małe (`SMALL_LINES`, 5 px, U+E100).
- Duże modele jednego slotu (`oversized_in_gui`): `legendy/big/egg<id>`, `legendy/big/bron/<id>`, `legendy/show/h<id>[_s2|_s4]`.
- Opisy po najechaniu: `Tooltip` zawija linie do 220 px i usuwa podwójne puste linie; działa w każdym `LegendStyle.item`.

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

## Bossowie ze szkieletem (22.12)

Pierwszy jest Król Goblinów; pozostali bossowie dalej są z czterech sztywnych części (`BossModel`).

- Model: `resourcepack/legendy_rigs.py` (kości, materiały `r_*`, tabela `bossowie/<klucz>.txt` dla pluginu).
- Ruch: `KingMotion` (czysta logika, tik po tiku), kości liczy `rig.Rig` (nogi od stóp, więc stopa nie ślizga się po podłodze), wyświetla `RigBoss`.
- Nowy boss: funkcja w `BOSSES`, klucz w `RigBoss.KEYS`, własna klasa ruchu.
- Gobliny: `resourcepack/legendy_goblins.py`; łokcie i kolana to `Limb.FORE_*` i `SHIN_*`, zgięcia `Puppet.Bends`. Model bez tych części działa jak dawniej.
- Tłum: `Crowd` pilnuje, ilu wrogów szykuje cios naraz (3 przy jednym graczu, +2 za każdego kolejnego); reszta krąży.

## Krainy 2 i 3: Avar i Skeld (22.12)

- Wspólny zegar bossa to `BossMotion` (wejście, chód, zamach, cios, zadyszka, szał, upadek); wygląd każdej chwili opisuje
  klasa ciała: `KingMotion`, `AvarMotion`, `DragonMotion`. Nowy boss = rysunek w `resourcepack/legendy_<klucz>.py` wpisany w
  `legendy_rigs.bosses()`, klasa ruchu i klucz w `RigBoss.KEYS`.
- `Rig` liczy do czterech nóg: `thigh/shin/foot` (kolano do przodu) i `upper/lower/paw` (łokieć do tyłu).
- `Stance.free(kość)`: obrót liczony od całej postaci, nie od rodzica. Tak lanca Avara i głowa Skelda trzymają kierunek.
- Avar (25 części): pchnięcie, wir lancy, wbicie w piasek, wzlot i zejście ze słonecznym krzyżem; w fazie II rozkłada skrzydła.
- Skeld (29 części): lodowy oddech z pyska, stąpnięcie z zadnich łap, podmuch skrzydeł, wzlot i zwalenie się na arenę.
- Przeciwnicy: `legendy_dunes.py` i `legendy_frost.py`, osobna postać dla każdej z dziesięciu ról; rodzina `FJORD_HUNTER` w `Breed`.
  Wilk i skorpion zostają przy sześciu częściach.

## Krainy 4–10: pozostali bossowie i przeciwnicy (22.12)

Wszystkie dziesięć krain ma teraz bossa ze szkieletem i własnych przeciwników.

| Kraina | Boss | Rysunek | Ruch |
| --- | --- | --- | --- |
| 4 | Koronowany Krab | `legendy_crab.py` | `CrabMotion`: sześć nóg, zawsze trzy na ziemi, dwa szczypce |
| 5 | Matka Zarodników | `legendy_mother.py` | `SporeMotion`: ciężki kapelusz buja się po każdym kroku |
| 6 | Kragor, Żywy Wulkan | `legendy_kragor.py` | `VolcanoMotion`: chodzi na nogach i pięściach, krater wybucha |
| 7 | Jadeitowa Kitsune | `legendy_kitsune.py` | `FoxMotion`: cztery łapy, dziewięć ogonów z dwóch części |
| 8 | Geodowy Strażnik | `legendy_geode.py` | `GeodeMotion`: unosi się, wyrzuca pięści i odłamki, rozsypuje się |
| 9 | Veyra, Smok Burzy | `legendy_veyra.py` | `DragonMotion`, ten sam ruch co Skeld, zieje piorunami; skrzydła z piór bez fioletu, bo fioletowe pola między ciemnymi pasami wyglądały jak brak tekstury |
| 10 | Nox, Skoczek Cienia | `legendy_nox.py` | `ShadeMotion`: dwa sztylety, płaszcz, w drugiej fazie trzy maski |

- `Stance.shift` odsuwa część od stawu (pięści golema, maski Noxa), `Stance.floating()` to postać bez nóg, `BossMotion.film` odtwarza ciąg póz, `BossMotion.lift` podnosi rękę, która weszłaby w podłogę.
- `BossMotion.breath()` mówi, skąd i dokąd lecą cząsteczki, a `RigBoss.breathe` wybiera ich rodzaj dla bossa.
- Trzy cienie Noxa (`BossModel.echoes`) to teraz kopie jego szkieletu.
- Przeciwnicy krain 4–10: `legendy_reef.py`, `legendy_spores.py`, `legendy_forge.py`, `legendy_grove.py`, `legendy_caverns.py`, `legendy_gales.py`, `legendy_ruins.py`. Wspólne bronie, ręce i nogi są w `legendy_gear.py`.
- Dwie płaszczyzny w tym samym miejscu migotałyby w grze, więc `_lift` (w `legendy_rigs` i `legendy_creatures`) wysuwa późniejszy klocek o 0,03.

## Czempioni na bastionach (22.12)

Czterej strażnicy na rogach Koloseum mają szkielety jak bossowie: `resourcepack/legendy_guardians.py` rysuje
23–25 kości każdego i zapisuje `bossowie/champion_<id>.txt`, `GuardianIdle` liczy ruch, `Guardians` wysyła go graczom.

| Czempion | Dodatki | Gest |
| --- | --- | --- |
| Kamienny Kolos | miecz z runami, peleryna, drzewko i ptak w gnieździe na barku, krążące kamienie runiczne | wbija miecz w dach i klęka nad nim na jedno kolano |
| Król Trolli | maczuga z pnia, sztandar, misa z ogniem, kruk, czaszki przy pasie | ryk i trzy uderzenia pięścią w pierś, kruk się zrywa |
| Lodowy Tytan | młot, kula zimy nad dłonią, koło z lodu za plecami, broda z sopli | unosi kulę, koło się obraca |
| Władca Magmy | płonący miecz, tarcza z twarzą, kominy z lawą, płonąca korona, topiąca się peleryna | wbija miecz, puszcza go, podnosi pięść; płoną mu głowa i barki |

- Gest co 36 s, każdy w innym czasie (jeden czempion co 9 s), kończy się ciosem bronią w dach bastionu z cząsteczkami.
- Broń (`weapon`) stoi na dachu sama, a dłoń szuka rękojeści (`GuardianIdle.grip`), więc nigdy się nie rozjeżdżają.
  Ogień (`blaze`) rośnie w czasie gestu (`size`).
- Stopy i dłonie stoją w stałych punktach (`Stance.arms`: łokieć ręki zwisa w dół i na zewnątrz), głowa dalej patrzy na
  najbliższego gracza.
- Poza gestem ruch idzie co 8 tików, w geście co 4. Razem 96 części zamiast 27.
- Generowanie tylko ich: `python3 -c "import legendy_guardians as g; g.build()"` w `resourcepack/`.

## Mini bossowie ze szkieletem (24.12)

W każdej krainie są trzej mini bossowie, razem 30 postaci. Wcześniej każdy był z czterech sztywnych części.

| Mini boss | Sylwetka i broń | Dwa ciosy (na zmianę) |
| --- | --- | --- |
| Strażnik bramy | krępy, tarcza to brama jego krainy, młot w prawej ręce, klucze przy pasie | młotem w ziemię, całą bramą w ziemię |
| Egzekutor | wysoki, kaptur, fartuch, czaszka na barku, wielka broń w obu rękach | cięcie znad prawego i znad lewego barku |
| Czempion | zbroja, korona, peleryna, dwa ostrza | ostrza na krzyż, skok i oba ostrza w ziemię |

- Który z nich czeka w lochu, wynika z numeru lochu (`level % 3`), tak jak wcześniej. Życie, obrażenia, znaki na ziemi
  i czas na unik są bez zmian. `/legendyadmin miniboss` przywołuje mini bossa tego lochu, na którym stoisz.
- Modele: `resourcepack/legendy_minis.py`. Postać składa się z rodzaju (`KINDS`, zbroja), ludu krainy (`PEOPLE`, głowa,
  ogon albo skrzydła) i broni. Generowanie tylko ich: `python3 legendy_minis.py` w `resourcepack/`.
- Ruch: `MiniMotion` (chód, wejście, zmęczenie, upadek) i po jednej klasie na rodzaj: `GateMotion`, `HeadsmanMotion`,
  `ChampionMotion`.
- Broń i tarcza (`main`, `off`) są kośćmi klatki piersiowej, a dłonie idą za nimi: `Stance.Grip` mówi, którą kość i w
  którym miejscu rękojeści trzyma ręka, a `Rig` zamyka na niej pięść. Gdy broń jest za daleko, `Rig` przysuwa ją do ręki,
  a druga dłoń przesuwa się po drzewcu. Pilnuje tego `MiniMotionTest`.
- Wszyscy bossowie mają teraz szkielet, więc zniknęły sztywne części w `BossModel` i widmowa broń w `AttackShow`.

## Areny, wyjścia przeciwników i eksploracja (22.12)

Każda sala lochu jest teraz kawałkiem krainy pod gołym niebem: ubita ziemia do walki, dookoła skarpa z roślinnością,
w tle znak krainy (wielki dąb, piramida, wulkan, brama torii...), a w skarpie jaskinie.

- `Wilds` liczy kształt sali: `HALL` (walka, 4 jaskinie), `ARENA` (boss, jedna jaskinia), `ROUND` (próby, dwie zamknięte jaskinie).
  Czysta logika, te same liczby czyta generator świata, przeciwnicy i znaleziska.
- `WildTheme` to lista bloków krainy, `WildBuilder` układa teren, `WildFlora` drzewa, kryształy i znaki krain.
  Światło na arenie dają niewidoczne bloki `light`, porę dnia ustawia `Wilds.time` (tylko graczom w lochu).
- **Po każdej zmianie układu bloków przesuń `Vault.ORIGIN` i `Route.ORIGIN`.** Świat na serwerze już ma wygenerowane
  stare kawałki i sam się nie przebuduje.
- `Entrance` to wyjścia przeciwników: spod ziemi (`BURROW`), z jaskini (`CAVE`), skok ze skarpy (`LEAP`); `HABITS` mówi, co
  kraina lubi najbardziej. `Breach` pokazuje drżenie, grudy i kurz z bloku, na którym przeciwnik stoi (piasek, śnieg, ziemia).
  Dopóki przeciwnik wychodzi, nie da się go trafić (`Pack.shows`) i sam nie bije.
- `Finds` losuje znaleziska po walce: skrytka, źródełko, ołtarz, legowisko (2 po zwykłej sali, 3 po elicie, 1 w pozostałych).
  Skrytka jest zawsze. Skrytka = pół nagrody za salę, legowisko = cała, komplet znalezisk = jeszcze ćwierć.
- `Portal` składa się z bloków krainy, kolor wiru mówi, co jest dalej. Głębię robi `Vortex`: osiem pierścieni wisi jeden za
  drugim, każdy mniejszy i ciemniejszy, i wszystkie płyną do światła na końcu. Obrazki rysuje
  `resourcepack/legendy_portal.py` (stałe `SHRINK` i `WIND` muszą być takie same jak w `Vortex`). Zmiana wymaga wgrania paczki.
- `MapBoard` to pergamin nad portalami.
- Mapa z wyborem drogi (`Delve`) jest we wszystkich 50 lochach. Próby dalej mają 10 sal pod rząd, w nowym wyglądzie.
- `Solid` ustawia obracające się bloki tak, żeby gra nie przekręcała ich między klatkami.

## Obrona kryształu (24.12, „kryształ ma być większy, a fale z każdej strony”)

- `Siege` to same zasady, bez Bukkit: z której strony wychodzi który wróg, kto idzie na kryształ, ile zabiera cios,
  kiedy kryształ pęka, ile jest fal i jaka jest premia. Liczby do strojenia trudności są na górze tej klasy i w `damage`.
- `CrystalHeart` pokazuje kryształ: cokół, wielki kamień, pięć małych, krąg, pasek u góry, strzałki, pękanie i rozbicie.
  Cokół zatrzymuje graczy niewidocznymi blokami `BARRIER`, `remove()` oddaje to, co stało tam wcześniej.
- `Pack.round(...)` to walka falami w okrągłej sali (kryształ), `Pack` decyduje, kto idzie na kryształ, a kto na gracza.
- Modele robi `resourcepack/legendy_heart.py`: `legendy/krysztal/rdzen_<kraina>_<pęknięcie>`, `odlamek_`, `cokol_`, `krag_`
  i wspólna `strzalka`. Kraina od 0 do 9, pęknięcie od 0 do 3. Zmiana wymaga wgrania paczki.

## Walka z bossem w jego legowisku (24.12, „każdy boss ma mieć swoją mechanikę i styl walki”)

Skeld (kraina 2, lochy 11–15), Kragor (kraina 5, lochy 26–30) i Veyra (kraina 8, lochy 41–45) to kolosy: stoją na skraju
areny, a gracz bije ich po głowie i po łapach. Król Goblinów (kraina 0, lochy 1–5), Avar (kraina 1, lochy 6–10), Koronowany
Krab (kraina 3, lochy 16–20) i Jadeitowa Kitsune (kraina 6, lochy 31–35) chodzą po tej samej podłodze co gracz i biją się z
nim wręcz. Matka Zarodników (kraina 4, lochy 21–25) rośnie na środku polany i nie rusza się z miejsca. Geodowy Strażnik
(kraina 7, lochy 36–40) toczy się po jaskini jako kula albo wisi nad podłogą i strzela. Nox (kraina 9, lochy 46–50) znika w
posadzce i wyrasta graczowi za plecami. Okrągła sala i dawni, mali bossowie zostali w Boss Rushu, w Wieży i w Rajdzie.

### Co jest wspólne

- `Duel` to umowa między salą a bossem, który walczy po swojemu: jakie części ciała można trafić (`Limb`), ile życia zabiera
  trafienie w każdą z nich, co mówi pasek u góry i kiedy walka się kończy. `Expedition`, `Fray` i kompani znają tylko ją.
- `Lair` to lista legowisk: kształt areny, kraina i słowo w komendzie. Która sala jest legowiskiem, wynika z krainy (`Lair.of`).
- `DuelFight` prowadzi walkę co tick, bez Bukkit: kolejność ciosów, progi życia, przy których boss robi popis, ogłuszenie po
  udanym popisie, znaki na podłodze. Boss dokłada swoje ciosy i popisy.
- `DuelMotion` płynnie przechodzi z ruchu w ruch (kto lata, ten przechyla się przez `pitch` i `roll`), `DuelBody` pokazuje
  ciało i płyty, które na nim rosną, `DuelProps` rysuje czerwone pola i obrazki, a `DuelStage` spina to z grą: zadaje
  obrażenia, liczy trafienia, odsuwa gracza od ciała.
- Popisy (życie bossa stoi, dopóki trwają) mają jedno rozwiązanie i nie da się ich przeturlać (`Blow.dodge`). Po udanym popisie
  boss leży ogłuszony i wtedy zadaje się najwięcej.
- Łapa, pięść albo głowa, która utknęła, świeci na złoto i przyjmuje trafienia razy 1,5.
- Kto wejdzie w głowę, łapę albo ramię, tego gra wypycha na bok (`DuelStage.solids`), a przy ścianie wzdłuż niej
  (`Lair.along`), żeby kamera nie była w środku modelu.
- Testy grają w to na sucho (`WyrmFightTest`, `KragorFightTest`, `VeyraFightTest`, `WarlordFightTest`, `LancerFightTest`,
  `EmperorFightTest`, `MatronFightTest`, `VixenFightTest`, `CitadelFightTest`, `NoxFightTest`): kto robi to, o co prosi
  popis, ma wyjść cały, kto stoi w miejscu, ma oberwać.
- Po wygranej w lochu sala czeka, aż boss skończy upadać (`Duel.over`), dopiero potem pokazuje wynik.

### Jak dodać następnego

1. Wpis w `Lair` i w `Wilds.Shape`, klasa układająca bloki (jak `FrostLair`, `CraterLair`, `SummitLair`, `CampLair`,
   `CourtLair`, `ReefLair`, `GladeLair`, `ShrineLair`, `CavernLair`, `RuinsLair`). Potem przesunąć `Vault.ORIGIN`.
2. `<Boss>Fight` (zasady i liczby trudności), `<Boss>Motion` (ruch), `<Boss>Props` (rzeczy na arenie), `<Boss>Stage`
   (dźwięki, iskry, gdzie ciało jest twarde). Dopisać go w `Duel.in` i `Duel.feats`; komenda powstaje sama.
3. Model w `resourcepack/` na wzór `legendy_crater.py`; `legendy_giants.py` ma skóry 64 × 64 dla kolosów.
4. Boss, który chodzi po arenie, a nie stoi na jej skraju: wzorem są Król Goblinów i Avar. Trafia się w całe ciało, a nie w
   jego części (`DuelStage.whole`). `FootFight` umie chodzić, krążyć wokół gracza i omijać to, co stoi na arenie, `FootMotion`
   stawia mu nogi na ziemi i trzyma broń w dłoniach, `FallingColumn` to pień albo obelisk, który można powalić, a `LooseProps`
   to rzeczy, które odpadają i leżą. Wielkie zwierzę na sześciu nogach, które bije się po szczypcach i po głowie, to Koronowany
   Krab. Bossa, który stoi pośrodku i sięga daleko pnączami, a po podłodze coś się od niego rozrasta, ma za wzór Matka
   Zarodników (`Vine` to pnącze z pięścią na końcu, `Mold` to plama na podłodze, `Carpet` pokazuje ją blokami tylko graczom).
   Bossa, który znika i pojawia się gdzie indziej, ma za wzór Kitsune. Rzecz, w którą też można uderzyć, choć to nie on, to
   `Limb.riddle`: kompani w nią nie celują i nie zepsują graczowi zagadki. Bossa z luźnych kawałków, które nie są ze sobą
   połączone, i promienie światła ma za wzór Geodowy Strażnik (`CitadelMotion.Stone`, `CitadelProps.Beam`). Niebo nad areną,
   które bierze udział w walce, i pomocników bossa, którzy biją razem z nim, ma za wzór Nox (`NoxSky`, `NoxFaces`).
5. Bardzo mocny gracz przechodzi od popisu do popisu i prawie nie widzi zwykłych ciosów. `DuelFight.between` mówi, ile ich
   ma być między popisami co najmniej (na razie używają tego Geodowy Strażnik i Nox: jeden).

### Skeld, Smok Szronu

- Wisi na skraju przepaści (`FrostLair`). Zwykłe ciosy: łapa w ziemię, zamach łapą wzdłuż krawędzi, kłapnięcie, odłamki z góry.
  Głowy uniesionej nad areną nie da się trafić. Liczby do strojenia trudności są w `WyrmFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Lodowy Oddech | 80% | schować się za głazem, który spadł | 34 |
| Przemiana i Lodowy Pancerz | 50% | rozbić trzy serca w 16 sekund | wybuch na całą arenę (40) i smok odzyskuje 6% życia |
| Zamieć | 32% | stać przy ognisku i uciec, gdy smok nad nim przelatuje | 5 co pół sekundy, przelot 26 |
| Lawina | 14% | stanąć w przerwie w ścianie śniegu | 26 za każdą falę |

- Długą szyję ustawia `Stance.reach`: mówi, gdzie ma być głowa, a `Rig` sam wygina ogniwa szyi.
- W zamieci gracz widzi na 15 kratek, więc ogniska i nadlatujący smok mają świecący obrys (`DuelBody.loom`), bo obrys widać
  też w ciemności. Serca pancerza mają złoty obrys, jak wszystko, co trzeba uderzyć.
- Gra oświetla przedmioty z góry, więc pionowa ściana ze śniegu jest szara. Dlatego lawina ma pochylone, malowane płaty
  (`WyrmProps.LEANS`), a promień zionięcia składa się z arkuszy ustawionych pod kątem.
- Modele, skóry i tabelę kości robi `resourcepack/legendy_lair.py`.

### Kragor, Żywy Wulkan

- Stoi po pas w zatoce lawy, arena otacza go podkową (`CraterLair`). Zwykłe ciosy: pięść w skałę, obie pięści i fala ognia,
  którą trzeba przeskoczyć, klaśnięcie obiema rękami wzdłuż zatoki, małe bomby z wulkanu na plecach. Od drugiej fazy skała za
  pięścią pęka i bucha z niej ogień, a fale ognia są dwie. Liczby do strojenia trudności są w `KragorFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Deszcz bomb | 80% i 14% | stanąć w zielonym świetle, cztery razy, za każdym razem gdzie indziej | 26 za każdą salwę |
| Skorupa | 50% | stanąć na złotym pęknięciu, żeby uderzył w nie pięścią, i odskoczyć; tak trzy razy w 22 sekundy | wybuch na całą arenę (40) i 6% życia dla niego |
| Lawa rośnie | 32% | wskoczyć na kolumnę i skakać dalej, zanim zatonie | 10 za każde oparzenie, 26 za cios w kolumnę |

- Kolumny są na czas popisu prawdziwymi blokami (`POLISHED_BASALT`), bo tylko na blokach da się stać. Modele widać, gdy rosną
  i toną. Przerwa między kolumnami to najwyżej dwie kratki, zawsze jest dokąd skoczyć (`KragorFight.LEAP`, `whole`).
- Kolumna, w którą zaraz uderzy, świeci na czerwono dookoła (`crater_alarm`), kruszy się i trzeszczy coraz wyżej.
- Kompani chodzą po powierzchni lawy (`Duel.surface`), a leżący partner jest przenoszony na najbliższą kolumnę.
- Modele, skóry i tabelę kości robi `resourcepack/legendy_crater.py`.

### Veyra, Smok Burzy

- Lata. Arena to okrągły szczyt wyspy nad morzem chmur (`SummitLair`), a ona siada na krawędzi w jednym z ośmiu miejsc
  (`VeyraFight.perch`) i co kilka ciosów przenosi się na inne, bliżej gracza. Wszystkie jej ciosy liczą się od miejsca, w którym
  siedzi: `aside` w bok, `ahead` w głąb areny.
- Zwykłe ciosy: trzy dziobnięcia (po ostatnim dziób więźnie), skrzydło położone na arenie, pióra wbite w posadzkę i piorun,
  który po nich skacze, nurkowanie z lądowaniem na graczu. Od drugiej fazy po bokach leżącego skrzydła biją pioruny. Liczby
  do strojenia trudności są w `VeyraFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Huragan | 80% i 14% | biec pod wiatr od skały do skały i stać w zielonym polu za skałą, gdy idzie podmuch (trzy, przy 14% cztery) | 24 za każdy podmuch, 6 co pół sekundy przy krawędzi pod prądem |
| Piorun | 50% | zaprowadzić kulę, która goni gracza, do trzech masztów w 26 sekund | 18 za dotknięcie kuli; po czasie wybuch na całą arenę (40) i 6% życia dla niej |
| Przelot | 32% | zejść ze świecącego pasa, cztery razy; przy dwóch ostatnich piorun tnie w poprzek | 26 za przelot, 5 co pół sekundy na pasie, który jeszcze się iskrzy |

- Wiatr dodaje prędkość tylko temu, kto stoi na ziemi i nie jest za skałą (`VeyraStage.storm`). Marsz pod wiatr wystarcza,
  żeby zdążyć za następną skałę, a gdy żadnej nie ma w zasięgu, spada nowa (`VeyraFight.offers`).
- Kula pioruna jest ciężka: skręca powoli (`AGILE`), więc da się ją obejść i ustawić maszt między nią a sobą. We dwóch każdy ma
  swoją.
- W locie ruch jest krzywą z prędkością na obu końcach (`VeyraMotion.Curve`), dlatego skok, krążenie i lądowanie łączą się bez
  szarpnięcia. Pilnuje tego `VeyraMotionTest`: żadna część ciała nie skacze, dziób, skrzydło i szpony trafiają tam, gdzie boli.
- Burza przynosi zmierzch, a piorun noc, która zostaje do końca walki. Gdy Veyra spada w chmury, wraca dzień.
- Modele, skóry i tabelę kości robi `resourcepack/legendy_summit.py`.

### Król Goblinów

- Chodzi po placu swojego obozu wojennego (`CampLair`): okrągła palisada, tron nad bramą i cztery stare pnie (`Lair.TRUNKS`).
  Jest trzy razy wyższy od gracza, walczy toporem i rogami.
- Zwykłe ciosy: dwa uderzenia toporem w ziemię (w drugiej fazie trzy), zamach dookoła, krótka szarża, skok na gracza, bomby
  z zapalonym lontem. Od drugiej fazy także wirujący topór, a po każdym skoku fala po ziemi. Kto stanie za pniem, ten sprawi,
  że szarża i wirujący topór skończą się w pniu. Liczby do strojenia trudności są w `WarlordFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Szarża | 80%, w drugiej fazie przy 14% dwa razy | stanąć przed pniem i odskoczyć, żeby wbił w niego rogi | 26 za stratowanie, 18 za padający pień; gdy nic go nie zatrzyma, wybuch na cały plac (40) i 6% życia dla niego |
| Bębny wojenne | 50% | przeskakiwać fale i rozbić trzy bębny w 23 sekundy | 10 za falę; po czasie wybuch na cały plac (40) i 6% życia dla niego |
| Katapulty | 32% | stawać tam, gdzie głazy właśnie spadły, siedem razy | 24 za każdą salwę |

- Topór w ziemi i rogi w pniu świecą na złoto i przyjmują trafienia razy 1,5. Poza tym skóra jest gruba: razy 0,75.
- Pień, w który wbiegnie podczas popisu, pada w stronę, w którą biegł (`WarlordFight.Trunk.crushes`). Pnie są prawdziwymi
  blokami. Gdy pień pada, bloki znikają, a po walce plac wraca do dawnego kształtu (`WarlordStage`).
- Szarża idzie przez miejsce, w którym stoi gracz, i nigdy nie ociera się o pień: albo w niego trafia, albo go mija (`heads`).
- W samouczku (`lesson`) król ma tylko jeden popis, szarżę, i nie ma drugiej fazy.
- Gobliny na palisadzie, dobosze i strażnicy z tarczami to modele, które tylko grają swoją scenę (`WarlordProps`).
- Ruchu pilnuje `WarlordMotionTest`: żadna kość nie skacze, stopy stoją na ziemi, topór spada na czerwone pole, rogi sięgają pnia.
- Modele, skóry i tabelę kości robi `resourcepack/legendy_camp.py`.

### Avar, Złota Lanca

- Szybki szermierz na dziedzińcu świątyni słońca (`CourtLair`): kwadrat ze ściętymi rogami, cztery obeliski
  (`Lair.OBELISKS`), schody i ciemna brama za cokołem, na którym stoi jako posąg, dopóki nikt nie wejdzie.
- Zwykłe ciosy: trzy pchnięcia lancą przez całą arenę, za każdym razem tam, gdzie stoi gracz (po ostatnim lanca więźnie),
  lanca dookoła i zaraz potem trzonkiem w ziemię (raz bezpiecznie jest przy nim, a raz dalej od niego), wachlarz pięciu
  promieni, skok pod samo słońce i lądowanie na graczu. W drugiej fazie unosi się nad ziemią, a z jego skrzydeł sypią się
  świetliste pióra. Pchnięcia i promienie kończą się na obelisku. Kto za nim stanie, jest bezpieczny. Liczby do strojenia
  trudności są w `LancerFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Burza piaskowa | 80%, w drugiej fazie przy 14% | stać na zielonym pasie, gdy przechodzi ściana piasku (trzy razy, przy 14% cztery) | 26 za każdą ścianę, 10 co 0,6 sekundy przy samym Avarze |
| Lustra | 50% | postać chwilę przy każdym z trzech luster, aż się obróci, w 22 sekundy | 18 za promień, który leci w gracza co 2 sekundy; po czasie wybuch na całą arenę (40) i 6% życia dla niego |
| Promień słońca | 32% | biec w cieniu obelisków przed promieniem, który okrąża arenę trzy razy | 32 za promień, 10 co 0,6 sekundy przy samym Avarze, 18 za padający obelisk |

- Lanca w kamieniu świeci na złoto i przyjmuje trafienia razy 1,5. Poza tym osłania go pancerz: razy 0,75.
- Obelisk, który osłonił kogoś przed promieniem słońca, pęka i pada na zewnątrz (`LancerFight.Obelisk.crushes`). Cień
  każdego działa więc tylko raz. Obeliski są prawdziwymi blokami, a po walce wracają na swoje miejsca (`LancerStage`).
- Przerwa w ścianie piasku jest zawsze tam, dokąd da się dojść piechotą, i nigdy w cieniu obelisku (`LancerFight.gap`). We
  dwóch każdy ma swoją przerwę i swój promień przy lustrach.
- Między ciosami krąży wokół gracza z wycelowaną lancą i omija obeliski (`FootFight.rounds`). Pchnięcie nigdy nie ociera się
  o obelisk: albo w niego trafia, albo go mija (`LancerFight.thrust`).
- Ruchu pilnuje `LancerMotionTest`: żadna kość nie skacze, grot lancy idzie środkiem czerwonego pasa i wbija się w podstawę
  obelisku, promień słońca wychodzi z grotu, a gdy Avar znów jest z kamienia, nic się nie rusza.
- Modele, skóry i tabelę kości robi `resourcepack/legendy_court.py`.

### Koronowany Krab

- Ostatni król zatopionego miasta, 12 kratek od nogi do nogi. Chodzi po plaży w zatoce (`ReefLair`): na północy laguna z wielką
  muszlą i kolumnami pałacu, na zachodzie wrak, na wschodzie korale jak stoły, a w piasku sześć gejzerów
  (`EmperorFight.VENTS`). Do kogoś daleko biegnie bokiem, a z bliska krąży przodem do niego.
- Zwykłe ciosy: szczypce, które zamykają się za plecami gracza (bezpiecznie jest tuż przy krabie), obie szczypce w piasek, po
  których biją trzy najbliższe gejzery, bieg bokiem przez całą plażę dwa razy, polowanie pod piaskiem, gdy widać samą koronę.
  W drugiej fazie biegnie trzy razy, zamknięte szczypce przyciągają do niego wszystko, co było w środku, po uderzeniu rozlewa
  się fala do przeskoczenia, a z pyska lecą bańki, które płyną za graczem. Liczby do strojenia trudności są w `EmperorFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Przypływ | 80%, w drugiej fazie przy 14% | wskoczyć na skałę, zanim przyjdzie fala, a przed następną przebiec na inną (trzy fale, przy 14% cztery) | 26 za każdą falę |
| Skorupa | 50% | stanąć tak, żeby krab wlazł za graczem na złoty gejzer, dwa razy w 23 sekundy | 14 za jego podskok, 16 za gejzer; po czasie wybuch na całą plażę (40) i 6% życia dla niego |
| Wir | 32% | biec pod prąd przez 12 sekund i omijać to, co niesie woda | 14 za beczkę, wrak albo minę, 18 za szczypce w środku wiru |

- Szczypce w piasku świecą na złoto i przyjmują trafienia razy 1,5, tak samo głowa, gdy zasapany wychodzi spod ziemi. Poza tym
  osłania go pancerz: razy 0,75. Drugi gejzer przewraca go na plecy i to jest najlepsza chwila: razy 1,6.
- Skały przypływu są na czas popisu prawdziwymi blokami, bo tylko na blokach da się stać. Skała, która rośnie, odsuwa od siebie
  graczy (`SPREADS`), a po fali pęka. Całych skał jest zawsze o jedną więcej niż graczy, a z pękniętej do następnej jest
  najwyżej 11,5 kratki (`EmperorFight.grow`, `NEXT`).
- Woda w wirze ciągnie słabiej, niż gracz idzie (`flowsX`, `flowsZ`), więc na wszystkie trzy popisy wystarcza samo chodzenie.
  Przy brzegu ciągnie mocniej (`SHORE`, `UNDERTOW`), żeby nikt nie przeczekał wiru z dala od wraków.
- Sześć nóg stawia `PlantedFeet`: trzy stoją, trzy idą, a stopa na piasku się nie ślizga. Kolana nad grzbietem to
  `Stance.knees`.
- Żeby kamera nie wpadała w model, przed biegiem trzyma szczypce wysoko nad graczem, a pod piaskiem chowa także koronę, gdy
  ktoś jest blisko (`EmperorMotion.seeks`, `hides`).
- Fala to `bay_wave`, czyli fala Nereusa bez ścianek od spodu (duże przezroczyste płaty gra układa po ich środkach i tył
  rysował się na przodzie), i płat wody za nią, który zalewa plażę i wraca do morza (`EmperorProps.Surf`). Ostatnia zabiera
  go po walce, a na piasku zostaje korona.
- Ruchu pilnuje `EmperorMotionTest`: żadna kość nie skacze, szczypce trafiają w czerwone pola, stopy się nie ślizgają.
- Modele, skóry i tabelę kości robi `resourcepack/legendy_bay.py`.

### Matka Zarodników

- Muchomor wysoki na 13 kratek z twarzą kobiety, zapuścił korzenie na środku polany (`GladeLair`). Dookoła stoi sześć grzybów
  jak parasole (`Lair.PARASOLS`), przy brzegu sześć źródełek (`MatronFight.SPRINGS`), a na północy martwe drzewo z wodospadem.
  Na początku śpi w jaju, które pęka.
- Zwykłe ciosy: pięści-muchomory na pnączach (dwa, w drugiej fazie trzy razy; ostatnia więźnie w ziemi), kaszel w pasie, który
  się rozszerza (w drugiej fazie dwa razy), kolce z korzeni wokół niej i czarci krąg. W drugiej fazie kolce idą trzema
  pierścieniami na zewnątrz, a czarci krąg po wybuchu w środku wybucha jeszcze raz wokół, więc trzeba wrócić do środka.
- Jej córki skaczą z kapelusza, zakopują się i rozrasta się wokół nich grzybnia (najwyżej 5,2 kratki). Parzy ona po 5 tickach
  stania. Rozbita córka zabiera swoją grzybnię ze sobą, a przed każdym popisem i w chwili przemiany grzybnia usycha sama.
  Liczby do strojenia trudności są w `MatronFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Deszcz zarodników | 80%, w drugiej fazie przy 14% | stać pod otwartym kapeluszem; ten, który kogoś osłonił, składa się na następną ulewę; w ostatniej składają się wszystkie i sucho jest tylko pod jej własnym (trzy ulewy, przy 14% cztery) | 8 co pół sekundy |
| Korzenie | 50% | przeciąć cztery złote węzły w 26 sekund; przecięty odrasta po 17 | po czasie wybuch na całą polanę (40) i 6% życia dla niej; purchawki pod nogami po 12 |
| Zaraza | 32% | zanieść zarodnik do źródła, które tryska, trzy razy (we dwóch cztery) | 30 dla chorego, 15 dla kogoś obok i 2% życia dla niej |

- Pięść w ziemi i zakasłana głowa świecą na złoto i przyjmują trafienia razy 1,5. Poza tym pień jest twardy: razy 0,75. Po
  przecięciu korzeni leży zwiędła i wtedy przyjmuje najwięcej, razy 1,6, a zaraz potem rozkwita w drugą fazę.
- Do źródła jest zawsze tyle czasu, ile trwa droga zwykłym krokiem dookoła grzybni, i jeszcze trochę (`Mold.ways`). Gdyby
  grzybnia kogoś zamknęła, usycha. Za chorym rośnie smuga nowej.
- Kapelusze parasoli to prawdziwe bloki, dopóki są otwarte, a gdy się składają, zastępuje je model `glade_cap`
  (`GladeRain.Cap`). Dwóch północnych po wygranej nie ma, bo tam stają portale. Odbudowuje je następna walka.
- Grzybnia i kwiaty na końcu są tylko u graczy (`Carpet`, `sendMultiBlockChange`), na serwerze nic się nie zmienia.
- Dwa pnącza to łańcuchy po 11 ogniw liczone w `Vine`, a kapelusz składa się z ośmiu płatów (`MatronMotion`).
- Ruchu pilnuje `MatronMotionTest`: żadna kość nie skacze, pięści trafiają w czerwone pola.
- Modele, skóry i tabelę kości robi `resourcepack/legendy_glade.py`.

### Jadeitowa Kitsune

- Lisica z dziewięcioma ogonami, wysoka na 4 kratki w kłębie, a z uszami prawie na 8. Mieszka w nocnej świątyni w
  bambusowym gaju i walczy na jej żwirowym dziedzińcu (`ShrineLair`). Dookoła stoi sześć czerwonych bram
  (`VixenFight.GATEWAYS`): na belce północnej, najwyższej, czeka na graczy, a w drugiej fazie wybiega z nich wszystkich.
- Zwykłe ciosy: skok z liści (w drugiej fazie dwa pod rząd), ogony bijące w pięć pasów, między którymi się staje (w drugiej
  fazie zaraz potem w cztery następne), wir, talizmany z jedną przerwą (w drugiej fazie dwa kręgi po kolei) i, tylko w
  drugiej fazie, bieg przez bramy razem z odbiciami. Zaczyna zawsze od skoku, a po przemianie od bram, bo te ciosy sięgają
  każdego. Reszta ma w każdej walce inną kolejność (`VixenFight.choose`). Liczby do strojenia trudności są w `VixenFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Dziewięć odbić | 80%, w drugiej fazie przy 14% | uderzyć lisicę, która rzuca cień, trzy razy; za drugim razem księżyc świeci tylko co jakiś czas, za trzecim lisice zamieniają się miejscami | 16 za fałszywą, 30, gdy minie czas; po trzech nieudanych 3% życia dla niej |
| Straż ogni | 50% | przebiec przez dziewięć ogników w 27 sekund | 12 za krąg ognia, który trzeba przeskoczyć; po czasie wybuch na cały dziedziniec (40) i 6% życia dla niej |
| Taniec lampionów | 32% | przebiec pod lampionami w tej kolejności, w jakiej je zapaliła, najpierw po trzech, potem po pięciu | 14 za zły, 30, gdy minie czas; po dwóch nieudanych 3% życia dla niej |

- Po każdym zwykłym ciosie traci dech na około 2,5 sekundy, świeci na złoto i przyjmuje trafienia razy 1,5. Po odbiciach i po tańcu
  jest oszołomiona, też razy 1,5, a po zgaszeniu ogników razy 1,6, i zaraz potem staje w płomieniach.
- Odbicia to nie ona, tylko `VixenFight.Fox`: siedzą, ruszają się tak samo jak ona i różnią się wyłącznie cieniem, który jest
  osobnym modelem (`shrine_shadow`), bo obiekty z modeli same cienia nie rzucają. Pilnuje tego `VixenMotionTest`. Jeden
  zamach, który dosięga prawdziwej i fałszywej, trafia prawdziwą.
- Kto zgubi się w tańcu, temu po 5,5 sekundy podpowiada następny lampion. Lisica patrzy wtedy na niego ze swojej bramy.
- Ogony liczy `VixenMotion.tails`: każdy to trzy ogniwa, które płyną za sobą, a to, co wpadłoby pod podłogę, kładzie się na
  niej (`lies`). Ogony leżące na ziemi nie wypychają gracza, wyższe tak (`VixenStage.solids`).
- Noc, księżyc i świt na końcu są tylko u graczy (`DuelStage.turns`). Po walce każdy dostaje z powrotem swoją porę dnia.
- Ruchu pilnuje `VixenMotionTest`: żadna kość nie skacze i nie wchodzi w podłogę, ogony leżą na czerwonych pasach dokładnie
  wtedy, gdy zadają obrażenia.
- Modele, skóry i tabele kości robi `resourcepack/legendy_shrine.py`. Druga postać to te same modele w innych kolorach.

### Geodowy Strażnik

- Kula o średnicy prawie 6 kratek, a po otwarciu latająca twierdza wysoka na 12. Mieszka w jaskini wewnątrz geody
  (`CavernLair`), w której dookoła stoi dwanaście kryształów (`CitadelFight.PRISMS`). Nie ma nóg ani stawów: rusza się każdy
  kawałek osobno (`CitadelMotion.Stone`), a kto patrzy, ten widzi, że to jedna skorupa, która się zamyka i otwiera.
- Zamkniętego nic nie rani. Otwarty przyjmuje trafienia normalnie, gdy strzela, a gdy skorupy krążą wokół niego, o jedną
  czwartą słabiej.
- Zwykłe ciosy: toczenie się i odbijanie od ścian (w drugiej fazie o jedno odbicie więcej), oko z promieniem przy ziemi, który się
  przeskakuje (w drugiej fazie wraca), salwy z dział na przemian w sąsiednie pasy (trzy, potem pięć), pięści i kryształy,
  które wybuchają jak gwiazdy (trzy, potem cztery) i, tylko w drugiej fazie, krzyż z czterech promieni. Zaczyna zawsze od
  toczenia, a po przemianie od krzyża, bo te ciosy sięgają każdego. Reszta ma w każdej walce inną kolejność
  (`CitadelFight.choose`), a między popisami jest zawsze co najmniej jeden zwykły cios (`between`). Liczby do strojenia
  trudności są w `CitadelFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Labirynt promieni | 80%, w drugiej fazie przy 14% | stanąć między pasami, zanim zapłoną, trzy razy; za każdym razem droga promienia ma o jeden odcinek więcej | 26 za pas, 10 za wejście w to, co jeszcze płonie; na koniec spada: 22 na środku i 12 za krąg, który trzeba przeskoczyć |
| Geoda | 50% | rozbić trzy kryształy w tej kolejności, w jakiej grały, w 26 sekund | 14 za zły i pieśń od nowa, 16 za strzał ze szczeliny; po czasie wybuch na całą jaskinię (40) i 6% życia dla niego |
| Zawał | 32% | uskakiwać przed kolcami ze stropu, a przed strzałem z działa stanąć za kolcem, trzy razy | 20 za kolec, 34 za strzał |

- Po każdym zwykłym ciosie stygnie przez około 2,5 sekundy, świeci na złoto i przyjmuje trafienia razy 1,5. Po Labiryncie i po
  Zawale jest pęknięty, też razy 1,5, a po Geodzie razy 1,6, i zaraz potem wybucha mu skorupa: zaczyna się druga faza.
- Promień oka i krzyż ranią tylko wtedy, gdy się kręcą. Gdy stają, żeby zawrócić, są cienkie jak na początku i nic nie robią
  (`CitadelFight.waits`). Blisko bossa promień idzie wolno, więc gra wybacza tam trochę więcej (`spares`). Tych dwóch ciosów
  nie zatrzymuje mróz kompanów (`DuelFight.steady`): promień, który staje w pół obrotu i nagle rusza, byłby nie do
  przeskoczenia. Dopóki trzeba skakać, u każdego wielkiego bossa ciosy gracza nie szarpią go też do przodu
  (`Duel.leaping`), bo ściągałyby go z powietrza prosto w promień albo w falę.
- Drogę promienia układa `CitadelFight.weaves`: idzie przez miejsca, w których stoją gracze, i zostawia każdemu miejsce, do
  którego zdąży dojść.
- Kryształ w Geodzie to `Limb.riddle`. Trafienie liczy się jako część życia całego bossa, więc kryształ ma go tyle, ile mówi
  `CitadelStage.TOUGH`. Kto właśnie rozbił dobry i zahaczy o następny, temu gra to wybacza.
- Zielone światło pokazuje, gdzie stanąć za kolcem. W to miejsce nic nie spada, bo czerwone i zielone w jednym miejscu
  mówiłyby dwie rzeczy naraz (`CitadelFight.spike`).
- Wszystkie promienie rysuje jedno miejsce (`CitadelProps`): co tick powstaje lista promieni, które mają być widoczne, a
  istniejące przesuwają się do nich. Każdy to dwa modele: poświata i jasna nitka w środku.
- W pierwszej fazie w jaskini jest dzień, w drugiej noc, a po wygranej znowu dzień, tylko u graczy (`DuelStage.turns`).
- Ruchu pilnuje `CitadelMotionTest`: żaden kawałek nie skacze, oko jest tam, gdzie zaczyna się jego promień, a działa stoją
  naprzeciwko swoich pasów.
- Modele i tabele kości robi `resourcepack/legendy_citadel.py`. Druga postać to te same modele w innych kolorach.

### Nox, Skoczek Cienia

- Zabójca wysoki na około 7 kratek, w płaszczu z nocnego nieba. Mieszka w ruinach, które wiszą w kosmosie (`RuinsLair`): na
  posadzce jest ośmioramienna gwiazda, na północy stoi kamienny sierp księżyca, a na brzegu trzy znicze (`Lair.HEARTHS`),
  które są z bloków i zostają na całą walkę.
- Znika w posadzce (`NoxFight.gone`) i wyrasta z niej gdzie indziej (`back`). Schowanego nic nie rani i nikogo nie wypycha,
  a na podłodze widać plamę, która sunie tam, gdzie wstanie (`NoxProps.pool`).
- Zwykłe ciosy: cięcie zza pleców (w drugiej fazie trzy pod rząd), wachlarz noży, który wbija się w posadzkę i wraca (pięć
  noży, potem siedem i jeszcze jeden rzut), sierpy księżyca do przeskoczenia (trzy, potem pięć), gwiazda z pięciu cięć, w
  której bezpieczny jest środek, a na koniec tylko on nie (w drugiej fazie dwie gwiazdy) i, tylko w drugiej fazie,
  szachownica: cztery razy zapadają się inne pola. Zaczyna zawsze od cięcia zza pleców, a po przemianie od szachownicy, bo te
  ciosy sięgają każdego. Reszta ma w każdej walce inną kolejność (`NoxFight.choose`), a między popisami jest zawsze co
  najmniej jeden zwykły cios (`between`). Liczby do strojenia trudności są w `NoxFight`.

| Popis | Przy życiu | Co zrobić | Kara |
| --- | --- | --- | --- |
| Ciemnica | 80%, w drugiej fazie przy 14% | trzymać się światła gwiazdy, która wędruje, i schodzić z drogi jego skoków | 14 co sekundę w ciemności, 18 za skok; gdy na koniec nikogo nie ma w świetle, gwiazda gaśnie: 30 i 3% życia dla niego |
| Znicze | 50% | zanieść płomień ze środka do trzech zniczy w 32 sekundy | dotknięty cieniem gasi płomień: 10, a jego skokiem 16; po czasie noc spada na całą arenę: 40 i 6% życia dla niego |
| Oko nocy | 32% | trzy razy zwabić promień na filar, stojąc za nim, i odejść, zanim filar pęknie | 6 co pół sekundy w promieniu, 16 za wybuch filaru; po pięciu spojrzeniach oko pali wszystko: 36 i 3% życia dla niego |

- Po każdym zwykłym ciosie przez około 2,5 sekundy nie ma sił, świeci na złoto i przyjmuje trafienia razy 1,5. Po Ciemnicy i po
  Oku nocy klęczy oślepiony, też razy 1,5, a po Zniczach razy 1,6, i zaraz potem zaczyna się druga faza.
- Droga gwiazdy w Ciemnicy jest ustalona od początku (`NoxFight.wanders`), żeby skok mógł iść przez miejsce, w którym
  gwiazda dopiero będzie. Podczas ostrzeżenia prawie stoi, a między skokami idzie wolniej niż gracz. Ciemność to zwykły efekt
  gry (`DARKNESS`), w którym widać na jakieś 15 kratek, dlatego oczy, które się w niej zapalają, mają obrys.
- W Zniczach cień goni tego, kto niesie płomień, ale nie wchodzi tam, gdzie jest jasno: do ogniska na środku i do zniczy,
  które już płoną (`NoxFight.glows`). Ogień można wziąć także z nich. Kto niesie płomień, ma nad głową światełko, a zielony
  słup pokazuje, dokąd iść.
- Promień oka sunie wolniej, niż gracz chodzi. Filar zatrzymuje go tylko wtedy, gdy ktoś się za nim chowa
  (`NoxFight.shades`), po innych promień się po prostu ześlizguje. Zielony pas za filarem pokazuje, dokąd promień nie sięga.
- Słońce, księżyc, korona i oko to modele zawieszone nad areną (`NoxSky`). Pora dnia u graczy zmienia się razem z nimi
  (`DuelStage.turns`), a po wygranej wraca dzień.
- Dwie pozostałe twarze (`NoxFaces`) nie mają własnego życia ani miejsca w zasadach walki poza numerem przy ciosie (`who`).
  Nie da się w nie trafić, ale wypychają gracza jak on sam.
- Ruchu pilnuje `NoxMotionTest`: sztylety są na czerwonym polu w ticku ciosu, a nic nie skacze poza tym, gdy jest schowany.
- Modele, skóry i tabele kości robi `resourcepack/legendy_eclipse.py`. Druga postać (`eclipse_fury`) to te same modele w innych
  kolorach, więc obie mają te same kości.

### O czym pamiętać

- Zmiana modeli albo obrazków wymaga wgrania paczki.
- Model, który stoi w miejscu (gobliny na palisadzie, katapulty), dostaje pudełko (`DuelProps.within`). Bez niego gra rysuje go
  także wtedy, gdy gracz patrzy w inną stronę.
- Boss Rush, Wieża, Rajd i `/legendyadmin boss` pokazują na razie dawnych, małych bossów w okrągłej sali.
