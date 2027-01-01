# Łowcy Okazów

Gra w łapanie zwierząt, plugin `MchostingLowy` (moduł `lowy`). Własna gra w gatunku „strzelaj, łap, zarabiaj”: nazwa, mapa, zwierzęta, broń i liczby są nasze.

## Jak się gra

1. Gracz staje na podeście i strzela z łuku albo kuszy w głąb tunelu. Strzały lecą prosto (bez opadania) i nikogo nie ranią: trafione zwierzę zostaje złapane. Za krawędź podestu nie da się przejść, ale strzały lecą dalej.
2. Po trafieniu broń odgrywa swój atak ([ataki 22 broni](lowcy-ataki-broni.md)), a potem jest losowanie: od gracza lecą dwie kostki, odbijają się i lądują przy zwierzęciu, a dookoła wyskakują klocki z krainy (`DiceThrow`, `RollRing`, `RollBlocks`). Innych zwierząt gracz wtedy nie widzi, wracają zaraz po losowaniu. Na ekranie jest szczęście strzału („Szczęście ×6”), na końcu nazwa zwierzęcia. Zwykłe wyniki trwają krótko, rzadkie dłużej i mają większe efekty (cząsteczki, totem, piorun, fajerwerki). Od „Legendarnego” wszyscy w grze widzą ogłoszenie.
3. Losuje się rozmiar (Duży ×2, Wielki ×4, Ogromny ×10, Olbrzymi ×30, Kolosalny ×100) i umaszczenie (Srebrne ×2, Złote ×5, Szmaragdowe ×15, Diamentowe ×50, Netherytowe ×200, Tęczowe ×1000). Rzadkość („Rzadki”, „Super rzadki”, „Epicki”, „Legendarny”, „Mityczny”, „Boski”, „Kosmiczny”) wynika z szansy obu razem. W zagrodzie większe zwierzęta są naprawdę większe, a rzadkie umaszczenia świecą w swoim kolorze i iskrzą.
4. Tunel ma 16 stref, od podestu w głąb: Łąka, Las, Sawanna, Pustynia, Dżungla, Bagno, Wyspa grzybowa, Tajga, Szczyty, Tundra, Jaskinie, Głębiny, Karmazynowy las, Wypaczony las, Dolina dusz (Nether) i Kraina Endu. Każda jest osobnym krajobrazem z własną bramą i budowlami (tabela niżej, „Krainy tunelu”) i ma swoje zwierzęta (3–5 gatunków, ostatni rzadki). Nad wejściem do strefy wisi duży napis z nazwą i wymaganym zasięgiem. Zwierzęta w zagrodach chodzą (nie wychodzą z niej). Strzała znika nad strefą, której gracz jeszcze nie odblokował. Zwierzęta nie gonią się ani nie atakują i nie wychodzą ze swojej strefy.
5. Zasięg: każdy gracz ma przy swojej zagrodzie własną strzelnicę. Wchodzi na złoty blok, gra go tam blokuje (Shift, żeby zejść), a pasek u góry pokazuje zasięg i postęp do następnej strefy. Broń strzela tam sama, 60 razy na minutę, w miejsce, na które gracz patrzy. Każde trafienie w tarczę daje zasięg, a trafienie w złote pole trzy razy tyle. Pole po dwóch strzałach przesuwa się w inne miejsce, zawsze z dala od celownika, więc stojąc bez ruchu nie da się go trafić (`TrainingDrill`). Po 15 minutach bez ruchu myszką broń odpoczywa, aż gracz znowu nią ruszy. Na cudzy złoty blok nie da się wejść.
6. Przy zagrodzie stoją dwa drewniane szyldy do kliknięcia, zawsze zwrócone w stronę placu (`YardSign`, miejsca w `Plot`): lepsza tarcza obok tarczy (okrągła tarcza na dwóch słupkach, każdy z 18 poziomów ma swój wygląd) i większa zagroda po lewej stronie bramy (10 → 12 → 14 → 16 → 20 → 24 → 30 → 36 → 42 miejsca, od 30 z piętrem). Każdy z 10 poziomów ma własną budowlę: łąka, leśna polana z drzewami, wiśniowy sad z czerwoną bramą, bursztynowy fort, szkielet morskiego potwora, lodowa korona, kuźnia z kowadłem nad bramą, kryształowy pałac, planeta z pierścieniem i zorza (`PenBuild`, `PenLandmark`). Budowla nigdy nie wychodzi poza działkę. Po kupnie kamera przez 3 sekundy pokazuje zagrodę z góry, bloki obracają się w nowe od bramy, zwierzęta podskakują, a na ekranie pojawia się nazwa poziomu (`PenView`, `PenUpgradeEffect`). Działa to też wtedy, gdy gracz kupuje z daleka. Nad bramą, też nieruchomo, wisi nick właściciela i ile zarabia na sekundę. W menu zagrody jest przełącznik „Wstawiaj najlepsze samo” (na początku wyłączony): miejsca same zajmują zwierzęta, które zarabiają najwięcej. Ręczny wybór go wyłącza. W „Twoje zwierzęta” (albo na tabliczce największej zagrody) jest „Wygląd zagrody”: gracz stawia za darmo budowlę dowolnego kupionego poziomu, a miejsca i zarobek zostają z najwyższego. W budowlach bez piętra wszystkie zwierzęta stoją na dole. Kupno kolejnego poziomu pokazuje jego budowlę, odrodzenie zaczyna od Łąki.
7. Tryb celownika: wejście na deskę na krawędzi podestu zamienia gracza w niewidzialną kamerę nad tunelem. W/A/S/D przesuwa ją jak przy zwykłym chodzeniu, czyli względem tego, gdzie patrzy gracz (ze sprintem szybciej), najdalej do czerwonej ściany, Shift wychodzi. Po strzale kamera leci za strzałą lub kulą, potem wraca. Odległość strzału liczy się od podestu.
8. Czerwona ściana: każdy gracz widzi (tylko u siebie) czerwoną szklaną ścianę za swoją ostatnią odblokowaną strefą. Zwierząt za nią nie widać. Strzały i inni gracze przez nią przechodzą, bo to bloki tylko „na pokaz”.
9. Sklep: na targu za działkami stoją handlarze, nasze postacie z animacją ([postacie.md](postacie.md); Rusznikarz: broń, Optyk: ulepszenia, Płatnerz: tarcze, Hodowca: zwierzęta, Bankier), a szmaragd na pasku otwiera ten sam sklep w każdej chwili: sklep z bronią (12 łuków i kusz z enchantami, potem 4 pistolety i karabiny: strzał kliknięciem bez strzał, wbudowana luneta; każda broń ma własny atak i dźwięki; bez paczki zasobów pistolety wyglądają jak motyki), ulepszenia, tarcze, lista zwierząt (wstaw/zdejmij, sprzedaj, „Wstaw najlepsze”).
10. Ulepszenia: Luneta (zoom: przytrzymaj prawy przycisk, puść, żeby strzelić tam, gdzie celujesz; bez lunety widać zwierzęta do 70 m, każdy poziom lunety +60 m), Szczęście (+20% szczęścia za poziom), Cięciwa (+10% szybkości strzał za poziom).

Zarabiają tylko zwierzęta w zagrodzie i tylko wtedy, gdy gracz jest w grze. Za mcoiny są klucze do skrzyń, kuźnia blasku i [dodatki do strzału](lowcy-ataki-broni.md#dodatki-do-strzału): iskierki, wstęga i finał, które są tylko ozdobą, oraz [klasy](#klasy), które dają bonus.

## Klasy

Klasę kupuje się tylko za mcoiny (decyzja Fiqa z 23.12.2026, świadomy wyjątek: nie da się jej zdobyć grą). Gracz może mieć wszystkie cztery, ale nosi jedną naraz i tylko ona działa.

| Klasa | Bonus | Poziom 1 | Poziom 2 | Poziom 3 |
|---|---|---|---|---|
| Bogacz | monety z zagrody | +15% | +30% | +50% |
| Strzelec | zasięg z treningu | +30% | +60% | +100% |
| Szczęściarz | szczęście przy strzale | +30% | +60% | +100% |
| Kupiec | ceny broni i ulepszeń | −15% | −30% | −50% |

- Poziomy kosztują 100, 300 i 900 mcoinów (`klasy:` w `skrzynki.yml`), kupuje się je po kolei.
- Pierwsza kupiona klasa zakłada się sama. Zmiana jest za darmo, ale raz dziennie (do północy czasu polskiego): inaczej gracz zbierałby monety jako Bogacz i kupował jako Kupiec. Świeżo kupioną klasę można założyć od razu.
- Bonus mnoży wynik, razem z bonusami z odrodzeń. Klasy zostają po odrodzeniu.
- Dodatkowe monety Bogacza nie liczą się w konkursie, który liczy monety zarobione ([konkurs](#konkurs-o-minecraft-premium)). W tym do 15 stycznia liczy się stan konta, więc się liczą.
- Sprzedaje je typek w kapturze (`lowcy/paser`) w ciemnym kącie między stoiskami Optyka i Płatnerza (`DarkCorner`). Gdy gracz podejdzie na 9 kratek, typek szepcze „psst” (`Whispers`): dymek i nagranie widzi i słyszy tylko ten gracz, najwyżej raz na minutę i dopiero po odejściu. W trakcie samouczka milczy.
- To samo okno (`ClassesScreen`, `ClassesWindow`) otwiera szmaragd na pasku (Sklepy gier) i `/lowy klasy`.

## Konkurs o Minecraft Premium

Pierwsze miejsce wygrywa konto Minecraft Premium. Tabelę widać pod TAB, a konkurs, zasadę i datę także w powitaniu na czacie (`PrizeRace` w `core-api`). Terminy i to, co się liczy, są w jednym miejscu: `RaceCalendar`.

- **Konkurs do 15 stycznia 2027** (decyzja Fiqa z 29.12.2026): grudniowy konkurs trwa dalej, 1 stycznia nic się nie kończy. Wygrywa, kto ma najwięcej monet na koncie o północy z 15 na 16 stycznia. Zakupy i odrodzenie zabierają więc miejsca, a liczą się wszystkie monety, także ze skrzyń i z klasy Bogacz. Obsługa, która może sobie dodać monety komendą `/lowyadmin monety` (Właściciel, Admin, Architekt i operatorzy), nie bierze w nim udziału.
- **16–31 stycznia** nie ma konkursu, pod TAB jest tylko nick zwycięzcy. 31 stycznia jest pełny reset.
- **Od 1 lutego** nowy konkurs co miesiąc. Liczą się monety zarobione od pierwszego dnia miesiąca (`RaceScore`): zakupy i odrodzenie ich nie zabierają, a monety ze skrzyń i od obsługi się nie liczą.

Wynik gra zapisuje w sekundzie końca konkursu do `plugins/MchostingLowy/zwyciezcy.txt` (zwycięzca, jego monety, drugie i trzecie miejsce), pisze do konsoli i ogłasza na czacie. Gdy serwer wtedy nie działa, robi to po starcie, najpóźniej 14 dni po końcu. Tego pliku nie kasuj przy resecie: to jedyny zapis, kto wygrał.

## Skrzynie

Trzy skrzynie (drewniana, złota, diamentowa) stoją na placu po obu stronach tunelu. Ceny kluczy, nagrody i wagi są w `skrzynki.yml` (`skrzynki:`).

- **Najechanie celownikiem** (do 10 kratek, `CrateBoards`): skrzynia się uchyla, a nad nią staje tablica ze wszystkimi nagrodami i szansami. Widzi ją tylko ten, kto patrzy. Tablica ma zawsze tę samą wielkość na ekranie, więc z bliska i z daleka czyta się tak samo.
- **Klik** (lewy albo prawy, z każdego miejsca, z którego widać tablicę) otwiera okno „Skrzynie” (`CratesScreen`, układ w `CratesWindow`): trzy zakładki, kafelki nagród z procentami i przyciski ×1, ×5, ×10.
- **Płacenie** (`CrateOrder`): najpierw idą klucze gracza, brakujące dokupują się same za mcoiny. ×5 i ×10 pyta drugim kliknięciem, gdy choć jeden klucz trzeba dokupić.
- **Rzadkość** karty wynika z szansy (`CrateRank`): od 15% zwykła, od 5% rzadka, od 2% epicka, poniżej legendarna. Kolor i głośność animacji idą za rzadkością.
- **Animacja** (`CrateShow`, przebieg w `CrateOpening`): kamera podlatuje do skrzyni, klucz przekręca się w zamku, skrzynia wybucha światłem. Przy jednej skrzyni przelatuje rząd kart i zatrzymuje się na wygranej, przy 5 i 10 wylatują zakryte karty i odkrywają się po kolei, najrzadsza na końcu. Pierwszy Shift pokazuje wygraną, drugi kończy.
- Nagroda jest wylosowana i klucze zabrane, zanim animacja się zacznie. Gracz dostaje nagrodę w chwili, gdy karta ją pokaże, albo od razu, gdy animacja skończy się inaczej (wyjście z serwera, zmiana świata, restart).
- Bez paczki zasobów działa zwykłe okno z ikonami i koło losujące (`CrateWheel`).

Wygląd rysują skrypty w `resourcepack/`: `skrzynie.py` (modele skrzyń), `lowy_skrzynki_art.py` (karty, klucze, tablice, światła), `lowy_skrzynki_gui.py` (okno i litery), `lowy_skrzynki_sfx.py` (dźwięki). `CratePicturesTest` pilnuje, żeby wszystko, co gra rysuje i gra, było w paczce.

## Liczby

Wszystkie liczby są w czystych klasach Javy (bez Bukkit), łatwo je zmienić i przetestować:

| Co | Gdzie |
|---|---|
| Strefy i wymagany zasięg | `Zone` |
| Zwierzęta, zarobek na sekundę, jak często się pojawiają | `Species` |
| Rozmiary i umaszczenia (szanse, mnożniki), rzadkość | `Size`, `Finish`, `Rarity` |
| Losowanie przy złapaniu | `CatchRoll` |
| Broń (cena, szczęście, szybkość strzał) | `Weapon` |
| Tarcze treningowe | `TargetTier` |
| Ulepszenia (luneta, szczęście, cięciwa) | `Upgrade` |
| Wygląd broni (enchanty, smugi i dźwięki bez paczki) | `WeaponLook` |
| Dodatki do strzału (ceny, wzory, próba) | `ShotExtra`, `ExtraStyle`, `ShotWardrobe`, `skrzynki.yml` |
| Klasy (bonusy, poziomy, zmiana raz dziennie; ceny w `skrzynki.yml`) | `HunterClass`, `HunterClasses` |
| Rozbudowa zagrody | `PenUpgrade` |
| Wygląd poziomów zagrody | `PenStyle`, `PenBuild`, `PenLandmark` |
| Wybrany wygląd zagrody | `Hunter.penLook`, okno `Menus.penLooks` |
| Stan gracza i zakupy | `Hunter` |
| Zapis gracza | `HunterCodec` (plik `plugins/MchostingLowy/gracze/<uuid>.properties`) |
| Mapa (koordynaty i bloki) | `Layout`, `MapPlan` |
| Wydarzenia w krainach (zwierzęta, wielkość, nagroda, godziny) | `ZoneEvent`, `EventPath` |
| Krajobraz każdej krainy tunelu | `Lands`, `Land…` (jedna klasa na krainę), `LandCanvas`, `LandTrees`, `LandHouses` |

## Mapa

Świat `lowy` (pusty, bez generowania terenu). `/lowyadmin generuj` stawia mapę z `MapPlan`:

- plac ze spawnem (0, 64, -4), patrzy na południe,
- podest do strzelania (z 0..6, y 63), a za nim tunel (x -28..28, z 7..1356): pola na y 57, 84 bloki na strefę od z 12, sufit na y 92,
- mały plac (z -6..-1) i zaraz za nim 5 zagród w jednym rzędzie, każda z podwórkiem: złoty blok strzelnicy, okrągła tarcza 8 bloków dalej (model z paczki, `resourcepack/lowy_trening.py`) i dwa szyldy.
- Po obu stronach wylotu tunelu stoją podium z rankingami oraz trzy skrzynie. Targowisko jest za działkami. Podczas pierwszego wybudzenia starszej mapy plugin przebudowuje sam plac, wylot tunelu i cały tunel (ok. 20 sekund, gracze czekają z napisem „Przygotowujemy tunel”). Działki i zagrody zostają.

### Krainy tunelu

Każda kraina ma 84 bloki długości i własny układ terenu. Środek (po 11 bloków w obie strony, od 5 do 14 bloków nad podłogą) jest zawsze pusty: tamtędy lata kamera i strzały. Zwierzęta chodzą po dolinie na środku (18 bloków w każdą stronę), nie po zboczach i za domami.

| Kraina | Co w niej jest |
| --- | --- |
| Łąka | rzeczka, wiatrak, stodoła z polem, balon, wielki dąb |
| Las | olbrzymie drzewa z domkami, mosty linowe, ruiny kaplicy |
| Sawanna | baobab, wodopój, skała, obóz |
| Pustynia | kręty wąwóz w paski, dwa skalne mosty, świątynia, oaza |
| Dżungla | wodospad i rzeka, schodkowa świątynia, kamienna głowa, bambusy |
| Bagno | rzeka przez środek, mangrowce, chata wiedźmy, kładki |
| Wyspa grzybowa | wielkie grzyby, domki w grzybach, tarasy |
| Tajga | chaty drwali, zamarznięte jezioro, wieża |
| Szczyty | przełęcz, zamek, wodospad, chmury, most |
| Tundra | łuk z lodu, statek w lodzie, igloo, zorza |
| Jaskinie | rozłupana geoda, tory górników, zielone jezioro |
| Głębiny | szklany tunel pod wodą, kolumny, wrak, korale |
| Karmazynowy las | wodospady lawy, bastion |
| Wypaczony las | most twierdzy, rozdarty portal, półki z grzybów |
| Dolina dusz | brama w paszczy czaszki, żebra olbrzyma, ogień dusz |
| Kraina Endu | wąski ląd nad przepaścią, wyspy, filary, wieża miasta; na samym końcu galaktyka |

Kraina ma też swój biom Minecrafta (`Land.biome`): od niego zależy kolor trawy, wody, nieba i mgły oraz dźwięki tła. Losowe zmiany bloków w świecie `lowy` są wyłączone (gamerule `randomTickSpeed` 0), żeby lód nie topniał, a pnącza nie rosły.

Po zmianie wyglądu krain trzeba zmienić kolor znacznika `MapPlan.TUNNEL_MARK`: wtedy istniejące tunele przebudują się same, gdy gra będzie je budzić.

Każdy gracz rezerwuje jedno miejsce przy wejściu, zanim wybierze działkę. Nikt nie czeka na mapę, bo zawsze jest obudzona kopia z miejscem, także gdy nikogo nie ma i zaraz po restarcie (`TunnelPool`). Gdy w każdym tunelu zostało najwyżej jedno wolne miejsce (czyli wszedł czwarty gracz), gra od razu przygotowuje następną kopię, 512 kratek dalej na wschód: budzi zapisaną albo stawia nową. Nowi gracze trafiają najpierw tam, gdzie ktoś już jest. Gdy pustych kopii jest więcej niż jedna, nadmiarowe po 30 sekundach zasypiają: znikają obiekty gry i teren z pamięci, a bloki zostają na dysku. Wejście zakrywa ekran ładowania (`LoadingScreen`), aż gracz dostanie cały plac i początek tunelu, najdłużej 6 sekund. Dla 200 graczy potrzeba 40 tuneli. Faktyczna pojemność zależy od hostingu. Liczbę kopii pamięta plik `plugins/MchostingLowy/mapa-zbudowana`, a `/lowyadmin generuj` najpierw czyści cały teren mapy (także stare bloki z poprzednich wersji), a potem przebudowuje wszystkie kopie.

Dołączanie do znajomego (`FriendVisits`): z listy znajomych albo `/znajomi dolacz <nick>`, z lobby lub prosto z innej kopii mapy. Gdy obok znajomego jest miejsce, gracz trafia od razu do niego, a znajomy widzi napis, kto dołącza. Gdy kopia jest pełna, znajomy dostaje okno „Przenieść Was razem na wolną wyspę?”. Tak: obaj przechodzą do pustej kopii albo takiej z dwoma miejscami, razem z zagrodą i zwierzętami. Nie, Esc albo brak odpowiedzi przez 20 sekund: dołączający gra w innej kopii i przez minutę nie może zapytać tej samej osoby ponownie. Okno czeka, aż znajomy skończy oglądać losowanie i zamknie menu. Gdy w tym czasie zwolni się miejsce, gracz dołącza bez pytania.

Gra ustawia w świecie `lowy` zasięg widzenia 32 chunki i poziom trudności „łatwy” (żeby potwory w ogóle istniały; nikogo nie atakują). Zwierzęta z daleka widać dopiero, gdy serwer pozwala je pokazać: plugin sam dopisuje do `spigot.yml` `entity-tracking-range` 400 dla świata `lowy` i działa to po jednym restarcie serwera. Gracz widzi tyle, ile ma ustawione w „zasięgu renderowania”.

Zwierzęta na polach i w zagrodach oraz napisy nie zapisują się ze światem: plugin tworzy je od nowa po starcie.

### Wydarzenia w krainach

Dwa razy w każdym pięciominutowym cyklu, między jednym safari a drugim (120 i 210 sekund po jego początku), w krainach, w których ktoś akurat celuje, zaczyna się wydarzenie. Trwa do 38 sekund. Każda kraina ma własne (`ZoneEvent`):

| Kraina | Wydarzenie | Co się dzieje |
| --- | --- | --- |
| Łąka | Deszcz kurczaków | kurczaki spadają na kolorowych spadochronach |
| Las | Wataha | wilki biegną za swoim wodzem |
| Sawanna | Wielka galopada | konie, osły i lamy pędzą przez całą sawannę |
| Pustynia | Karawana | wielbłądy z ładunkiem, pierwszy wiezie złoto |
| Dżungla | Klucz papug | wielkie papugi krążą nad rzeką |
| Bagno | Żabie skoki | olbrzymie żaby przeskakują rzekę |
| Wyspa grzybowa | Skoczna rodzina | muuchomory odbijają się jak piłki |
| Tajga | Króliki z nor | wielkie króliki wyglądają z nor i chowają się |
| Szczyty | Kozy na graniach | kozy skaczą nad przełęczą |
| Tundra | Król śniegu | wielki niedźwiedź biegnie tam i z powrotem, małe za nim |
| Jaskinie | Pajęcze nici | pająki zjeżdżają na niciach ze stropu |
| Głębiny | Przebudzenie | wardeny wychodzą z ziemi, ryczą i zakopują się |
| Karmazynowy las | Szarża hoglinów | trzy grupy biegną prosto na gracza |
| Wypaczony las | Otwarte portale | z ośmiu portali co chwilę coś wychodzi |
| Dolina dusz | Wędrówka dusz | z ziemi wznoszą się duchy, widać tylko ich kontur |
| Kraina Endu | Znikające olbrzymy | endermany przenoszą się co trzy sekundy |

- Zwierzęta z wydarzenia są większe i świecą na biało, więc widać je z drugiego końca krainy. Pierwsze z nich świeci na złoto i sypie iskrami.
- Złote daje szczęście ×5 i co najmniej rozmiar Wielki, pozostałe szczęście ×2 i co najmniej umaszczenie srebrne. Nic nie kosztuje i nic nie jest za mcoiny.
- Złapane zwierzę kurczy się do zwykłej wielkości, kiedy ruszają kostki. Złapane w powietrzu losuje się tam, gdzie je trafiono, a klocki z krainy wiszą dookoła niego.
- Gracz czyta nazwę wydarzenia i podpowiedź raz, potem nad paskiem widzi, ile sekund zostało. Na 15 sekund przed startem odlicza je ten sam pasek. Zegar safari pokazuje też czas do wydarzeń. Na koniec na czacie jest liczba złapanych okazów.
- Drogi zwierząt liczy `EventPath` (czysta klasa z testami). Przed startem losuje kilka dróg i bierze tę, na której stoi najmniej drzew i domów. Spadochrony, nici, ładunki, nory i portale to `EventProp`, dźwięki i cząsteczki `EventFx`, a przebieg `ZoneShow`.
- `/lowyadmin wydarzenie` od razu zaczyna wydarzenie krainy, w którą celuje administrator.

Kiedy kamera pokazuje losowanie, w kadrze jest tylko złapane zwierzę i klocki z krainy. Inne dzikie zwierzęta, zdobycze innych graczy i rekwizyty wydarzeń (spadochrony, nici, ładunki) znikają na ten czas temu jednemu graczowi z oczu (`HuntGame.updateSight`) i wracają, gdy kamera rusza z powrotem. Kto strzela z podestu bez kamery, widzi zwierzęta cały czas. Tak samo znika trawa i inne rośliny dookoła złapanego zwierzęcia i na drodze do kamery (`Clearing`): tylko u tego gracza i tylko na czas losowania, świat się nie zmienia. Miejsce dla kamery wybiera `HuntGame.clearView`: jak najbliżej strony gracza, ale tak, żeby ściana, drzewo ani górka nie zasłaniały zwierzęcia i kostek; w razie potrzeby kamera staje wyżej. Shift w czasie losowania od razu pokazuje wynik, a drugi Shift kończy pokaz (`HuntGame.skipRoll`). Nagroda jest zapisana już przy trafieniu, więc pomijanie niczego nie zmienia.

## Na później

- Wejście z kompasu w hubie (teraz `/lowy`).
- Własne tekstury zwierząt (paczka zasobów).
- Ranking najlepszych łowców, zadania dzienne, wydarzenia (np. podwójne monety na godzinę dla wszystkich).

## Moc strzału i trafienia (13.12)

Każdy strzał i trafienie ma „czuć się mocno” (zasady z filmików o efektach „juicy”). Liczby są w `ShotFeel` (czysta klasa z testami), efekty w `HuntGame` (`kick`, `Reveal.impact`, `Reveal.popup`).

- Strzał: z paczką zasobów własny dźwięk i atak broni ([opis](lowcy-ataki-broni.md)), bez paczki dźwięk Minecrafta za każdym razem trochę inny (±10%), do tego świst, a przy broni palnej i trójzębach huk, i iskry przy lufie. Lekki odrzut do tyłu (nie w kamerze celownika i nie na strzelnicy, bo tam gracz stoi w miejscu). Broń palna i trójzęby odpychają mocniej niż łuki.
- Celność: każdy strzał leci dokładnie w to, na co wskazuje celownik (`HuntGame.aim`), także w ruchu. Minecraft sam odchyla strzały i trójzęby losowo do około 1 stopnia i wypuszcza je tuż pod okiem, więc z daleka mijały małe zwierzęta albo zahaczały o brzeg klocka. Wielostrzał wypuszcza dwie boczne strzały pod kątem 10 stopni.
- Lot: atak broni, a bez paczki ślad, który jest ciągłą linią (cząsteczki co pół kratki) z jasnym punktem na czubku.
- Trafienie: zwierzę odskakuje odrobinę w kierunku strzału, wzdryga się (animacja zranienia), miga na biało przez 3 ticki i nadyma się (×1,4, potem wraca). Iskry lecą dalej w kierunku strzału, jest błysk, trzask i uderzenie.
- Po losowaniu nad zwierzęciem wyskakuje „+X ⛁/s” (albo „+X ⛁”, gdy od razu poszło na sprzedaż): podskakuje, unosi się i znika po 1,5 s. Im rzadsze zwierzę, tym większy napis.
