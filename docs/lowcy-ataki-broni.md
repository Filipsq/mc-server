# Łowcy: ataki 22 broni

Każda broń ma własny atak: inny pocisk, inną scenę przy zwierzęciu, własne modele z paczki i własne dźwięki. Atak to tylko wygląd. Jeden strzał zawsze łapie jedno zwierzę, a szczęście, ceny i szybkość strzelania są takie jak wcześniej (`Weapon`).

Broń uderza 0,35–0,7 s po trafieniu, a kostki wylatują z ręki tuż przed uderzeniem, więc losowanie nie czeka na koniec sceny (najdłuższa trwa 1,7 s). Ten sam atak widzą i słyszą (ciszej) inni łowcy na tej samej wyspie, od naciągania w rękach strzelającego do końca sceny, gdy dzieje się bliżej niż 96 bloków od nich. Nie widzi go tylko ten, kto właśnie ogląda losowanie swojego zwierzęcia.

| Broń | Lot | Przy zwierzęciu | Co słychać |
|---|---|---|---|
| Łuk myśliwego | strzała ciągnie linę | lina owija zwierzę i zaciska się na kołkach | świst liny, zaciśnięcie i trzask |
| Łuk cisowy | żywa strzała z liśćmi | z ziemi wyrastają korzenie, a za nimi drzewko | pękająca ziemia, trzask drewna |
| Kusza traperska | bełt na łańcuchu | żelazne sidła otwierają się i zatrzaskują | sprężyna, metalowy zatrzask, łańcuch |
| Łuk elfi | trzy strzały ze światła | krąg run, słup światła, kwiaty i motyle | dzwonki run, miękki rozkwit |
| Kusza strażnika | kopia ze światła i dwie tarcze | cztery tarcze zamykają zwierzę, z nieba spada wielki miecz | uderzenia tarcz, stal miecza |
| Łuk płomieni | kula ognia | krąg ognia rośnie w wir i wybucha | huczący ogień, wybuch, żar |
| Kusza burzy | trzy pioruny z siatką prądu | nad zwierzęciem zbiera się chmura i uderza piorun | buczenie prądu, grzmot |
| Łuk mrozu | lodowa strzała | szron, kolce i bryła lodu, która pęka i rozsypuje się | zamarzanie, dwa pęknięcia, rozbite szkło |
| Łuk dusz | czaszka i trzy duchy | cztery dłonie z ziemi chwytają zwierzę | jęk, głuche uderzenie, śmiech czaszki |
| Kusza Endu | bełt skacze między portalami | trzy portale strzelają w zwierzę, potem wszystko zapada się w punkt | portale, świsty, wybuch Endu |
| Łuk smoka | mały smok | smok okrąża zwierzę i nurkuje w nie z góry | skrzydła, ryk, wybuch |
| Łuk gwiazd | gwiazda z warkoczem | nad zwierzęciem świeci gwiazdozbiór i spada gwiazda po gwieździe | dzwonki coraz wyżej, wielka gwiazda |
| Pistolet | pocisk w zwolnionym tempie | celownik zaciska się i robi czerwony, trafienie, łuska spada | klik celownika, trafienie, brzęk łusek |
| Rewolwer | złoty pocisk | bębenek obraca się i strzela sześć razy, spada gwiazda szeryfa | bębenek, seria, dzwon gwiazdy |
| Karabin | pocisk tropiący | ślady łap, dron namierza zwierzę, trzy kule | sonar, dwa piknięcia, trzy strzały |
| Snajperka | pocisk na szynie ze światła | satelita celuje z góry i strzela słupem światła | coraz szybsze pikanie, promień z orbity |
| Strzelba burzy | stożek kul prądu | klatka z cewek, prąd zbiera się w kulę i uderza | rosnące trzaski, implozja z grzmotem |
| Łuk feniksa | płonący ptak | ptak nurkuje, spala się i odradza z popiołu | skrzydła, krzyk ptaka, wybuch, odrodzenie |
| Kusza otchłani | kula ciemności z mackami | szczelina z okiem, sześć macek wciąga zwierzę na chwilę pod ziemię | pomruk głębi, ciężkie uderzenie |
| Działo gwiezdne | małe słońce z planetami | słońce zapada się w czarną kulę i wybucha | narastający świst, supernowa |
| Trójząb głębin | trójząb w spirali wody | basen, płetwa rekina, skok i kłapnięcie zębami | woda, szczęki, wielki plusk |
| Trójząb sztormu | trójząb w pierścieniach wiatru | trąba powietrzna unosi zwierzę, trzeci piorun trafia | wicher, dwie iskry, grzmot |

Podczas naciągania łuku, ładowania kuszy i zamachu trójzębem przy broni zbiera się jej żywioł i słychać naciąganie. Kto puści łuk bez strzału, przestaje je słyszeć.

## Dodatki do strzału

Każdy atak z tabeli jest darmowy i cały. Za mcoiny gracz dokłada do niego nową warstwę, samą ozdobę: strzał nie staje się od niej lepszy ani szybszy (decyzja Fiqa z 23.12: dodatek, a nie „chamski paywall”). Dodatek kupuje się raz i działa z każdą bronią.

| Dodatek | Cena | Co robi |
|---|---|---|
| Iskierki | 200 | krążą wokół broni w rękach, a przy naciąganiu zbierają się wokół strzały i otwiera się przed nią wieniec; strzał je rozdmuchuje |
| Wstęga | 100 | dwie wstęgi owijają drogę strzału, a potem trafione zwierzę, i wiszą chwilę w powietrzu |
| Finał | 150 | 2 ticki po uderzeniu za zwierzęciem otwiera się wielki obraz: kwiat wiśni, galaktyka, ogon feniksa albo trzy fajerwerki |

- Sklep: `/lowy dodatki`, szmaragd na pasku („Dodatki do strzału” w oknie skrzynek) albo sekcja Łowców w `/kosmetyki`. Pierwszy klik w cenę pyta „Kupić?”, dopiero drugi płaci. Kupiony dodatek włącza się i wyłącza w tym samym miejscu. Ceny są w `skrzynki.yml` (`dodatki:`).
- Wzór jest jeden dla wszystkich dodatków i zmienia się go za darmo: Sakura, Galaktyka, Feniks (do kompletu z aurami) albo Żywioł broni. Żywioł bierze wygląd z broni w ręce: Łuk mrozu sypie śnieżynkami, Łuk dusz duszkami, Trójząb głębin kroplami.
- „Strzał na próbę”: gracz włącza za darmo wszystkie trzy dodatki w wybranym wzorze i ma je, aż trafi jedno zwierzę. Ten sam wzór można wypróbować znowu po 10 minutach, inny od razu.
- Ślady strzałów, które były w sklepie wcześniej, nie są już sprzedawane. Kto ma ślad, dalej go ma (przycisk obok drzwi zmienia go albo wyłącza) i dostał Wstęgę za darmo.
- Kto celuje z podestu, jest niewidzialną kamerą, więc iskierki w jego rękach widać tylko na placu i na podeście. Lot, wstęgę i finał widzą wszyscy.

## Jak to jest zbudowane

- `ShotShow` to atak jednej broni: `draw` (naciąganie), `fly` (lot), `hit` (scena), `blow` (tick uderzenia), `lift` i `spin` (co dzieje się ze zwierzęciem), `view` (kamera). Każda broń ma swoją klasę `*Shot`, wybiera je `ShotShows`.
- Klasy ataków nie znają Bukkita. Rysują na `ShotStage`: w każdym ticku podają wszystko, co ma być widać. `ShotScreen` zamienia to na modele (`ItemDisplay`), cząsteczki i dźwięki dla strzelającego i dla innych łowców. To, co jest tylko dla jednych oczu, rysuje się na `stage.only(…)`.
- `DressedShot` nakłada dodatki na dowolny atak, sam atak się nie zmienia: `SparkExtra`, `RibbonExtra`, `ShotFinale` i cztery finały. Ich wygląd to `ExtraLook` (3 wzory i 12 żywiołów), a co gracz ma i nosi, pamięta `ShotWardrobe`. Iskierki wokół broni w ręce są częścią jej modelu w paczce (`custom_model_data`), serwer nic wtedy nie rysuje.
- Atak działa tylko z paczką zasobów. Bez niej gra pokazuje zwykłą smugę i dźwięki Minecrafta (`WeaponLook`).
- Modele: `resourcepack/lowy_shots*.py` zapisuje je do `pack/` jako `mchosting:lowy/strzal/<nazwa>`, a `resourcepack/lowy_extras.py` dodatki jako `mchosting:lowy/dodatki/<wygląd>_<kawałek>`. Okno sklepu maluje `resourcepack/lowy_extras_gui.py` (liczby muszą być takie same jak w `ExtrasWindow`).
- Dźwięki: `python3 resourcepack/lowy_sfx.py <folder z warstwami>` miksuje 107 plików do `resourcepack/audio/lowy/` i wpisuje zdarzenia `lowy.bron.<broń>.<moment>` i `lowy.bron.dodatki.<wzór>.<moment>` do `audio/sounds.json`. Warstwy (nagrania pojedynczych rzeczy: lina, sidła, grzmot) leżą poza repozytorium, w plikach projektu: `lowcy-bronie-podglad/zrodlo/sfx/`.
- `WeaponAttackTest` odgrywa każdy atak od naciągania do końca na zwierzętach pięciu wielkości. Sprawdza, czy w paczce są wszystkie modele i dźwięki, czy uderzenie ma dźwięk i czy naraz nie ma za dużo modeli (dziś najwięcej 65). `ShotExtrasTest` robi to samo ze wszystkimi dodatkami w każdym wzorze (dziś najwięcej 94, zwykle 40–60).

## Jak zmienić albo dodać atak

1. Nowa klasa `NazwaShot implements ShotShow` i linijka w `ShotShows.of`.
2. Modele w `lowy_shots*.py`, dźwięki jako funkcja o nazwie broni w `lowy_sfx.py`. Dźwięk zaczyna się w tym ticku, w którym atak go woła (tick to 0,05 s).
3. `./gradlew :lowy:build`, a na końcu paczka: `python3 resourcepack/generator.py --zip-only`.
