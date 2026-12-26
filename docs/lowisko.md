# Jak złowić Lewiatana (Wielkie Łowisko)

Gra nazywa się „Jak złowić Lewiatana” (nazwa od Fiqa z 26.12.2026, wcześniej roboczo „Wielkie Łowisko”). Nazwa jest zapisana w jednym miejscu, w `core-api/.../FishingGame.java`; biorą ją stamtąd gra, hub i obrazki paczki (`resourcepack/game_names.py`). Po zmianie nazwy uruchom `python3 resourcepack/sidebar_art.py`. W kodzie, komendach i plikach zostaje krótkie `lowisko`.

**W budowie od 25.12.2026.** Etap 1 (Port i samo łowienie) i etap 2 (otwarte morze z pięcioma wyspami, łódki, 20 wędek, wielkie ryby i mapa) są na serwerze testowym od 26.12.2026. Etap 3 to drzewko postaci. Wchodzą tylko Właściciel i Admin (uprawnienie `mchosting.budowa.wejscie`), komendą `/lowisko`, kafelkiem w menu gier albo bramą w hubie (głowa Lewiatana na końcu alejki). Pozostali gracze widzą tam „Otwarcie wkrótce”. Żeby otworzyć ją dla wszystkich, usuń `"lowisko"` ze zbioru `GAMES` w `core-api/.../UnderConstruction.java`.

## Na czym polega gra

Łowisz ryby, sprzedajesz je za muszelki, kupujesz lepszą wędkę i łódkę, a łódką dopływasz tam, gdzie ryby są więcej warte. Biletów nie ma: na każdą wyspę płynie się samemu. Muszelki zdobywa się tylko grą, za mcoiny nic tu nie kupisz.

Na pasku są: wędka (1), łódka (2), mapa morza (3), album (4), drzewko postaci (5) i drzwi do huba (9). Między nimi pojawiają się z czasem róg (6), mewa (7) i Złota Rybka (8). Do huba wraca się drzwiami, komendą `/lowisko wyjdz` albo `/spawn`. Postęp zapisuje się sam.

## Jak się łowi

1. Zarzuć wędkę prawym przyciskiem, z pomostu, brzegu albo pokładu łódki. Po 3 do 8 sekundach podpływa ryba, widać i słychać bąbelki.
2. Gdy spławik zniknie i pojawi się „!”, kliknij prawym. Masz na to 1,6 sekundy. Kliknięcie w pierwszych 0,65 sekundy to szybkie zacięcie: pasek zaczyna od 45% zamiast 30%.
3. Na pasku trzymaj rybę w swoim polu. Spacja (albo Shift) przesuwa pole w prawo, puszczenie w lewo. Ryba stoi, mruga i patrzy tam, gdzie zaraz skoczy, a potem skacze. Ryba w polu: pasek rośnie. Poza polem: spada, ale dopiero po 0,2 sekundy.
4. Pierwszej ryby nie da się zgubić, a hol rusza dopiero po pierwszym naciśnięciu. Kto ani razu nie wypuści ryby z pola, dostaje na karcie „Idealny hol!”.
5. Każdego dnia (liczy się czas w Polsce) rybak daje świeżą przynętę: przy następnych 30 braniach szczęście jest większe o 20%. Przynęta czeka do trzech dni, więc dzień przerwy niczego nie zabiera (`Bait`).

Na każdej wyspie żyją 24 gatunki, razem 120 (`Species.java`). Szanse są w `Rarity.java`: zwykła 55%, niezwykła 27%, rzadka 12%, epicka 4,8%, legendarna 1%, mityczna 0,2%. Mutacje (`Mutation.java`): Błyszcząca 1 na 15, Lodowa 1 na 60, Złota 1 na 200, Widmowa 1 na 1000. Ryby od epickiej wzwyż wychodzą z wody ze słupem światła (`Fanfare`).

## Wyspy

| Wyspa | Wody | Ryby warte | Pierwsza łódka, która tam dopłynie | Tytuł za pełną stronę albumu |
|---|---|---|---|---|
| Port Latarnia | spokojne | 1 raz | Tratwa (na start) | Latarnik |
| Koralowa Zatoka | spokojne | 3,5 raza | Tratwa | Poławiacz Pereł |
| Zamarznięty Fiord | lodowe | 8 razy | Kuter | Władca Lodu |
| Wulkaniczna Grota | gorące | 18 razy | Parowiec | Serce Wulkanu |
| Zatopione Miasto | sztormowe | 40 razy | Fregata | Odkrywca Głębin |

Zbyt słabą łódkę prąd zawraca na granicy wód, a napis mówi, która da radę (`Edge`). Pomiędzy wyspami jest 15 małych miejsc: wraki, skały, ruiny, wyspa rozbitka, tratwa piratów i Czarna Otchłań. Każda okolica ma własną porę dnia, pogodę i dźwięki, osobno dla każdego gracza (`Climate`, `Mood`, `Aurora`).

## Łódki

| Łódka | Miejsca | Kratek na sekundę | Cena |
|---|---|---|---|
| Tratwa | 1 | 5 | na start |
| Łódź Wiosłowa | 2 | 7 | 900 |
| Żaglówka | 2 | 10,5 | 3 200 |
| Kuter | 3 | 8,5 | 5 500 |
| Parowiec | 3 | 10 | 30 000 |
| Fregata | 4 | 11,5 | 150 000 |
| Widmowy Okręt | 4 | 14 | za wszystkie 27 miejsc na mapie |

- Kliknij łódką przy wodzie albo pomoście. W płynie tam, gdzie patrzysz, S cofa, Shift wysadza na brzeg. Drugi gracz wsiada kliknięciem w łódkę. Dwa kliknięcia łódką na wodzie wołają holownik do Portu. Tak samo wraca ktoś, kogo kolega zostawił na wyspie, na którą nie dopłynie żadna jego łódka.
- Łowi się z pokładu tak samo jak z brzegu. Łódka stoi, dopóki żyłka jest w wodzie.
- Szkutnik sprzedaje pięć ulepszeń: Napęd, Ładownia z lodem, Latarnia, Echosonda i Wyciągarka (`Upgrade.java`). Widać je na łódce i zostają po zmianie łódki na lepszą.

## Wędki

Trzy wędki sprzedaje wędkarz na każdej wyspie (Port ma jeszcze Bambusową na start i patyk). Każda oprócz pierwszych trzech ma własną moc (`Power.java`, liczy ją `Knack`). Trzech nie da się kupić:

- **Wędka Tęczowa** za cały album (120 ryb),
- **Wędka Tytana** za 10 rodzajów wielkich ryb,
- **Wędka Lewiatana** za 10 łusek Lewiatana.

Ceny są w `Rod.java`: Port 1 200 do 2 600, Zatoka 3 000 do 4 500, Fiord 11 000 do 17 000, Wulkan 40 000 do 58 000, Miasto 140 000 do 200 000.

## Drzewko postaci

Gracz ma poziom, widać go na pasku doświadczenia. XP dostaje za ryby (im rzadsza, tym więcej), nowe gatunki, idealne hole, skrzynie, odkryte miejsca, ćwiartki mapy i wielkie ryby (`Practice`). Każdy poziom to jeden punkt do wydania w drzewku. Całe drzewko to 33 punkty, czyli poziom 34, dla zwykłego gracza ok. 10 godzin gry. Za poziomy powyżej są muszelki. Za mcoiny nie ma ani punktów, ani XP.

| Gałąź | Pierwsza | Druga | Trzecia | Szczyt |
|---|---|---|---|---|
| Siła | Pewny chwyt: pole na pasku szersze o 5, 10, 15% | Mocna żyłka: straty mniejsze o 12, 24, 36% | Szarpnięcie: raz w holu prawy przycisk, pasek skacze o 12, 20% | Błyskawiczne zacięcie: klik w 0,35 sekundy od brania i zwykła, niezwykła albo rzadka ryba wyskakuje bez holu |
| Szczęście | Dobra zanęta: czekanie krótsze o 6, 12, 18% | Szczęśliwy haczyk: 5, 10, 15% szczęścia | Bystre oko: wykrzyknik w kolorze ryby | Ławica: średnio po co szóstym idealnym holu pięć ryb bierze od razu |
| Żegluga | Wiatr w plecy: łódki szybsze o 5, 10, 15% | Luneta: odsłania szerszy kawałek mapy | Zryw: spacja na łódce, 1,6 raza szybciej przez 3 albo 5 sekund, potem 20 sekund przerwy | Róg mórz: woła wielką rybę z tych wód, raz na 10 minut |
| Handel | Targowanie: rybak płaci więcej o 3, 6, 9% | Skarby z dna: średnio co 80., potem co 50. branie to skrzynia | Mewa kurier: sprzedaż ryb z każdego miejsca | Złota Rybka: co setna ryba, jedno z trzech życzeń |

- Następna umiejętność otwiera się po pierwszym stopniu poprzedniej, szczyt po całej reszcie gałęzi, a korona po czterech szczytach. Koroną jest mały Lewiatan, który pływa przy łódce gracza (`Pet`, `Calf`) i nic nie ułatwia.
- W końcu można mieć wszystko, więc nie ma złych wyborów i nic nie trzeba cofać.
- Życzenia Złotej Rybki (`Wish`): muszelki, XP albo ryba, której brakuje w albumie na tych wodach.
- Kto grał przed drzewkiem, dostaje XP za to, co już zrobił (`Practice.before`).
- Nazwy, opisy i liczby są w `Skill.java`, zasady w `Skills.java`, okno w `SkillWindow.java`, a jego obrazki robi `resourcepack/lowisko_skills.py`.

## Wielkie ryby

Dwanaście rodzajów (`Giant.java`), od Suma Olbrzyma do Lewiatana. Łowi się je tylko z łódki.

1. Pod wodą pływa duży cień. Zarzuć spławik blisko niego.
2. Po napisie „WIELKA RYBA!” kliknij prawym.
3. Hol ma od 2 do 6 rund, pasek na górze pokazuje, ile zostało. Przez cały czas ryba ciągnie łódkę. Trzecia przegrana runda ją uwalnia.
4. Na końcu ryba wyskakuje, dostajesz zdjęcie do albumu i muszelki, a ona odpływa. Za kolejne zdjęcie tego samego rodzaju jest piąta część nagrody.

Płetwal i Lewiatan pływają po otwartym morzu, więc ich nagroda zależy od najdalszej wyspy, na której był gracz (`Giant.pays`). Lewiatan przypływa do Czarnej Otchłani o każdej pełnej godzinie i wpół do, na 8 minut. Zapowiedź jest 3 minuty i minutę wcześniej. Każdy, kto wygra z nim choć jedną rundę, dostaje łuskę.

## Mapa morza

Na początku całe morze jest pod chmurami. Chmury odsuwają się tam, gdzie gracz przepłynie, a z Latarnią na łódce szerzej. Znak „?” pokazuje, że w pobliżu coś jest. Za każde z 27 miejsc są muszelki, tak samo za 25, 50, 75 i 100% mapy (`Voyage`). Obrazek mapy powstaje z tego samego kodu co wyspy (`ChartArt`), więc po zmianie wyspy sam się zgadza.

Mapa wzięta do ręki jest duża, a z wędką w ręce mała kopia leży w drugiej dłoni. Widać na niej innych graczy, a z Echosondą także wielkie ryby.

## Sprzedawcy i okna

Rybak skupuje ryby (`NetWindow`), wędkarz sprzedaje wędki (`RodWindow`), szkutnik łódki i ulepszenia (`BoatWindow`), kronikarz pokazuje album (`AlbumWindow`), ten sam, co na pasku. Album ma pięć stron wysp, stronę wielkich ryb i stronę odkrytych miejsc. Tablica z boku (`Panel`) podpowiada następny cel (`Tasks`).

## Ceny i tempo

Ceny są sprawdzone na udawanych graczach (`GrowthSim`, wynik w `lowisko/build/rozwoj/rozwoj.txt`). Zwykły gracz dopływa na Zatokę po ok. 10 minutach, na Fiord po 1,5 godziny, na Wulkan po 3,5 godziny i do Miasta po 6 godzinach. Pierwszy punkt do drzewka ma po 2 do 3 minutach, poziom 10 po godzinie. `GrowthTest` nie przepuści zmiany cen, która to zepsuje.

## Świat

Świat `lowisko_morze_v1` powstaje z kodu przy starcie serwera: `Sea` zna wszystkie wyspy, a każda wyspa (`Isle`) podaje swój ląd, budynki, przystań, sprzedawców i miejsca do odkrycia. Po zmianie lądu albo budynków podnieś numer w nazwie świata w `LowiskoPlugin`, bo gotowe kawałki świata nie budują się same od nowa. Pod wulkanem i w grotach `Sea.floor` to szczyt skały, więc o głębokość pytaj bloki świata.

## Paczka zasobów

Skrypty uruchamiaj w tej kolejności, bo ostatni robi ikony do okien z gotowych modeli:

1. `python3 resourcepack/lowisko.py`: ryby (rzeźby w `lowisko_fish*.py`), pasek holu i światła wyjścia z wody. Każda wyspa ma jedną wspólną paletę 16 na 16 kolorów, a mutacja to ta sama ryba z inną paletą.
2. `python3 resourcepack/lowisko_boats.py`: łódki z ulepszeniami i plik `lodki.json` (miejsca do siedzenia).
3. `python3 resourcepack/lowisko_rods.py`: wędki.
4. `python3 resourcepack/lowisko_giants.py`: wielkie ryby, ich cienie i plik `wielkie.json` (ruch części).
5. `python3 resourcepack/lowisko_map.py`: znaki na mapie, okna i ikony, także drzewko (`lowisko_skills.py`) oraz mewa i Złota Rybka (`lowisko_charms.py`).

Modele przedmiotów używają tylko małych palet, bo wspólny obrazek przedmiotów jest prawie pełny (`ItemAtlasTest`). Dźwięki: `resourcepack/lowisko_sfx.py`, opis w [lowisko-dzwieki.md](lowisko-dzwieki.md).

## Próby

Drzewko otwiera też komenda `/lowisko drzewko`. Komendy do prób, tylko dla Właściciela i Admina:

- `/lowisko poziomy <1-60>`: tyle poziomów od razu; 33 wystarczą na całe drzewko,
- `/lowisko rybka`: Złota Rybka z życzeniem,
- `/lowisko ryba <ryba> [mutacja]`: następna złowiona ryba,
- `/lowisko wielka <ryba>`: cień wielkiej ryby 14 kratek przed graczem, także przy pomoście; `lewiatan` woła Lewiatana,
- `/lowisko wedka <wędka>`: dowolna wędka do ręki,
- `/lowisko poziom latwy|sredni|trudny`: trudność holu.

Testy pilnują między innymi, że: przy zwykłym internecie da się złowić każdą rybę (`ReelTest`), do każdego miejsca łowienia, sprzedawcy i odkrycia da się dojść, a statek przepłynie z Portu na każdą wyspę (`HarbourTest`), łódka nie przepływa przez pomosty (`HullTest`), znaki na mapie się nie zasłaniają (`ChartTest`; obrazki w `lowisko/build/mapa`), umiejętności działają tak, jak mówią ich opisy (`SkillTest`, `ReelTest`, `KnackTest`), a każda ryba, wędka i łódka ma model w paczce.
