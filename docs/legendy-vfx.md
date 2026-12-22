# Legendy — efekty ataków (VFX)

Opis nowego systemu efektów walki (brief Fiqa z 20.12.2026, punkty 10, 11, 13 i 14). Ogólny opis walki jest w
`docs/legendy-walka.md`.

## Audyt: co było przed zmianą

- Efekty były już zbudowane z modeli (`ItemDisplay` z interpolacją), ale każdy atak miał tylko „wyprowadzenie”:
  efekt startował dopiero przy wypuszczeniu ciosu, zamach był pusty, a po trafieniu nic nie zostawało.
- Wszystkie bronie o tym samym kształcie ataku wyglądały tak samo (ten sam łuk, inny kolor). Katana lodu i katana
  wiatru różniły się tylko barwą.
- Trafienie było jednym białym błyskiem dla każdej broni. Pudło wyglądało identycznie jak trafienie zamachu.
- Efekt startował od wypuszczenia ciosu, a obrażenia wchodziły tick później; nikt tego nie pilnował testem.
- Cząsteczki: pojedyncze warstwy prosiły o 40–60 sztuk, limit był tylko „60 na tick na gracza”.
- Limit modeli był tylko na gracza (20/45/80/130), bez limitu na cały pokój; przy przepełnieniu odrzucana była
  nowa warstwa, nawet ważna. Błyskawica łańcuchowa była tworzona poza silnikiem efektów.
- Jakość miała 4 poziomy (Niska, Średnia, Wysoka, Ultra) i nie dało się osobno ograniczyć efektów innych graczy.
- Fala Nereusa (Przypływ, Gigantyczna fala) miała ścianę wody wysoką na 20–100 bloków (błąd skali); poprawione.

## Pięć taktów każdego ataku

Każdy atak ma teraz pięć taktów. Ich ticki liczy czysta funkcja `Beats.of(move)` z danych ataku w `bronie.yml`
(`windup`, `hits`, `every`, `recovery`); nie ma żadnej tabeli ticków wpisanej na sztywno dla broni.

| Takt | Kiedy | Co widać |
|---|---|---|
| 1 przygotowanie | od startu ataku do końca zamachu (`windup`) | energia zbiera się przy broni i na ziemi pod graczem |
| 2 ruch | tick wypuszczenia ciosu | łuk cięcia, pchnięcie, pocisk, smuga motywu broni |
| 3 kontakt | tick, w którym wchodzą obrażenia (`windup + 1`) | fala uderzeniowa, pierścień, błysk |
| 4 trafienie | ten sam tick, na trafionym wrogu | efekt trafienia motywu: odłamki, rozprysk, gwiazdy |
| 5 wygaszanie | 2 ticki po ostatnim trafieniu, długość = `recovery` (4–12 ticków) | stygnące pęknięcia, opadające liście, gasnąca konstelacja |

- Warstwy zamachu są rysowane na 6 ticków i rozciągane na prawdziwy zamach broni (sztylety 1–2 ticki, młot 7–10).
  Zamach krótszy niż 2 ticki nie pokazuje przygotowania, bo nie byłoby go widać.
- Warstwy wygaszania są rysowane na 8 ticków i rozciągane na powrót broni do gotowości. Lekka broń zostawia krótki
  ślad, ciężka świeci dłużej.
- Efekt trafienia startuje w tym samym ticku, w którym gra nalicza obrażenia, liczbę obrażeń i odrzut (to samo
  wywołanie w `Fray.strike`). Zatrzymanie klatki po ciężkim ciosie (`hitstop`) zatrzymuje też efekt.
- Efekt trafienia jest tylko przy prawdziwym trafieniu. Pudło: zostaje sam zamach i słaby, od razu gasnący ślad
  (efekt `miss`), bez błysku.
- Pociski: „kontakt” to tick wystrzału; efekt trafienia pojawia się, gdy pocisk doleci.
- Unik cofa tylko zwykły albo mocny cios, który dopiero się zaczął (`Fighter.stray`, pierwszy tick). Jego efekt i
  dźwięk zamachu znikają razem z nim (`VfxStage.recall`, `Sfx.recall`), więc nie widać ciosu bez obrażeń.
  Umiejętności i ultimate unik przed trafieniem nie przerywa, bo gracz już za nie zapłacił.
- Test `VfxPlanTest` puszcza każdy przycisk każdej z 20 broni przez prawdziwą logikę walki (`Fighter`) i sprawdza,
  że tick kontaktu z planu to dokładnie tick obrażeń.

## Motywy broni

Każda broń nosi jeden z dziesięciu motywów z briefu (poza broniami z własnymi atakami). Motyw to trzy efekty w `efekty.yml`: `prep_<motyw>` (zamach),
`trail_<motyw>` (smuga za ciosem) i `hit_<motyw>` (trafienie i to, co po nim zostaje). Są dokładane do efektu,
który atak ma wpisany w `bronie.yml`. Kolory biorą się z palety broni, kształty z motywu. Tabela jest na górze
`efekty.yml` (klucz `_motywy`), więc zmiana motywu broni to jedna linijka.

| Broń | Motyw | Wzór z briefu | Co widać |
|---|---|---|---|
| Hanami (Ostrze Sakury) | nature | Ostrze Natury | półksiężyc, wirujące liście i płatki, złote drobiny |
| Solaris (Włócznia Światła) | sand | Sierp Faraona | złoty wir, małe runy, rozpraszający się pył |
| Chronos (Katana Czasu) | sand | Sierp Faraona | piasek czasu: wir, runy, pył |
| Eternum (Ostrze Stwórcy) | sand | Sierp Faraona | złote runy i wir |
| Hyora (Lodowa Katana) | ice | Włócznia Wiecznej Zimy | energia na końcu broni, błękitna smuga, lodowe odłamki, kryształy na ziemi |
| Nereus (Trójząb Oceanu) | water | Trójząb Głębin | spirala wody, pierścień fali, bąbelki, rozprysk |
| Arcanum (Kostur Arcymaga) | spore | Kostur Zarodników | pocisk magiczny, kolorowe drobiny, chmurka energii |
| Grimor (Księga Zaklęć) | spore | Kostur Zarodników | jak wyżej, w kolorach run |
| Draven (Wielki Miecz Smoka) | magma | Młot Zagłady | żar, pęknięcia, odłamki |
| Kazen (Katana Wiatru) | wind | Łuk Nefrytowego Wiatru | spiralny wiatr, zielona smuga, rozcięcie powietrza |
| Umbra (Sztylety Cienia) | crystal | Topór Ametystowy | fioletowe ostrze energii, pękające kryształy |
| Crimson (Ostrze Krwi) | crystal | Topór Ametystowy | czerwone kryształy i promieniste odłamki |
| Raigen (Ostrze Burzy) | storm | Ostrze Pioruna | wyładowania, krótka smuga, piorun skupiony na wrogu |
| Vortex (Kusza Mechaniczna) | storm | Ostrze Pioruna | iskry i wyładowania |
| Feral (Rękawice Bestii) | storm | Ostrze Pioruna | wyładowania energii na pięściach |
| Noctis (Kosa Otchłani) | astral | Kosa Astralna | wirujące gwiazdy, fioletowy półksiężyc, rozcięcie, konstelacja |
| Astra (Łuk Gwiazd) | astral | Kosa Astralna | gwiazdy i konstelacja na celu |
| Nebula (Miecz Galaktyki) | astral | Kosa Astralna | gwiazdy, rozcięcie przestrzeni, konstelacja |
| Terron (Młot Tytana) | tytan (tylko on) | — | własne ataki, patrz „Bronie z własnymi atakami” |
| Ignar (Miecz Feniksa) | feniks (tylko on) | — | własne ataki, patrz „Bronie z własnymi atakami” |

Pęknięcia lawowe, pierścień wody i konstelacja to płaskie modele tuż nad podłogą. Żaden blok mapy się nie zmienia.
Żaden efekt nie zmienia obrażeń, zasięgu ani czasu ataku.

## Z czego zbudowane są efekty

- Kształty rysuje `resourcepack/legendy_fx.py`: każdy w 4 stopniach przezroczystości (podmieniane przy gaszeniu).
  Nowe kształty: `streak` (smuga), `burst` (rozbłysk trafienia), `lava` i `lava_core` (pęknięcia), `ripple`
  (pierścień wody), `splash`, `bubble`, `swirl` (wir zbierania energii), `sand`, `leaf`, `mote` (drobina), `gem`,
  `sliver` (odłamek), `cloud`, `crackle` (wyładowanie), `constel` (konstelacja). Łuki cięcia i półksiężyce mają
  nowe, miększe tekstury.
- Animowane tekstury (`.mcmeta`): `bolt`, `crackle`, `lava`, `constel` (migotanie bez pracy serwera).
- Nowe możliwości warstwy w `efekty.yml` (opis na górze pliku): `beat` (takt), `face` (obrazek zawsze zwrócony do
  patrzącego), `key` (informacja o walce, nigdy nie ukrywana), `ring: [ile, promień od, promień do]` (odłamki
  rozlatują się z interpolacją), `tumble` (koziołkowanie), `tint: gold`.
- Cząsteczki są tylko akcentem: warstwa może prosić najwyżej o 12, cały efekt o 64.
- Widok z pierwszej osoby: zbieranie energii jest z prawej strony i poniżej środka ekranu (`pos` 0,45 w bok,
  −0,25 w dół), żeby nie zasłaniać celownika; smugi zaczynają się ponad 2 bloki przed graczem.
- Inni gracze widzą te same modele w świecie (to zwykłe encje), więc rytm jest dla wszystkich taki sam.

## Bronie z własnymi atakami

Prośba Fiqa z 22.12.2026: ataki mają odzwierciedlać broń, każda broń ma mieć swoje kształty i dźwięki. Na próbę
zrobione są dwie, **Terron (Młot Tytana)** i **Ignar (Miecz Feniksa)**; reszta po jego ocenie. Lista jest w
`efekty.yml` (klucz `_wlasne`). Taka broń ma motyw, którego nie nosi nikt inny, komplet własnych efektów (każdy cios,
umiejętność, ultimate, trafienie `hit_<motyw>` i wybuch pocisku `burst_<motyw>`) oraz własne dźwięki
(`dzwieki.yml`, opis w `docs/legendy-sfx.md`). Nic wspólnego nie jest na nią nakładane: bez `style_*`, bez śladu
trafienia `StrikePath`, bez efektu pudła i bez wspólnego zamachu ultimate (`ult_charge`).

| Atak | Terron: młot z dłoni gracza rośnie i sam uderza, a ziemia pod nim pęka | Ignar: w ostrzu siedzi feniks i z każdym ciosem wychodzi bardziej |
|---|---|---|
| combo 1 | Ciężkie uderzenie: młot spada przed graczem, płyty podłogi odskakują w kole | Zarzewie: ogniste cięcie z góry, za klingą pióropusz ognia |
| combo 2 | Zamach tytana: szeroki zamach w bok, ziemia wstaje wzdłuż łuku | Skrzydła żaru: dwa skrzydła zamykają się przed graczem |
| combo 3 | Pęknięcie skały: cios znad głowy, dwa kręgi płyt i pieczęć tytana | Spadający feniks: cały ptak nurkuje pod nogi wroga |
| mocny | Wtórny wstrząs: młot rośnie w rękach do rozmiarów olbrzyma i spada tam, gdzie patrzy gracz, potem skalne kły | Eksplozja ostrza: wielki płonący miecz wbija się w ziemię, z niego wykwita kwiat ognia |
| PPM | Fala sejsmiczna: podłoga podnosi się falą, na końcu trzy kły | Ognista fala: ściana ognia z piórami, która zostawia płonącą drogę |
| Shift+PPM | Wyrzut skał: trzy głazy wyrwane z ziemi i wybite młotem | Płomienny doskok: gracz leci w ciele feniksa, za nim płoną ślady |
| ultimate | Trzęsienie ziemi: pięć ciosów olbrzymim młotem, na zmianę z lewej i prawej, ostatni największy | Lot Feniksa: ogromny ptak odlatuje i wybucha znakiem feniksa |

- Obrażenia, zasięgi, czasy, koszty i tory pocisków są te same co wcześniej; zmienił się tylko wygląd i dźwięk.
- „Ziemia” (`model: ground`) to kopie bloków, które naprawdę leżą pod efektem (na łące trawa, w sali cegły),
  pokazane jako `BlockDisplay`. Mapa się nie zmienia. Gdzie podłogi nie ma (dziura, woda), brany jest blok spod
  środka ataku, a w ostateczności kamień.
- Kształty rysuje `resourcepack/legendy_attacks.py` (już kolorowe, `tint: none`). Modele zrobione z samej broni
  (`reka_terron` = ta z dłoni, `bron_ignar` = ognisty sobowtór) powstają z modelu broni, więc po zmianie modelu
  trzeba uruchomić skrypt jeszcze raz.
- Skórki kolorów (`WeaponSkin`) nie zmieniają barwy tych kształtów.
- Nowe możliwości warstw (`swing`, `pivot`, `flap`, `hop`, `rough`, `heading`, `around`, `face: upright`,
  `at: self / trace / wake`, `repeat`, krzywe `heave` i `swing`) są opisane na górze `efekty.yml`. Pozy liczy czysta
  klasa `vfx/Pose`, bez Bukkit.
- Najwięcej modeli naraz mieści się w limitach: NISKIE 24, STANDARDOWE 64 (pilnuje tego test `OwnAttacksTest`).

### Jedna broń: uderza ta, którą gracz trzyma

Fiq, 22.12.2026: „klikam, pacam młotkiem w Minecrafcie i większy młot się pojawia”; ma być „klikam i uderzam”.
Dlatego broń z listy `_w_dloni` w `walka/ruch.yml` (na razie **tylko Terron**, na próbę) nie ma już drugiego modelu
w powietrzu. W każdej chwili widać dokładnie jedną broń:

1. **Klik.** Broń w dłoni od razu odchyla się do tyłu. Robi to sama gra gracza (model `<broń>_zamach` pokazywany,
   dopóki przycisk ataku jest wciśnięty), więc bez czekania na serwer. Zwykłe „pacnięcie” jest wyłączone
   (komponent `attack_animation` = `none`).
2. **Zamach i cios.** Serwer zamienia przedmiot na `<broń>_cios` (w dłoni pusty, na pasku dalej ikona) i w tym samym
   miejscu, z tą samą wielkością pokazuje model `reka_<broń>`. Model rośnie, robi zamach i trafia dokładnie w ticku
   obrażeń.
3. **Powrót.** Model maleje do dłoni, a przedmiot wraca na swoje miejsce. Gdy kolejny klik już czeka, broń nie wraca
   do końca, tylko przechodzi w następny cios.

- Gracz ma swój model, który siedzi na nim i obraca się razem z jego wzrokiem (gra gracza rusza nim sama, więc nie ma
  opóźnienia). Inni widzą drugi, ustawiony według ciała gracza (`Hands`).
- Ruchy to dane: `walka/ruch.yml` (opis pól na górze pliku). Kiedy co pokazać, liczy czysta klasa `vfx/Handling`,
  położenia `vfx/Grip` i `vfx/Swing`. Smugi za głowicą i wszystko, co dzieje się na ziemi, jest dalej w `efekty.yml`.
- Obrażenia, zasięgi i czasy się nie zmieniły.
- Serwer nie przenosi do innego świata gracza, na którym siedzi model. Dlatego model znika przed każdą komendą,
  przy otwartym oknie, przy wyjściu z pokoju i sekundę po ostatnim ciosie.
- Testy: `HandlingTest`, `GripTest` i `WeaponInHandsTest` (każdy atak ma ruch, głowica jest w miejscu obrażeń w ticku
  obrażeń, ruch zaczyna się dokładnie tam, gdzie jest przedmiot w dłoni).
- **Do sprawdzenia w prawdziwej grze** (tu się nie da): czy klik z wyłączonym „pacnięciem” dalej dochodzi do serwera
  (jeśli nie, wystarczy w `WeaponItems.still` dać `WHACK` z czasem 1), czy zamiana przedmiotu na model jest gładka
  i czy przy szerokim polu widzenia (FOV powyżej 70) przeskok wielkości na początku nie razi.

Kolejna broń w dłoni: dopisz ją do `SWINGING` w `resourcepack/legendy_weapons.py`, wygeneruj paczkę, wpisz do
`_w_dloni` jej położenie w ręce i dodaj ruch dla każdego jej ataku. Testy powiedzą, czego brakuje i co nie trafia.

Kolejna broń: (1) dopisz jej kształty w `legendy_attacks.py`, (2) efekty ataków, `prep_`, `hit_` i `burst_` nowego
motywu w `efekty.yml` i broń na liście `_wlasne`, (3) dźwięki w `legendy_attack_sfx.py` i wpisy w `dzwieki.yml`,
(4) `vfx` i `sfx` przy każdym ataku w `bronie.yml`. `./gradlew build` sprawdza, że niczego nie brakuje, że młot
albo klinga jest na dole dokładnie w ticku obrażeń i że dźwięk trafienia gra tylko przy trafieniu.

## Wydajność i ustawienia

| Limit | Wartość | Gdzie |
|---|---|---|
| cząsteczek na jedną warstwę naraz | 12 | `Budget.PER_PUFF` |
| cząsteczek na jeden efekt | 64 | `Budget.PER_EFFECT` |
| cząsteczek na gracza na sekundę | 160 | `Budget.PER_SECOND` |
| cząsteczek na pokój na sekundę | 480 | `Budget.ROOM_PER_SECOND` |
| modeli efektów na gracza | 24 / 64 / 100 (NISKIE / STANDARDOWE / WYSOKIE) | `Quality.displays` |
| modeli efektów w pokoju | 260 | `Ledger.ROOM` |
| błyskawic łańcuchowych naraz | 24 | `VfxStage.link` |

- Gdy brakuje miejsca, znikają najpierw warstwy ozdobne, potem najstarsze; błysk trafienia (`key`) znika ostatni.
  Ozdobna warstwa nie wypchnie ważnej (`Ledger`).
- Sprzątanie: każda warstwa ma swój koniec; silnik usuwa modele po animacji, przy wyjściu gracza (`Fray.forget`),
  przy końcu pokoju (`Fray.clear`) i każdy efekt starszy niż 20 s. Modele nie są zapisywane ze światem
  (`setPersistent(false)`), więc restart serwera też ich nie zostawi. Zmiana świata = wyjście z pokoju.
- Modele efektów widać z 80% zwykłej odległości encji.

Ustawienia gracza (Zbrojownia, ikona „Jakość efektów”):

- **LPM: jakość NISKIE / STANDARDOWE / WYSOKIE.** Zapis jak dotąd w `Loadout.quality` (0, 2, 3). Stare zapisy
  działają: dawna „Średnia” (1) czyta się jako STANDARDOWE, dawna „Ultra” (3) jako WYSOKIE.
- **PPM: efekty innych graczy: pełne / uproszczone / ukryte.** Zapis w `Loadout.others`, w tym samym tekście co
  bronie (pole `@inni:<n>`; starsza wersja pluginu je pomija, więc zapis czyta się w obie strony).
  „Uproszczone” = tylko podstawowe warstwy i mniej cząsteczek, „ukryte” = nic poza błyskiem trafienia.
  Błysk trafienia, liczby obrażeń, paski życia i ostrzeżenia wrogów widać zawsze.
- Każdy gracz dostaje swoją wersję: warstwy są ukrywane per gracz (`hideEntity`), cząsteczki wysyłane per gracz.

## Podglądy

`python3 resourcepack/legendy_preview.py weapon <id> plik.png` (albo `all <folder>`): dla każdego ataku pasek
pięciu klatek (po jednej na takt), z motywem broni, wrogiem w zasięgu i dodatkowym wierszem „pudło”. Skrypt liczy
takty tak samo jak `Beats` i pokazuje właściwą klatkę animowanych tekstur. Nie pokazuje świecenia ani ruchu
cząsteczek. Arkusze wszystkich broni: `/mnt/project-files/legendy-wylegarnia/vfx/`.

Broni z własnymi atakami ten skrypt nie rysuje. Ich film z dźwiękiem i narzędzie, które go robi (prawdziwy kod
wtyczki w MockBukkit, obraz w przeglądarce), są w `/mnt/project-files/legendy-wlasne-ataki/`.

## Pliki

- `vfx/Beats`, `Beat`: plan ticków ataku. `vfx/Layer.on`, `Timeline.planned`: warstwy na planie.
- `vfx/Pose`: gdzie stoi i jak jest obrócona każda kopia warstwy. `vfx/Motifs`: broń → motyw, lista własnych. `vfx/Ledger`, `Budget`: limity. `vfx/Quality`, `Others`: ustawienia.
- `VfxStage`: jedyny kod dotykający gry (tworzy, animuje, sprząta modele).
- `Fray`: `started` → `cast` (start efektu razem z atakiem), `release` → `stage.aim`, `tick` (pudło → `missed`),
  `strike` → `struck` (efekt trafienia), `landed` → `stage.hold`, `zap` → `stage.link`, `forget` → `stage.forget`.

## Czego nie da się ocenić bez gry

- Czy zbieranie energii w pierwszej osobie nie przeszkadza w celowaniu i czy trafia w okolice broni (model w ręce
  rysuje klient, serwer nie zna jego dokładnej pozycji).
- Barwienie, półprzezroczystość i animowane tekstury na prawdziwym kliencie; płynność interpolacji przy lagach.
- Czy przy 4 graczach z pomocnikami limity są dobrze dobrane (liczby są ostrożne, do strojenia w `Budget`,
  `Ledger`, `Quality`).
- Ataki obszarowe typu „linia” (np. Przypływ) trafiają wszystkich w jednym ticku, a fala wizualnie dopiero płynie:
  to stara mechanika, nie zmieniana (zakaz ruszania balansu).
- Animacji ręki gracza nie da się zmienić (klient vanilla): ruch broni oddaje zamach z gry plus efekt.
