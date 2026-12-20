# Legendy: audyt modeli broni (20.12.2026)

Punkt 9 briefu Fiqa z 20.12.2026 („Bronie – audyt modeli”). Sprawdzone zostały wszystkie bronie, które naprawdę są
w grze (20 sztuk z `legendy/src/main/resources/walka/bronie.yml`). Statystyki, nazwy, identyfikatory i ataki
zostały bez zmian. Zmienił się tylko wygląd: modele, tekstury, ikony i ułożenie w ręce.

## Jak to było sprawdzane

Nie ma tu klienta Minecrafta, więc audyt opiera się na obrazkach rysowanych z gotowych plików paczki (model +
tekstura + ustawienia `display`), a nie z samych rysunków. Robi to nowy skrypt
`resourcepack/legendy_weapons_audit.py`. Dla każdej broni rysuje:

- ikonę w oknie (dużą i w prawdziwej wielkości slotu),
- klockowego gracza z bronią w prawej ręce, z boku i z przodu,
- widok z oczu gracza (16:9, kąt widzenia ręki 70°),
- broń na stojaku (`fixed`).

Ułożenie w ręce liczone jest tak jak w grze i w Blockbenchu. Dla kontroli narysowany został też zwykły miecz
z Minecrafta z jego ustawieniami: w trzeciej osobie wyszedł tak jak w grze (do przodu, lekko w górę). Zgadza się to
też z tym, co Fiq widział 13.12 przy broni palnej w Łowcach (obrót −90 = lufa do gracza, +90 = lufa od gracza).

Podglądy: `/mnt/project-files/legendy-wylegarnia/bronie/`

| Plik | Co pokazuje |
|---|---|
| `bronie-przed-po.png` | każda broń przed i po audycie |
| `bronie-w-rece.png` | bronie w ręce: z boku, z przodu i z oczu gracza (po zmianach) |
| `bronie-w-rece-przed.png` | to samo przed zmianami (widać błąd ułożenia) |
| `bronie-ikony.png` | ikony w oknach po zmianach, `bronie-ikony-przed.png` przed |
| `bronie-stojak.png` | bronie na stojaku |
| `bronie-arkusz.png` | zwykły arkusz 20 broni |

## Najważniejsze wnioski

1. **Ułożenie w ręce w trzeciej osobie było złe we wszystkich 20 broniach.** Poprzednie ustawienia zakładały, że
   „pochylenie 0” to broń stojąca pionowo. W grze jest inaczej: w trzeciej osobie „0” to broń wystająca z pięści
   prosto do przodu. Skutek: miecze celowały w ziemię przed graczem, kostur i włócznia leżały poziomo jak lanca, łuk
   leżał poziomo. Rękojeść była też ok. 3 piksele przed dłonią, a nie w dłoni. Naprawione: każda broń ma teraz
   chwyt dokładnie w pięści, a kąt dobrany do rodzaju (tabela niżej).
2. **Widok z oczu gracza**: kierunek był dobry, ale bronie były za duże i ucięte przez prawy brzeg ekranu (widać było
   samo ostrze). Teraz są mniejsze, przesunięte do środka i lekko obrócone płaską stroną do gracza, więc widać jelec
   i ozdoby.
3. **Ikony** zajmowały ok. 60% slotu i długie bronie (kosa, włócznia, trójząb, kostur, łuk) były ledwo widoczne.
   Teraz ikona jest obrócona o 45° jak narzędzia w Minecrafcie i wypełnia cały slot. Kusza miała ikonę „patyka”
   (ramiona kuszy było widać tylko z góry), teraz ikona pokazuje ją pod kątem, z ramionami.
4. **Ciemne bronie zlewały się z tłem** (Noctis, Umbra, Raigen, jelec Crimsona). Dostały jaśniejsze, czytelne
   kolory i świecące krawędzie.
5. **Cienkie drzewca** (2 piksele) wyglądały jak druciki. Kosa, włócznia, trójząb i kostur mają teraz okrągłe
   drzewce o szerokości 3 pikseli z wypukłymi obręczami oraz większe głowice.
6. Dobre modele zostały: Ignar, Draven, Terron, Feral, Grimor, Nebula, Eternum, Chronos, Hanami, Hyora, Kazen
   (u katan tylko szersza klinga, żeby było widać jej środek).

## Tabela: wszystkie bronie

Ocena: **zostaje** = model bez zmian w rysunku, **poprawiona** = drobne zmiany, **przerysowana** = nowy rysunek
w tym samym motywie. Ułożenie w ręce i ikona zmieniły się u wszystkich.

| Id | Nazwa | Rodzaj | Żywioł | Ocena | Co zmienione |
|---|---|---|---|---|---|
| kazen | Katana Wiatru | katana | wiatr | poprawiona | klinga szersza o 1 piksel; nowe ułożenie i ikona |
| ignar | Miecz Feniksa | miecz | ogień | zostaje | tylko ułożenie i ikona |
| hyora | Lodowa Katana | katana | lód | poprawiona | szersza klinga, kryształki szronu przy jelcu przesunięte |
| raigen | Ostrze Burzy | katana | elektryczność | przerysowana | klinga w kształcie błyskawicy (schodki co kilka rzędów), niebieska zamiast prawie czarnej, biały piorun w środku, żółta świecąca krawędź, klejnot burzy w jelcu i głowicy, iskry |
| noctis | Kosa Otchłani | kosa | ciemność | przerysowana | dużo większe ostrze-półksiężyc z szeroką świecącą krawędzią, gwiazdki na ostrzu, grubsze fioletowe drzewce z obręczami, kolec z tyłu, oko w przegubie |
| terron | Młot Tytana | młot | ziemia | zostaje | tylko ułożenie i ikona |
| umbra | Sztylety Cienia | sztylety | cień | przerysowana | szersza, bardziej zakrzywiona klinga w jaśniejszym fiolecie, świecąca krawędź, linia światła na klindze, klejnot w jelcu |
| solaris | Włócznia Światła | włócznia | światło | przerysowana | grubsze drzewce, duży grot w kształcie liścia ze świecącym rdzeniem, większa tarcza słońca z promieniami, klejnot w tulei |
| astra | Łuk Gwiazd | łuk | kosmos | poprawiona | grubsze ramiona z jasną linią na grzbiecie, czteroramienna gwiazda na chwycie, większe księżyce na końcach, świecąca cięciwa |
| arcanum | Kostur Arcymaga | kostur | magia | przerysowana | grubsze drzewce, większa głowica: złote szpony wokół dużego kryształu |
| draven | Wielki Miecz Smoka | wielki miecz | smoczy ogień | zostaje | tylko ułożenie i ikona |
| hanami | Ostrze Sakury | katana | natura | poprawiona | szersza klinga |
| nereus | Trójząb Oceanu | trójząb | woda | przerysowana | grube zęby ze świecącymi grotami, muszla i perła u nasady, koralowce na drzewcu, grubsze drzewce |
| feral | Rękawice Bestii | rękawice | energia | zostaje | rękawica siedzi teraz na dłoni (pazury wzdłuż ręki), a nie przed nią |
| grimor | Księga Zaklęć | księga | magia runiczna | zostaje | tylko ułożenie i ikona |
| vortex | Kusza Mechaniczna | kusza | technologia | zostaje | celuje poziomo do przodu; ikona pokazuje ramiona kuszy |
| crimson | Ostrze Krwi | miecz | karmazynowa energia | poprawiona | jaśniejszy jelec i rękojeść (były prawie czarne) |
| chronos | Katana Czasu | katana | czas | poprawiona | szersza klinga |
| nebula | Miecz Galaktyki | miecz | kosmos | zostaje | tylko ułożenie i ikona |
| eternum | Ostrze Stwórcy | miecz | energia pierwotna | zostaje | tylko ułożenie i ikona |

Dziesięć broni z planszy Fiqa (`wzory/bronie-10.png`) to wzór stylu, nie lista broni do dodania: w grze nie ma
np. młota magmy ani topora ametystowego i audyt ich nie dodaje (to byłaby nowa zawartość i balans). Tam, gdzie motyw
się pokrywa, model został podciągnięty w stronę planszy: Raigen (ostrze pioruna), Noctis (kosa), Solaris (włócznia),
Nereus (trójząb z muszlą i koralem), Arcanum (kostur), Astra (łuk).

## Sylwetki rodzajów i ułożenie w ręce

Kąt to nachylenie broni u stojącego gracza w trzeciej osobie (0° = poziomo do przodu, 90° = pionowo).

| Rodzaj (klucz w `POSES`) | Bronie | W trzeciej osobie | Z oczu gracza |
|---|---|---|---|
| ostrze (`blade`) | katany i miecze | ok. 50° w górę, ostrzem do przodu, skala 0,62 | pochylone 24° od gracza |
| krótkie (`short`) | Umbra | ok. 32°, krótkie, nisko | 28° od gracza |
| ciężkie (`heavy`) | Terron, Draven | ok. 62°, większe (0,72), „na ramieniu” | prawie pionowo, duże |
| drzewcowe (`pole`) | Solaris, Nereus | ok. 70°, chwyt w 1/3 drzewca, koniec za plecami | grot w górnej części ekranu |
| kosa (`scythe`) | Noctis | ok. 66°, ostrze zawija się do przodu i w dół | ostrze nad dłonią |
| kostur (`staff`) | Arcanum | ok. 88°, czyli prawie pionowo (słowa Fiqa) | prawie pionowo |
| łuk (`bow`) | Astra | ok. 80°, grzbiet do przodu, cięciwa przy graczu, jak łuk w Minecrafcie | pionowo, lekko pochylony |
| rękawica (`fist`) | Feral | na dłoni, pazury wzdłuż ręki | pięść z pazurami w rogu ekranu |
| księga (`book`) | Grimor | w dłoni, okładką w bok | okładka do gracza |
| kusza (`crossbow`) | Vortex | poziomo, bełtem do przodu, ramiona na boki | celuje od gracza |

Młot jest dalej jednoręczny (chwyt dwuręczny wymaga sztuczki z kuszą, której bez gry nie da się sprawdzić); ciężar
oddaje większa skala i bardziej pionowe trzymanie.

Animacja zamachu ręki to animacja z Minecrafta (serwer jej nie zmienia). Ponieważ bronie stoją teraz skosem w górę,
przy zamachu ostrze zatacza łuk z góry do przodu, krawędzią tnącą naprzód, zamiast „dźgać ziemię” jak wcześniej.

## Umowa o osiach (dla efektów, agent 5)

- Rysunek broni: x w prawo, y w górę, 1 piksel = 1 jednostka modelu, obszar 32 × 48.
- **Oś broni to +y**: rękojeść na dole, **czubek na górze** (największe y).
- **Chwyt**: rząd `grip` rysunku (środek pięści) i kolumna `grip_x` (domyślnie 16; drzewca 3-pikselowe 16,5; łuk
  22). W modelu chwyt leży na wysokości y = 2,5 (niżej, gdy broń jest bardzo wysoka), x = 8 + (`grip_x` − 16), z = 8.
- **Krawędź tnąca, grzbiet łuku i hak kosy są po stronie +x** rysunku. W ręce +x zawsze wychodzi na stronę
  **od gracza** (do przodu / w dół zamachu). Płaska strona broni to ±z.
- `display` w ręce to zawsze obrót `[0, 90, kąt]` (trzecia osoba) i `[0, 102, kąt]` (pierwsza osoba); przesunięcie
  jest wyliczane tak, żeby chwyt trafił w środek pięści. Tej umowy audyt nie zmienił, zmieniły się tylko kąty,
  skale i przesunięcia.
- `fixed` (stojaki, animacja zdobycia broni) bez zmian: broń pionowo, czubkiem w górę, wyśrodkowana, skala 0,5.
- `VfxStage` nie korzysta z modelu broni w ręce (efekty są przypięte do gracza i kierunku patrzenia), więc łuki cięć
  nie wymagają poprawek po tej zmianie. Pozy są tylko w `display` modelu; `WeaponItems.java` ich nie ma i nie był
  zmieniany.

## Czego nie da się sprawdzić bez gry

- Dokładne ułożenie w ręce na serwerze: obrazki liczą je tak jak klient, ale ostatnie słowo ma test w grze
  (`/legendy bron <nazwa>` na placu). Jeśli coś będzie o parę stopni lub pikseli nie tak, wystarczy zmienić liczby
  w `POSES` w `resourcepack/legendy_weapons.py`.
- Lewa ręka (gracze leworęczni): gra odbija ustawienia sama, nie było osobno oglądane.
- Kołysanie broni przy chodzeniu i sam zamach (animacja klienta).
- Kusza Vortex jest wciąż najsłabszym modelem (wąska z boku); warto ją przerysować, gdy będzie test w grze.
- Rękawice Feral: jeden model na prawą dłoń (lewa dłoń pusta).

## Jak wygenerować ponownie

Z katalogu `resourcepack`:

```
python3 -c "import generator, legendy_weapons; legendy_weapons.build(generator)"
python3 legendy_weapons_audit.py sheets <folder> --tag po
python3 legendy_weapons_audit.py compare <folder ze starymi models/ i textures/> przed-po.png
```

## Lista wszystkich broni (z `bronie.yml`)

| Id | Imię | Nazwa | Rodzaj | Żywioł | Rzadkość |
|---|---|---|---|---|---|
| kazen | Kazen | Katana Wiatru | katana | wiatr (wind) | Niepospolita |
| ignar | Ignar | Miecz Feniksa | miecz (sword) | ogień (fire) | Epicka |
| hyora | Hyora | Lodowa Katana | katana | lód (ice) | Rzadka |
| raigen | Raigen | Ostrze Burzy | katana | Elektryczność (storm) | Epicka |
| noctis | Noctis | Kosa Otchłani | kosa (scythe) | Ciemność (dark) | Legendarna |
| terron | Terron | Młot Tytana | młot (hammer) | ziemia (earth) | Rzadka |
| umbra | Umbra | Sztylety Cienia | sztylety (daggers) | cień (shadow) | Niepospolita |
| solaris | Solaris | Włócznia Światła | włócznia (spear) | światło (light) | Rzadka |
| astra | Astra | Łuk Gwiazd | łuk (bow) | kosmos (cosmos) | Epicka |
| arcanum | Arcanum | Kostur Arcymaga | kostur (staff) | magia (arcane) | Legendarna |
| draven | Draven | Wielki Miecz Smoka | wielki miecz (greatsword) | Smoczy ogień (dragon) | Legendarna |
| hanami | Hanami | Ostrze Sakury | katana | natura (nature) | Epicka |
| nereus | Nereus | Trójząb Oceanu | trójząb (trident) | woda (water) | Niepospolita |
| feral | Feral | Rękawice Bestii | rękawice (gauntlets) | energia (energy) | Zwykła |
| grimor | Grimor | Księga Zaklęć | księga (tome) | Magia runiczna (rune) | Rzadka |
| vortex | Vortex | Kusza Mechaniczna | kusza (crossbow) | Technologia (tech) | Zwykła |
| crimson | Crimson | Ostrze Krwi | miecz (sword) | Karmazynowa energia (blood) | Legendarna |
| chronos | Chronos | Katana Czasu | katana | czas (time) | Mityczna |
| nebula | Nebula | Miecz Galaktyki | miecz (sword) | kosmos (cosmos) | Mityczna |
| eternum | Eternum | Ostrze Stwórcy | miecz (sword) | Energia pierwotna (primal) | Sekretna |
