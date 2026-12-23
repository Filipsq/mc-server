# Legendy: dźwięki walki i jajek (SFX)

Opis tego, co było, co jest teraz i jak to zmieniać. Dotyczy punktów 12–14 briefu Fiqa z 20.12.2026 (oraz dźwięków
jajek z punktu 8). Nikt z nas nie może tych dźwięków odsłuchać w chmurze, więc wszystko jest sprawdzone
**pomiarami** (głośność, długość, „jasność” brzmienia). Ostateczna ocena „na ucho” wymaga testu w grze.

## 1. Co zastaliśmy (audyt)

Było 130 plików OGG z jednego skryptu (`resourcepack/legendy_sfx.py`) i 347 zdarzeń dźwiękowych
(`legendy.bron.<broń>.<zdarzenie>` dla 20 broni plus 7 wspólnych). Pomiary starych plików pokazały:

| Problem | Liczby | Skutek w grze |
|---|---|---|
| Nierówna głośność | każdy plik miał ten sam szczyt (ok. −1 dBFS), ale najgłośniejsze 0,1 s wahało się od −6 do −21 dBFS, czyli 15 dB różnicy | pioruny (−19…−21) i trafienia włóczni / strzał (−17…−18) ledwo słyszalne, szumy żywiołów (−6…−9) za głośne |
| Za długie ogony | trafienie mieczem 1,24 s (90% energii dopiero po 0,89 s), ultimate czasu 3,3 s, ultimate'y żywiołów 1,5–2,5 s | przy szybkim combo trafienia nakładały się w „kaszę” |
| Bronie brzmiały podobnie | katana, miecz i wielki miecz miały **te same** dwa nagrania trafienia (środek widma 720 i 1860 Hz u wszystkich trzech); cztery rodziny dzieliły dźwięk dobycia broni; trafienie krytyczne było jednym wspólnym plikiem dla wszystkich broni | lekka katana i ciężki miecz uderzały tak samo |
| Trafienie krytyczne **zastępowało** zwykłe | grał tylko krótki „brzdęk” | krytyk brzmiał słabiej niż zwykły cios |
| Brak pudła i wariantów | zamach bez trafienia brzmiał tak samo jak z trafieniem; zdarzenia miały 1–2 pliki | powtarzalność |
| Szczyt zamachu nie w chwili trafienia | u części zamachów 83–107 ms zamiast ok. 50 ms | dźwięk spóźniony o 1 tick |
| Surowe nagrania wzorcowe na wierzchu | nagranie na poziomie 0,9, synteza 0,55 | w paczce były w praktyce cudze nagrania (licencja niepotwierdzona) |
| Słaby limit | najwyżej 6 dźwięków na tick **na cały pokój**, bez priorytetów | atak gracza mógł przepaść, bo wcześniej zagrał czyjś inny |
| Pomocnicy bez dźwięku | strzał pomocnika nie miał żadnego dźwięku | brak informacji zwrotnej |

## 2. Nowy system: pięć warstw

Każdy atak składa się z maksymalnie pięciu krótkich dźwięków puszczanych osobno (dzięki temu łączą się na wiele
sposobów i nie powtarzają):

| Warstwa | Co to jest | Kiedy gra | Skąd się bierze |
|---|---|---|---|
| 1 przygotowanie | odciągnięcie ostrza, skrzypienie cięciwy, zbieranie magii | na początku zamachu; **kończy się dokładnie w chwili wyprowadzenia ciosu** (plik jest przyspieszany / zwalniany i w razie potrzeby opóźniany do długości zamachu z `bronie.yml`) | rodzina broni |
| 2 ruch broni | świst zależny od wagi, strzał z łuku, rzucenie czaru | w chwili wyprowadzenia; szczyt ok. 50 ms później | rodzina broni |
| 3 kontakt | uderzenie zależne od materiału i wagi | **w tym samym ticku, w którym wchodzą obrażenia** | rodzina broni |
| 4 żywioł | charakterystyczny znak żywiołu | razem z kontaktem (umiejętności głośno, zwykłe ciosy cicho) | żywioł broni |
| 5 wybrzmienie | cichy „ogon” żywiołu | 2 ticki po trafieniu (tylko mocne ciosy i umiejętności) | żywioł broni |

Rodziny broni (warstwy 1–3): `blade_light` (katana, sztylety), `blade` (miecz), `blade_heavy` (wielki miecz,
kosa), `blunt` (młot), `pierce` (włócznia, trójząb), `bow` (łuk), `xbow` (kusza), `magic` (kostur, księga),
`fist` (rękawice). Każda broń ma dodatkowo własną wysokość (`pitch` w `bronie.yml`), więc np. katana i sztylety
z tej samej rodziny nie brzmią identycznie.

Żywioły (warstwy 4–5, umiejętności, ultimate'y), według briefu:

| Żywioł w grze | Brzmienie | Dźwięk Minecrafta dokładany przy umiejętności / ultimate |
|---|---|---|
| Lód | wysoki kryształowy ton, pękający lód, krótki podmuch | szkło / szkło nisko |
| Ogień (magma), Smoczy ogień (niżej) | ciężki basowy impakt, kruszenie skał, trzask ognia | blaze / wybuch, ryk smoka |
| Natura | szelest liści, powietrze, delikatny dzwonek | liście wiśni / liście azalii |
| Elektryczność (pioruny) | elektryczne trzaski, krótkie wyładowanie, odległy grzmot | uderzenie pioruna / grzmot |
| Kosmos (astral) | narastający ton, „rozcięcie przestrzeni”, magiczne echo | ametyst / beacon |
| Wiatr | podmuch i cienki gwizd | skrzydła fantoma / podmuch breeze |
| Ciemność, Cień (wyżej) | niski pomruk, wdech „do środka”, zapadnięcie w bas | wither / sonic boom, enderman |
| Ziemia | głuche uderzenie, tarcie kamienia, sypiący się gruz (bez ognia) | deepslate / wybuch nisko |
| Światło, Energia pierwotna (niżej) | jasny akord i migotanie | ametyst, beacon |
| Magia, Magia runiczna (niżej) | falujący ton i dzwony | stół do zaklęć / evoker, beacon |
| Woda | plusk, bąbelki, krople | wiadro / plusk |
| Technologia, Energia (wyżej) | „komputerowe” piknięcia, serwo, trzask | tłok, fajerwerk / wybuch |
| Karmazynowa energia | mokre rozdarcie i bicie serca | serce wardena |
| Czas | tykanie zegara, dźwięk puszczony od tyłu, gong | ametyst nisko / dzwon |

### Rozróżnione zdarzenia

| Zdarzenie | Co słychać |
|---|---|
| Zwykły zamach | warstwa 2 (`swing`, 3 warianty). Kolejne ciosy combo idą lekko w górę, ostatni (najmocniejszy) niżej i głośniej |
| Trafienie | warstwa 3 (`hit`, 3 warianty) + cichy żywioł. Ostatni cios combo i mocny atak: `hit_heavy` + wybrzmienie |
| Pudło | **tylko** miękkie „powietrze” (`miss`); żaden dźwięk trafienia nie gra, gdy nic nie zostało trafione |
| Trafienie krytyczne | zwykłe trafienie **plus** akcent `crit`: szklisty „ting” dla lekkich broni, basowe „łup” z metalem dla ciężkich (wielki miecz, kosa, młot) |
| Umiejętność | przygotowanie, przy wyprowadzeniu duży dźwięk żywiołu (`skill_1`, `skill_2`) i cichy ruch broni; przy trafieniu kontakt + głośny żywioł + wybrzmienie + dźwięk Minecrafta |
| Ultimate | ładowanie dopasowane do długości (`ultimate_charge_s / _m / _l`), `ultimate_release` + odległy dźwięk Minecrafta, `ultimate_impact` przy każdym trafieniu, `ultimate_end` |
| Pokonanie wroga | krótki akcent `legendy.walka.kill` (miękkie uderzenie i dwa szybkie rosnące tony, 3 warianty) |
| Strzał pomocnika | ciche „pyk” `legendy.walka.pomocnik`, wysokość zależna od żywiołu pomocnika |

Ataki wielokrotne (np. 14 trafień „Tańca cieni”): pierwsze trafienie gra w pełni, kolejne są o 30% cichsze,
bez wybrzmienia i z żywiołem co drugie, żeby długa umiejętność nie zamieniała się w hałas.

Przy często powtarzanych dźwiękach klient losuje jeden z 2–3 plików, a serwer dodatkowo zmienia wysokość o
±3–6% i głośność o ±8%.

### Ataki z własnymi nagraniami

**Wszystkie 20 broni** (prośba Fiqa z 22.12.2026) nie gra już dźwięków rodziny i żywiołu, tylko własne: każdy atak ma
swój wpis w `walka/dzwieki.yml`, a `bronie.yml` wskazuje go kluczem `sfx`. Warstwy opisane wyżej zostały dla broni,
której atak nie ma wpisu. Przykłady: młot kruszy kamień, sztylety szepczą, łuk gra nuty melodii, zegar tyka i staje.

| Takt (`beat`) | Kiedy gra | Przykład |
|---|---|---|
| `prepare` | start ataku, w miejscu, w którym gracz wtedy stał | młot szura po kamieniu, napinana cięciwa |
| `move` | broń rusza | |
| `contact` | cios spada, także w pustą ziemię | uderzenie młota kruszy skałę; `hit` wybiera, przy którym trafieniu |
| `hit` | **tylko** gdy wróg został trafiony | kość i metal, ostrze w ciele |
| `burst` | pocisk wybuchł | głaz się rozpada, wybuch rakiety |
| `turn` | pocisk odbił się od ściany albo zawraca | „ping” bełtu |
| `back` | rzucona broń wraca do dłoni (4 ticki przed chwytem) | plusk trójzębu, kosa |
| `stuck`, `spent` | pocisk skończył w ścianie albo w powietrzu | grot w kamieniu, gasnące światło |
| `leap` | atak przeskoczył na kolejnego wroga | przeskoki prądu, każdy wyżej |

- `start` ujemny przy `contact` (razem z `hit: 0`) = świst zaczyna się wcześniej i jest najgłośniejszy dokładnie przy
  ciosie.
- Pudło: młot dalej rozbija ziemię, ale dźwięku trafienia nie ma (test `SfxBookTest`).
- Każdy plik `resourcepack/audio/legendy/atak/*.ogg` (470 plików, 278 zdarzeń `legendy.atak.<broń>.<nazwa>`, po 11–17 na
  broń) jest zmiksowany z ujęć z generatora ElevenLabs (surowe w `resourcepack/audio/ataki_zrodla/`), nagrań
  wzorcowych Fiqa (cięcia mieczem, uderzenia, ogień) i syntezy (ostry początek, niskie „łup”, nuty i akordy).
- Młot i Miecz Feniksa są opisane w `legendy_attack_sfx.py`, każda następna broń w swoim `legendy_attack_sfx_<broń>.py`.
  Nazwa broni musi być na liście `APART` w `legendy_attack_sfx.py`, inaczej budowanie skasuje jej pliki.
- Własny atak gra bliżej, niż spada: od 6 bloków odległość liczy się tylko w jednej czwartej
  (`SfxPlan.ownDistance`). Gra nie odtwarza niczego dalej niż 16 bloków, więc wcześniej strzelec nie słyszał
  trafień ani wybuchu na drugim końcu sali. Dotyczy to wszystkich broni.
- Unik w pierwszym ticku ciosu i koniec walki ucinają dźwięk ataku (`Sfx.recall`).

Jak zmienić albo dodać dźwięk (z katalogu `resourcepack`, potrzebny ffmpeg):

    python3 legendy_attack_sfx.py --measure [folder z nagraniami wzorcowymi] [--only=<broń>]   # pliki i wpisy w sounds.json
    python3 legendy_attack_sfx.py --record                                                     # zamawia brakujące ujęcia (płatne)

Bez folderu z nagraniami Fiqa skrypt też zadziała, ale bronie stracą jego cięcia i uderzenia. Licencja tych nagrań nie
jest potwierdzona.

### Kompani

165 kompanów (od 23.12.2026) ma własne ataki, a w nich własne dźwięki. Kompan nie ma osobnego kompletu jak broń, bo byłoby
to ponad tysiąc nagrań. Jest jedna wspólna skrzynka klocków `kompan` (90 zdarzeń, 94 pliki): głosy zwierząt, stworków i
ludzi, żywioły, rzeczy. Atak bierze z niej i z dźwięków broni kilka klocków i zmienia im wysokość, więc mały i duży kompan
z tym samym głosem brzmią inaczej.

- Co i kiedy gra, jest w `pomocnicy/ataki/<grupa>.yml` pod `sounds` (`docs/legendy-ataki-kompanow.md`), nie w
  `walka/dzwieki.yml`.
- Nagrania są w `resourcepack/legendy_attack_sfx_kompan.py`; robi je to samo polecenie co bronie, z `--only=kompan`.
- Nie ma w nich nic z nagrań wzorcowych Fiqa.
- W limiterze atak kompana jest dla jego gracza jak własny (priorytet 1), a dla innych jak zwykły cudzy atak
  (priorytet 3). Małe strzały, które kompani oddają sami, zostają na priorytecie 4.

### Limiter (komfort i wydajność)

Każdy gracz ma własny licznik tego, ile dźwięku dostał w ostatnich 5 tickach (0,25 s). Nowy dźwięk gra w pełni,
ciszej albo wcale, zależnie od priorytetu:

| Priorytet | Co | Gra w pełni, gdy ostatnio było | Ciszej (×) do | Potem |
|---|---|---|---|---|
| 1 | własne ataki gracza | mniej niż 6,0 | ×0,6 zawsze | nigdy nie przepada |
| 2 | akcenty: krytyki, pokonania, ultimate'y, reakcje żywiołów (także cudze) | mniej niż 4,0 | ×0,6 do 6,5 | przepada |
| 3 | zwykłe ataki innych graczy (z góry ×0,7) | mniej niż 2,5 | ×0,5 do 4,5 | przepada |
| 4 | pomocnicy oraz przygotowania i wybrzmienia innych graczy | mniej niż 1,2 | ×0,5 do 2,4 | przepada |

Liczby to suma głośności (1,0 = jeden pełny dźwięk). Dodatkowo: najwyżej 14 cudzych dźwięków w 0,25 s i ten sam
dźwięk najwyżej raz na tick na gracza. Przykład: czterech pomocników strzela naraz, piąty gra ciszej, kolejni
milkną, ale atak gracza i krytyk dalej słychać.

## 3. Pliki i kod

| Co | Gdzie |
|---|---|
| Generator plików i zdarzeń | `resourcepack/legendy_sfx.py` |
| Pliki OGG (271 plików, 1,9 MB; mono, 44,1 kHz) | `resourcepack/audio/legendy/` |
| Zdarzenia (398 dla Legend) | `resourcepack/audio/sounds.json` (trafia do paczki przy `generator.py --zip-only`) |
| Które warstwy, jak głośno, kiedy (bez Bukkit, z testami) | `SfxPlan.java` |
| Ataki z własnymi nagraniami: wpisy i kod, który je czyta | `walka/dzwieki.yml`, `SfxBook.java` |
| Pliki tych ataków (470, 5,4 MB) i skrypty, które je miksują | `resourcepack/audio/legendy/atak/`, `resourcepack/legendy_attack_sfx.py`, `legendy_attack_sfx_<broń>.py` |
| Limiter (bez Bukkit, z testami) | `SfxLimiter.java` |
| Odtwarzanie | `Sfx.java`; `Fray.java` tylko woła `sfx.start / release / hit / miss / burst / kill / companion` |
| Testy | `SfxPlanTest`, `SfxBookTest`, `SfxLimiterTest`, `SfxPackTest` (każdy klucz z kodu jest w `sounds.json`, każdy plik istnieje, dźwięki Minecrafta istnieją w grze) |

Zdarzenia jednej broni (`legendy.bron.<broń>.…`): `equip`, `unequip`, `prep`, `swing`, `swing_heavy`, `hit`,
`hit_heavy`, `miss`, `crit`, `element`, `tail`, `skill_1`, `skill_2`, `ultimate_charge_s`, `ultimate_charge_m`,
`ultimate_charge_l`, `ultimate_release`, `ultimate_impact`, `ultimate_end`.
Wspólne (`legendy.walka.…`): `dash`, `kill`, `pomocnik`, `reakcja`, `poziom`, `odkrycie_start`, `odkrycie_blysk`,
`odkrycie_wielkie`. Jajka (`legendy.jajko.…`): patrz `docs/legendy-wylegarnia.md`.

Jak wygenerować od nowa (z katalogu `resourcepack`):

    python3 legendy_sfx.py [folder z nagraniami wzorcowymi]
    python3 legendy_sfx.py --measure [folder]      # to samo + tabele pomiarów jak niżej

Własne nagranie dla jednej broni: podmień wpis tej broni w `audio/sounds.json` (kod wtyczki zostaje bez zmian).
Nowa broń dostaje komplet zdarzeń sama, z rodziny (`kind`) i żywiołu (`element`) w `bronie.yml`.

Nagrania wzorcowe od Fiqa (`dzwieki-wzorce`) są teraz tylko cichą warstwą **pod** syntezą (poziom 0,25–0,35,
przestrojone, przycięte do 0,16–1,2 s i przefiltrowane), w 34 z 271 plików. Bez folderu z nagraniami skrypt robi
komplet z samej syntezy. Licencja tych nagrań nie została potwierdzona: jeśli ma to być pewne, wystarczy
wygenerować pliki bez folderu.

## 4. Pomiary

Wszystkie pliki mają tę samą głośność (najgłośniejsze 50 ms na −13 dBFS; celowo ciszej tylko
`jajko_podswietlenie` i `jajko_aktywacja`), szczyt najwyżej −1,0 dBFS (miękki ogranicznik, bez przesterowania).
Dźwięki walki mają do 1,5 s (zamachy 0,15–0,5 s, trafienia 0,1–0,4 s, wybrzmienia 0,5–0,9 s); dłuższe są tylko trzy
dźwięki ceremonii odkrycia broni (do 2,9 s), które nie grają w walce.

„Środek widma” mówi, czy dźwięk jest jasny (wysoka liczba) czy basowy (niska). Tabele pokazują, że rodziny i
żywioły naprawdę się różnią, np. zamach młota 166 Hz, miecza 4069 Hz, włóczni 6245 Hz.

Średni środek widma każdej warstwy:

| rodzina | przygotowanie Hz | ruch Hz | ruch ciężki Hz | trafienie Hz | trafienie ciężkie Hz | pudło Hz | ruch ms | trafienie ms |
|---|---|---|---|---|---|---|---|---|
| blade_light | 7014 | 5546 | 5014 | 3035 | 2026 | 4078 | 220 | 180 |
| blade | 4639 | 4069 | 2122 | 1844 | 598 | 2796 | 280 | 280 |
| blade_heavy | 576 | 915 | 242 | 598 | 400 | 1546 | 380 | 300 |
| blunt | 83 | 166 | 104 | 174 | 130 | 488 | 420 | 260 |
| pierce | 5596 | 6245 | 4437 | 1786 | 1235 | 5561 | 180 | 180 |
| bow | 618 | 2605 | 1855 | 580 | 525 | 7021 | 300 | 120 |
| xbow | 2751 | 2113 | 1849 | 441 | 390 | 5243 | 252 | 120 |
| magic | 1218 | 2219 | 1237 | 2048 | 1516 | 7638 | 300 | 230 |
| fist | 486 | 2363 | 630 | 500 | 335 | 1900 | 150 | 180 |

| żywioł | umiejętność Hz | ultimate Hz | sygnatura Hz | wybrzmienie Hz | sygnatura ms | wybrzmienie ms |
|---|---|---|---|---|---|---|
| wind | 1866 | 1097 | 4191 | 949 | 300 | 700 |
| fire | 430 | 167 | 961 | 1418 | 350 | 800 |
| ice | 5046 | 3256 | 3840 | 4541 | 380 | 700 |
| storm | 3791 | 1678 | 4280 | 626 | 380 | 900 |
| dark | 174 | 115 | 333 | 449 | 300 | 800 |
| earth | 167 | 141 | 134 | 955 | 340 | 750 |
| light | 4889 | 3397 | 2766 | 4392 | 380 | 700 |
| cosmos | 2455 | 1339 | 2528 | 3233 | 310 | 690 |
| arcane | 1393 | 296 | 1689 | 589 | 300 | 660 |
| nature | 2416 | 1903 | 3836 | 4633 | 280 | 700 |
| water | 2958 | 1767 | 2595 | 1178 | 330 | 750 |
| tech | 3260 | 1192 | 2288 | 327 | 100 | 550 |
| blood | 437 | 267 | 247 | 248 | 253 | 660 |
| time | 1320 | 324 | 988 | 1483 | 200 | 620 |

Wszystkie grupy plików (cyfra na końcu nazwy pliku to numer wariantu):

| grupa plików | ile | długość ms | szczyt dBFS | głośność 50 ms dBFS | środek widma Hz | 90% energii po ms | szczyt po ms | KB razem |
|---|---|---|---|---|---|---|---|---|
| blade_equip | 1 | 820 | -3.5 | -13.0 | 3840 | 416 | 301 | 7 |
| blade_heavy_equip | 1 | 830 | -3.7 | -13.0 | 1572 | 468 | 337 | 8 |
| blade_heavy_heavy_hit | 2 | 400 | -3.9 | -13.0 | 377–424 | 95–96 | 1–5 | 12 |
| blade_heavy_hit | 3 | 300 | -1.4 | -13.0 | 536–632 | 63 | 1–2 | 16 |
| blade_heavy_miss | 2 | 360 | -2.2 | -13.0 | 1459–1633 | 150–159 | 48–71 | 12 |
| blade_heavy_prep | 1 | 300 | -3.7 | -13.0 | 576 | 286 | 286 | 5 |
| blade_heavy_strong | 2 | 460 | -6.1 | -13.0 | 241–243 | 195 | 90–97 | 14 |
| blade_heavy_swing | 3 | 380 | -3.1 | -13.0 | 766–1037 | 142–160 | 49–68 | 19 |
| blade_hit | 3 | 280 | -1.2 | -13.1 | 1505–2112 | 87–149 | 1–7 | 17 |
| blade_light_equip | 1 | 700 | -3.0 | -13.0 | 4765 | 353 | 261 | 7 |
| blade_light_heavy_hit | 2 | 320 | -1.4 | -13.0 | 1946–2107 | 59 | 2–4 | 11 |
| blade_light_hit | 3 | 180 | -1.1 | -13.2–-13.0 | 2845–3137 | 80–98 | 1–4 | 15 |
| blade_light_miss | 2 | 260 | -1.8 | -13.0 | 3986–4170 | 119–121 | 48–70 | 11 |
| blade_light_prep | 1 | 300 | -1.8 | -13.0 | 7014 | 285 | 283 | 6 |
| blade_light_strong | 2 | 300 | -1.8 | -13.0 | 5008–5021 | 161 | 130–139 | 12 |
| blade_light_swing | 3 | 220 | -1.6 | -13.0 | 5448–5666 | 83–113 | 25–43 | 16 |
| blade_miss | 2 | 300 | -2.1 | -13.0 | 2696–2895 | 134 | 42–56 | 12 |
| blade_prep | 1 | 300 | -1.4 | -13.0 | 4639 | 284 | 282 | 6 |
| blade_strong | 2 | 360 | -2.4 | -13.0 | 2106–2138 | 150–153 | 62–66 | 13 |
| blade_swing | 3 | 280 | -1.7 | -13.0 | 3999–4106 | 123–136 | 43–55 | 17 |
| blunt_equip | 1 | 320 | -6.2 | -13.0 | 188 | 80 | 23 | 6 |
| blunt_heavy_hit | 2 | 430 | -4.3 | -13.0 | 128–133 | 117–122 | 2–3 | 14 |
| blunt_hit | 3 | 260 | -3.4 | -13.0 | 158–183 | 89–99 | 2–7 | 15 |
| blunt_miss | 2 | 400 | -3.7 | -13.0 | 449–527 | 149–151 | 49–51 | 12 |
| blunt_prep | 1 | 320 | -9.1 | -13.0 | 83 | 301 | 278 | 4 |
| blunt_strong | 2 | 520 | -7.1 | -13.0 | 102–107 | 237 | 130 | 15 |
| blunt_swing | 3 | 420 | -5.4 | -13.0 | 156–175 | 168–169 | 45–57 | 20 |
| bow_equip | 1 | 300 | -3.6 | -13.0 | 360 | 129 | 2 | 6 |
| bow_heavy_hit | 2 | 160 | -1.6 | -13.0 | 502–548 | 44 | 1 | 9 |
| bow_hit | 3 | 120 | -1.2 | -13.1–-13.0 | 527–654 | 25 | 1 | 13 |
| bow_miss | 2 | 300 | -1.8 | -13.0 | 6870–7172 | 136–138 | 52–79 | 12 |
| bow_prep | 1 | 300 | -2.9 | -13.0 | 618 | 285 | 280 | 6 |
| bow_strong | 2 | 400 | -1.9 | -13.0 | 1835–1875 | 104 | 1 | 14 |
| bow_swing | 3 | 300 | -2.4 | -13.0 | 2596–2615 | 82–85 | 1–34 | 18 |
| charge_l | 1 | 1250 | -2.4 | -13.0 | 2206 | 1221 | 1213 | 12 |
| charge_m | 1 | 800 | -1.7 | -13.0 | 2257 | 783 | 783 | 9 |
| charge_s | 1 | 500 | -2.3 | -13.0 | 2236 | 481 | 475 | 7 |
| companion | 3 | 100 | -2.3 | -13.0 | 762–930 | 29 | 1–2 | 12 |
| crit_bright | 2 | 400 | -1.2 | -13.1–-13.0 | 1999–2127 | 61 | 1–3 | 12 |
| crit_heavy | 2 | 400 | -2.9 | -13.0 | 408–433 | 107–109 | 2 | 12 |
| dash | 2 | 200–220 | -1.8 | -13.0 | 2673–3263 | 96–102 | 37–45 | 10 |
| el_arcane_big | 1 | 1500 | -4.7 | -13.0 | 296 | 484 | 276 | 12 |
| el_arcane_cast | 2 | 650 | -6.6 | -13.0 | 1364–1423 | 315–317 | 75–86 | 18 |
| el_arcane_sig | 3 | 300 | -1.4 | -13.0 | 1601–1827 | 64–67 | 1–4 | 17 |
| el_arcane_tail | 2 | 660 | -9.8 | -13.0 | 522–656 | 124–251 | 1 | 15 |
| el_blood_big | 1 | 1383 | -5.3 | -13.0 | 267 | 660 | 603 | 13 |
| el_blood_cast | 2 | 590 | -7.1 | -13.0 | 416–459 | 261–262 | 234–242 | 15 |
| el_blood_sig | 3 | 250–260 | -3.9 | -13.0 | 230–266 | 83–85 | 3–12 | 14 |
| el_blood_tail | 2 | 630–690 | -6.0 | -13.0 | 238–258 | 410–470 | 27–36 | 14 |
| el_cosmos_big | 1 | 1500 | -2.5 | -13.0 | 1339 | 905 | 751 | 13 |
| el_cosmos_cast | 2 | 1050 | -1.3 | -13.0 | 2342–2568 | 536–573 | 432–434 | 20 |
| el_cosmos_sig | 3 | 310 | -2.5 | -13.0 | 2422–2717 | 77–83 | 5–20 | 18 |
| el_cosmos_tail | 2 | 690 | -2.1 | -13.0 | 2905–3562 | 241–283 | 97–124 | 18 |
| el_dark_big | 1 | 1500 | -6.8 | -13.0 | 115 | 482 | 163 | 12 |
| el_dark_cast | 2 | 900 | -6.2 | -13.0 | 169–179 | 494–503 | 289–319 | 18 |
| el_dark_sig | 3 | 300 | -4.4 | -13.0 | 301–357 | 72–86 | 4–13 | 16 |
| el_dark_tail | 2 | 800 | -2.1 | -13.0 | 448–451 | 332–364 | 152–207 | 15 |
| el_earth_big | 1 | 1450 | -6.5 | -13.0 | 141 | 312 | 3 | 15 |
| el_earth_cast | 2 | 700 | -6.4 | -13.0 | 160–174 | 279–286 | 153–176 | 18 |
| el_earth_sig | 3 | 340 | -4.2 | -13.0 | 131–138 | 95 | 2–3 | 18 |
| el_earth_tail | 2 | 750 | -1.0 | -13.3–-13.2 | 783–1126 | 224–396 | 32–64 | 17 |
| el_fire_big | 1 | 1500 | -8.4 | -13.0 | 167 | 310 | 2 | 16 |
| el_fire_cast | 2 | 800 | -6.0 | -13.0 | 413–447 | 293–300 | 148 | 20 |
| el_fire_sig | 3 | 350 | -3.3 | -13.0 | 918–1045 | 131–161 | 9–91 | 24 |
| el_fire_tail | 2 | 800 | -1.0 | -14.0–-13.2 | 1279–1556 | 325–335 | 25–97 | 22 |
| el_ice_big | 1 | 1300 | -2.3 | -13.0 | 3256 | 452 | 9 | 15 |
| el_ice_cast | 2 | 660 | -1.3 | -13.0 | 4958–5134 | 364–422 | 114–221 | 18 |
| el_ice_sig | 3 | 380 | -1.2 | -13.1–-13.0 | 3642–4040 | 71–78 | 2–3 | 19 |
| el_ice_tail | 2 | 700 | -1.7 | -13.0 | 4528–4553 | 247–267 | 25–30 | 15 |
| el_light_big | 1 | 1500 | -3.9 | -13.0 | 3397 | 580 | 428 | 15 |
| el_light_cast | 2 | 780 | -2.5 | -13.0 | 4808–4970 | 398–402 | 222–237 | 20 |
| el_light_sig | 3 | 380 | -1.2 | -13.0 | 2605–2903 | 90–91 | 2–10 | 17 |
| el_light_tail | 2 | 700 | -2.2 | -13.0 | 4297–4488 | 311–314 | 43–136 | 18 |
| el_nature_big | 1 | 1500 | -1.6 | -13.0 | 1903 | 628 | 357 | 16 |
| el_nature_cast | 2 | 750 | -2.0 | -13.0 | 2406–2425 | 345–349 | 162–172 | 19 |
| el_nature_sig | 3 | 280 | -1.1 | -13.1–-13.0 | 3808–3866 | 65–78 | 4–15 | 18 |
| el_nature_tail | 2 | 700 | -1.0 | -13.2–-13.1 | 4453–4814 | 273–303 | 78–161 | 19 |
| el_storm_big | 1 | 1500 | -1.5 | -13.0 | 1678 | 298 | 1 | 16 |
| el_storm_cast | 2 | 900 | -1.0 | -13.3–-13.2 | 3634–3948 | 404–427 | 220–223 | 22 |
| el_storm_sig | 3 | 380 | -1.0 | -13.4–-13.1 | 3880–4599 | 74–146 | 1 | 20 |
| el_storm_tail | 2 | 900 | -1.0 | -13.1–-13.0 | 589–663 | 376–409 | 51–462 | 16 |
| el_tech_big | 1 | 1500 | -3.4 | -13.0 | 1192 | 706 | 456 | 14 |
| el_tech_cast | 2 | 440 | -2.8 | -13.0 | 3199–3322 | 299–300 | 246–249 | 14 |
| el_tech_sig | 3 | 100 | -1.2 | -13.0 | 2141–2378 | 55–56 | 4–5 | 13 |
| el_tech_tail | 2 | 550 | -10.7 | -13.0 | 323–331 | 212–219 | 20–37 | 15 |
| el_time_big | 1 | 1500 | -6.0 | -13.0 | 324 | 856 | 565 | 13 |
| el_time_cast | 2 | 750 | -1.3 | -13.1 | 1314–1326 | 572–573 | 550 | 15 |
| el_time_sig | 3 | 200 | -1.1 | -13.1 | 934–1042 | 77 | 1–2 | 14 |
| el_time_tail | 2 | 620 | -1.1 | -13.3–-13.2 | 1388–1578 | 375–379 | 1–2 | 13 |
| el_water_big | 1 | 1500 | -2.9 | -13.0 | 1767 | 901 | 722 | 15 |
| el_water_cast | 2 | 850 | -2.1 | -13.0 | 2934–2983 | 504–547 | 269–296 | 21 |
| el_water_sig | 3 | 300–360 | -1.5 | -13.0 | 2549–2628 | 100–113 | 1–5 | 18 |
| el_water_tail | 2 | 750 | -2.3 | -13.0 | 1175–1181 | 587–647 | 41–199 | 19 |
| el_wind_big | 1 | 1500 | -3.8 | -13.0 | 1097 | 709 | 437 | 14 |
| el_wind_cast | 2 | 750 | -2.2 | -13.0 | 1826–1906 | 394–395 | 217–273 | 19 |
| el_wind_sig | 3 | 300 | -1.4 | -13.0 | 3781–4582 | 77–80 | 5–9 | 17 |
| el_wind_tail | 2 | 700 | -2.4 | -13.0 | 875–1023 | 322–328 | 169–182 | 14 |
| fist_equip | 1 | 230 | -1.7 | -13.0 | 469 | 146 | 4 | 5 |
| fist_heavy_hit | 2 | 250 | -3.0 | -13.0 | 317–353 | 98–100 | 2 | 10 |
| fist_hit | 3 | 180 | -1.6 | -13.0 | 466–522 | 60–78 | 1–2 | 14 |
| fist_miss | 2 | 200 | -2.0 | -13.0 | 1744–2056 | 91–97 | 44–56 | 10 |
| fist_prep | 1 | 250 | -4.3 | -13.0 | 486 | 236 | 226 | 5 |
| fist_strong | 2 | 240 | -3.0 | -13.0 | 622–638 | 100–101 | 57–63 | 11 |
| fist_swing | 3 | 150 | -1.9 | -13.0 | 2244–2438 | 70–74 | 29–37 | 14 |
| jajko_aktywacja | 1 | 950 | -6.0 | -16.1 | 2075 | 414 | 310 | 11 |
| jajko_kolysanie | 3 | 90 | -1.0 | -13.4–-13.1 | 601–751 | 18 | 1–4 | 12 |
| jajko_napiecie | 1 | 1400 | -4.7 | -13.0 | 774 | 1341 | 1333 | 13 |
| jajko_odslona | 5 | 590–1450 | -3.7 | -13.0 | 1016–1273 | 246–614 | 92–426 | 57 |
| jajko_pekniecie | 3 | 580 | -1.1 | -13.1–-13.0 | 4106–4477 | 207–212 | 131–132 | 26 |
| jajko_podswietlenie | 1 | 200 | -10.9 | -19.0 | 2468 | 46 | 12 | 5 |
| kill | 3 | 385 | -4.1 | -13.0 | 859–1028 | 144 | 1–21 | 18 |
| magic_equip | 1 | 550 | -6.0 | -13.0 | 2366 | 199 | 18 | 8 |
| magic_heavy_hit | 2 | 300 | -2.2 | -13.0 | 1500–1533 | 70 | 1–2 | 12 |
| magic_hit | 3 | 220–250 | -2.6 | -13.0 | 1958–2149 | 49–58 | 4–5 | 16 |
| magic_miss | 2 | 300 | -1.6 | -13.0 | 7620–7656 | 130–131 | 56–57 | 12 |
| magic_prep | 1 | 300 | -5.7 | -13.0 | 1218 | 285 | 272 | 6 |
| magic_strong | 2 | 420 | -3.4 | -13.0 | 1232–1241 | 165–167 | 71–93 | 14 |
| magic_swing | 3 | 300 | -2.7 | -13.0 | 2176–2253 | 110–113 | 32–37 | 18 |
| odkrycie_blysk | 1 | 1500 | -3.0 | -13.0 | 805 | 409 | 3 | 16 |
| odkrycie_start | 1 | 2900 | -5.0 | -13.0 | 851 | 2561 | 2546 | 23 |
| odkrycie_wielkie | 1 | 2940 | -4.3 | -13.0 | 1349 | 556 | 4 | 27 |
| pierce_equip | 1 | 480 | -3.0 | -13.0 | 3377 | 233 | 1 | 6 |
| pierce_heavy_hit | 2 | 250 | -1.2 | -13.1–-13.0 | 1214–1257 | 45–46 | 1 | 10 |
| pierce_hit | 3 | 180 | -1.0 | -13.2–-13.1 | 1726–1890 | 27 | 1 | 14 |
| pierce_miss | 2 | 220 | -2.3 | -13.0 | 5326–5797 | 104 | 46–58 | 11 |
| pierce_prep | 1 | 280 | -1.6 | -13.0 | 5596 | 268 | 265 | 6 |
| pierce_strong | 2 | 260 | -1.6 | -13.0 | 4369–4505 | 103 | 42–69 | 11 |
| pierce_swing | 3 | 180 | -1.5 | -13.0 | 6114–6381 | 72–73 | 27–41 | 14 |
| poziom | 1 | 770 | -3.2 | -13.0 | 940 | 402 | 287 | 7 |
| reakcja | 1 | 840 | -3.7 | -13.0 | 246 | 352 | 3 | 10 |
| ult_end | 1 | 1150 | -2.6 | -13.0 | 2228 | 257 | 46 | 12 |
| xbow_equip | 1 | 320 | -1.1 | -13.0 | 1247 | 258 | 145 | 6 |
| xbow_heavy_hit | 2 | 200 | -2.5 | -13.0 | 367–413 | 54 | 1–4 | 9 |
| xbow_hit | 3 | 120 | -1.3 | -13.1–-13.0 | 433–457 | 31 | 1–3 | 13 |
| xbow_miss | 2 | 280 | -1.5 | -13.0 | 5083–5404 | 127–129 | 52–53 | 12 |
| xbow_prep | 1 | 300 | -1.0 | -16.2 | 2751 | 218 | 215 | 7 |
| xbow_strong | 2 | 332 | -1.1 | -13.1 | 1847–1850 | 83 | 2 | 12 |
| xbow_swing | 3 | 252 | -1.5 | -13.0 | 2074–2143 | 64–67 | 1–2 | 17 |

## 5. Czego nie da się sprawdzić bez gry

- Samo brzmienie: czy dźwięki są przyjemne, czy żywioły „czuć”, czy nie ma za dużo basu albo syku.
- Proporcje głośności między warstwami i względem muzyki oraz dźwięków Minecrafta (liczby w `SfxPlan`).
- Progi limitera przy prawdziwej walce 4 graczy z 16 pomocnikami.
- Czy dźwięki Minecrafta dokładane do żywiołów pasują (łatwo je zmienić w tabeli `SfxPlan.VANILLA`).
- Opóźnienie sieci: serwer wysyła kontakt w ticku obrażeń, ale klient usłyszy go z pingiem.
