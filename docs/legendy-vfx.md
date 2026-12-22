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
| 1 przygotowanie | od startu ataku do końca zamachu (`windup`) | broń w dłoni rośnie i bierze zamach, wokół niej zbiera się jej motyw |
| 2 ruch | tick wypuszczenia ciosu | broń uderza: łuk cięcia, pchnięcie, pocisk, smuga za klingą |
| 3 kontakt | tick, w którym wchodzą obrażenia (`windup + 1`) | fala uderzeniowa, pierścień, błysk |
| 4 trafienie | ten sam tick, na trafionym wrogu | efekt trafienia motywu: odłamki, rozprysk, gwiazdy |
| 5 wygaszanie | 2 ticki po ostatnim trafieniu, długość = `recovery` (4–12 ticków) | stygnące pęknięcia, opadające liście, gasnąca konstelacja |

- Warstwy zamachu są rysowane na 6 ticków i rozciągane na prawdziwy zamach broni (sztylety 1–2 ticki, młot 7–10).
  Zamach krótszy niż 2 ticki nie pokazuje przygotowania, bo nie byłoby go widać.
- Warstwy wygaszania są rysowane na 8 ticków i rozciągane na powrót broni do gotowości. Lekka broń zostawia krótki
  ślad, ciężka świeci dłużej.
- Efekt trafienia startuje w tym samym ticku, w którym gra nalicza obrażenia, liczbę obrażeń i odrzut (to samo
  wywołanie w `Fray.strike`). Zatrzymanie klatki po ciężkim ciosie (`hitstop`) zatrzymuje też efekt.
- Efekt trafienia jest tylko przy prawdziwym trafieniu. Pudło to sam zamach: bez błysku i bez dźwięku trafienia.
- Pociski: „kontakt” to tick wystrzału; efekt trafienia pojawia się, gdy pocisk doleci.
- Unik cofa tylko zwykły albo mocny cios, który dopiero się zaczął (`Fighter.stray`, pierwszy tick). Jego efekt i
  dźwięk zamachu znikają razem z nim (`VfxStage.recall`, `Sfx.recall`), więc nie widać ciosu bez obrażeń.
  Umiejętności i ultimate unik przed trafieniem nie przerywa, bo gracz już za nie zapłacił.
- Test `VfxPlanTest` puszcza każdy przycisk każdej z 20 broni przez prawdziwą logikę walki (`Fighter`) i sprawdza,
  że tick kontaktu z planu to dokładnie tick obrażeń.

## Motywy broni

Każda z 20 broni ma motyw, którego nie nosi żadna inna. Od motywu zaczynają się nazwy jej kształtów w paczce i
wspólnych efektów jej ataków. Tabela jest w `efekty.yml` (klucz `_motywy`).

| Broń | Motyw | Pomysł |
|---|---|---|
| Terron (Młot Tytana) | tytan | młot z dłoni rośnie i sam uderza, a ziemia pod nim pęka |
| Ignar (Miecz Feniksa) | feniks | w ostrzu siedzi feniks i z każdym ciosem wychodzi bardziej |
| Kazen (Katana Wiatru) | wiatr | najpierw widać cienką linię cięcia, potem otwiera się z niej podmuch |
| Feral (Rękawice Bestii) | bestia | pięści zmieniają się w łapy wielkiego zwierza, na końcu staje cała bestia |
| Umbra (Sztylety Cienia) | cien | każdy cios powtarza cień |
| Vortex (Kusza Mechaniczna) | neon | prawdziwa maszyna: rozkłada się, strzela, wyrzuca łuski |
| Nereus (Trójząb Oceanu) | woda | trójząb ciągnie wodę: strumienie, wir, gejzery, fala z wielorybem |
| Hyora (Lodowa Katana) | lod | cięcie zamarza w powietrzu i dopiero potem pęka |
| Solaris (Włócznia Światła) | swiatlo | słońce: promienie, znak na wrogu, włócznie spadające z nieba |
| Grimor (Księga Zaklęć) | atrament | kartki, litery i pieczęcie wychodzą z otwartej księgi |
| Raigen (Ostrze Burzy) | piorun | każde cięcie to wyładowanie, na końcu prawdziwa burza z deszczem |
| Astra (Łuk Gwiazd) | gwiazda | strzały zostawiają gwiazdy, a linie między nimi rysują konstelacje |
| Hanami (Ostrze Sakury) | sakura | cięcia z płatków; wyrasta wiśnia, którą ostatni cios ścina |
| Noctis (Kosa Otchłani) | kosa | kosa otwiera ciemność: lej, szczelina pełna gwiazd, siły wrogów płyną do gracza |
| Arcanum (Kostur Arcymaga) | pryzmat | kryształ rozszczepia światło, złote kręgi przeskakują jak zamek sejfu |
| Draven (Wielki Miecz Smoka) | smok | w mieczu siedzi smok: skrzydła, łapa, ogon, głowa, na końcu cała paszcza |
| Crimson (Ostrze Krwi) | rubin | czerwone wstęgi twardnieją w kryształ; bez krwi i ran, bo grają też młodsi |
| Chronos (Katana Czasu) | czas | zegar: klatki, wskazówki, cios i jego echo; czas cofa się i staje |
| Nebula (Miecz Galaktyki) | galaktyka | mgławice, planety, kometa, czarna dziura i nowa galaktyka |
| Eternum (Ostrze Stwórcy) | stworzenie | światło, z którego coś powstaje: łąka, drzewa, brama i ogród |

Co widać i słychać w każdym ataku każdej broni, opisuje dokument „Własne ataki broni w Legendach”
(https://claude.ai/artifact/TRdurd35JxPZB4EZ6te1mN).

Pęknięcia, kałuże, pieczęcie i tarcze zegarów to płaskie modele tuż nad podłogą. Żaden blok mapy się nie zmienia.
Żaden efekt nie zmienia obrażeń, zasięgu ani czasu ataku.

## Bronie z własnymi atakami

Prośba Fiqa z 22.12.2026: „każda broń ma mieć swoje sfx vfx”, ataki mają odzwierciedlać broń. Lista jest w
`efekty.yml` (klucz `_wlasne`); są na niej **wszystkie 20 broni**. Taka broń ma:

- osobny efekt dla każdego ciosu, umiejętności i ultimate (nazwa z `vfx` w `bronie.yml`);
- `prep_<motyw>` (zamach), `hit_<motyw>` (trafienie), `glance_<motyw>` (mniejszy ślad na pozostałych wrogach tego
  samego ciosu), `burst_<motyw>` (wybuch pocisku), a dla pocisków także `turn_` (odbicie albo zawrócenie), `stuck_`
  (koniec w ścianie) i `spent_` (koniec w powietrzu);
- `<vfx>_na_wrogu`: to, co jeden atak zostawia na każdym trafionym (lód, łańcuchy, liczby run), i `<vfx>_skok` dla
  ataku, który skacze od wroga do wroga;
- własne dźwięki (`dzwieki.yml`, opis w `docs/legendy-sfx.md`) i własne ruchy (`ruch.yml`, niżej).

Nic wspólnego nie jest na nią nakładane. Dla broni spoza listy zostają `slash_a`, `hit`, `burst` i obrys pola
(`contact_*`): dostanie je nowa broń, zanim ktoś narysuje jej ataki.

- Kształty rysuje `resourcepack/legendy_attacks_<broń>.py` (obrazki w `PICTURES`, modele w `models()`), już w kolorach
  (`tint: none`), każdy w 4 stopniach przezroczystości. Pędzle są w `legendy_attack_kit.py`, składanie paczki w
  `legendy_attacks.py`. Wspólne białe kształty (`legendy_fx.py`) zostały dla reakcji żywiołów i broni bez własnych ataków.
- Wszystkie możliwości warstw są opisane na górze `efekty.yml`. Pozy liczy czysta klasa `vfx/Pose`, bez Bukkit.
- „Ziemia” (`model: ground`) to kopie bloków, które naprawdę leżą pod efektem, pokazane jako `BlockDisplay`. Gdzie
  podłogi nie ma (dziura, woda), brany jest blok spod środka ataku, a w ostateczności kamień.
- Skórki kolorów (`WeaponSkin`) nie zmieniają barwy tych kształtów.

### Efekt ma być tam, gdzie obrażenia

Pole ataku liczy `StrikePath` (koło, stożek, prostokąt, kilka mniejszych pól). Efekt musi je pokazywać i stać na wrogu
w chwili obrażeń, inaczej gracz widzi cios obok celu. Co z tego wynika:

- Cios trafia od razu w całym polu, a gra rysuje kształty 1,5–2 ticki później. Dlatego to, co ma być na wrogu w chwili
  obrażeń, zaczyna się w ticku −1 albo −2 (`beat: contact`), a fala czy pęknięcie biegnie już w końcówce zamachu.
- Każde kolejne trafienie liczy się z miejsca, w którym gracz stoi i patrzy **w tej chwili** (wyjątek: atak na wskazane
  miejsce i doskok). Pole `hit: k` przywiązuje warstwę do trafienia numer k (od 0): idzie z graczem aż do niego i
  dopiero tam zostaje. Bez tego drugi cios idącego gracza stałby za jego plecami.
- `start` i `life` są włącznie: `start: 2, life: 4` widać w tickach 2–6. Zatrzymanie klatki po ciosie (`hitstop`)
  zatrzymuje też efekt.
- Przy skoku w nowe miejsce (`blink`) wszystko od wypuszczenia ciosu dzieje się już w nowym. Coś, co ma zostać w starym,
  to `at: trace, every: 60, start: -1` bez `beat`.

### Żeby było widać walkę

- Między oczami gracza a bronią nie stawiaj dużych obrazków; duże rzeczy kładź na ziemi, za wrogiem albo nad salą.
- Obrazek zwrócony do gracza (`face`) i płaski kształt świecą tylko do 45° przechyłu, potem gra rysuje je ciemne.
  Pudełko z `glow` wygląda szaro, więc światło rób obrazkiem.
- Błyski trafień i liczby obrażeń maleją, gdy są tuż przed oczami (`Pose.nearby`, `Pose.legible`, liczone dla gracza,
  który stoi najbliżej).
- Szybka seria (`Move.flurry`: co najmniej 5 trafień, nie rzadziej niż co 5 ticków) pokazuje nad każdym wrogiem jedną
  liczbę, do której dodają się kolejne trafienia. Osobne liczby zasłaniały cały ultimate. Tak samo sumuje się leczenie.
  Gdy wrogowie stoją w kupie, ich sumy ustawiają się jedna nad drugą.
- Przyciągnięty wróg zatrzymuje się 2,2 bloku od gracza (`Targeting.drawn`), mniej więcej tam, gdzie i tak by stanął.
  Wcześniej wpadał w same oczy i zasłaniał cały atak.
- Boki obrazków muszą być wielokrotnością 16. Jeden inny obrazek obniża jakość całego zestawu tekstur z daleka.

### Jedna broń: uderza ta, którą gracz trzyma

Fiq, 22.12.2026: „klikam, pacam młotkiem w Minecrafcie i większy młot się pojawia”; ma być „klikam i uderzam”. Po
obejrzeniu młota: „To jest ta animacja, świetnie to wygląda. Robimy resztę.” Tak uderza teraz **każda** z 20 broni
(lista `_w_dloni` w `walka/ruch.yml`). W każdej chwili widać dokładnie jedną broń:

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
- Ruchy to dane: `walka/ruch.yml` (opis pól na górze pliku). Broń w parze (rękawice, sztylety) ma osobny ruch każdej
  ręki, kusza i księga zmieniają po drodze kształt (`look`), trójząb, kosa i włócznia mogą wylecieć z dłoni
  (`look: rzucona`) i do niej wrócić (`<vfx>_powrot`). Kiedy co pokazać, liczy czysta klasa `vfx/Handling`, położenia
  `vfx/Grip` i `vfx/Swing`.
- Serwer nie przenosi do innego świata gracza, na którym siedzi model. Dlatego model znika przed każdą komendą,
  przy otwartym oknie, przy wyjściu z pokoju i sekundę po ostatnim ciosie. Koniec walki przerywa też atak, który
  jeszcze trwa (`Fray.clear`).
- **Serwer zapomina, kto co widzi.** Zaraz po teleporcie daleko kawałek mapy na chwilę znika razem z modelami, a
  CraftBukkit kasuje wtedy `showEntity` i `hideEntity`. Gracz po wejściu do lochu nie widział swojego zamachu.
  `Hands.reveal` sprawdza to co tick i pokazuje model od nowa. Pilnuj tego przy każdym obiekcie „tylko dla jednego”.
- Testy: `HandlingTest`, `GripTest` i `WeaponInHandsTest` (każdy atak ma ruch, broń jest w miejscu obrażeń w ticku
  obrażeń, ruch zaczyna się dokładnie tam, gdzie jest przedmiot w dłoni), `OwnAttacksTest` (komplet efektów i dźwięków,
  limity, koniec efektu).

### Nowa broń po kolei

1. Model broni w `legendy_weapons.py`, jej nazwa na liście `SWINGING` tam i na liście `WEAPONS` w `legendy_attacks.py`.
2. Kształty w nowym pliku `legendy_attacks_<broń>.py`, dźwięki w `legendy_attack_sfx_<broń>.py` (nazwa broni na liście
   `APART` w `legendy_attack_sfx.py`, inaczej budowanie skasuje jej nagrania).
3. `efekty.yml`: motyw, `_wlasne` i efekty z listy wyżej; `dzwieki.yml`: nuty; `bronie.yml`: `vfx` i `sfx` ataków.
4. `ruch.yml`: położenie w dłoni w `_w_dloni` i ruch każdego ataku.
5. `./gradlew build` powie, czego brakuje, co nie trafia w tick obrażeń i co się nie mieści w limitach.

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

- Gdy brakuje miejsca, znikają najpierw warstwy ozdobne, potem to, co dzieje się na wrogach (wielu trafionych nie
  rozbierze więc ataku, który ich trafia), a główne kształty ataku (`lod: low`) na samym końcu. Błysk trafienia
  (`key`) nie liczy się do limitu gracza. Wśród równych znikają najstarsze (`Ledger`).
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

Filmy wszystkich ataków oczami gracza, z dźwiękiem, są w `/mnt/project-files/legendy-wlasne-ataki/`. Narzędzie, które
je robi (prawdziwy kod wtyczki w MockBukkit, obraz w przeglądarce), leży tam w `zrodlo/podglad-atakow.tgz`.

`python3 resourcepack/legendy_preview.py effect <nazwa> plik.png` rysuje osiem klatek jednego wspólnego efektu (np.
reakcji żywiołu). Tryby `weapon` i `all` działają tylko dla broni bez własnych ataków, a takich dziś nie ma.

## Pliki

- `vfx/Beats`, `Beat`: plan ticków ataku. `vfx/Layer.on`, `Timeline.planned`: warstwy na planie.
- `vfx/Pose`: gdzie stoi i jak jest obrócona każda kopia warstwy. `vfx/Motifs`: broń → motyw, lista własnych. `vfx/Ledger`, `Budget`: limity. `vfx/Quality`, `Others`: ustawienia.
- `VfxStage`: jedyny kod dotykający gry (tworzy, animuje, sprząta modele).
- `Fray`: `started` → `cast` (start efektu razem z atakiem), `release` → `stage.aim`, `tick` (pudło → `missed`),
  `strike` → `struck` (efekt trafienia), `landed` → `stage.hold`, `zap` → `stage.link`, `forget` → `stage.forget`.

## Co sprawdzone na prawdziwym serwerze, a czego nie da się ocenić bez gry

22.12.2026 wszystkie 100 ataków przeszło próbę na prawdziwym serwerze Paper 26.3 z programem, który udaje graczy
(`/mnt/project-files/legendy-wlasne-ataki/zrodlo/proba-serwer-legendy.tgz`): stojąc, w marszu, z unikiem w różnych
chwilach, z `/spawn` i wyjściem z serwera w środku ataku, u bossów wszystkich krain, w dwóch całych lochach i we dwóch.
Obrażenia wchodzą, efekty znikają co do jednego, broń zawsze wraca do dłoni, najwyżej około 84 modele naraz i 239 KB
na sekundę do gracza (ultimate kuszy i sztyletów).

Dopiero prawdziwa gra pokaże:

- czy klik przy wyłączonym „pacnięciu” zawsze dochodzi do serwera (serwer go przyjmuje; jeśli gra gracza by go nie
  wysyłała, wystarczy w `WeaponItems.still` dać `WHACK` z czasem 1);
- czy zamiana przedmiotu na model jest gładka i czy przy szerokim polu widzenia (FOV powyżej 70) przeskok wielkości na
  początku nie razi;
- barwy, półprzezroczystość i animowane tekstury na prawdziwym kliencie, płynność przy lagach i głośność dźwięków;
- czy przy 4 graczach z pomocnikami limity są dobrze dobrane (liczby są ostrożne, do strojenia w `Budget`, `Ledger`,
  `Quality`).
