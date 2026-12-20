# Łowcy Okazów: balans broni

Stan kodu: gałąź `claude/ultimate-server-polish` z 20.12.2026 (nocna zmiana). Analiza sprzed decyzji Fiqa. 20.12 wprowadzone: 6B (od Pistoletu każda broń strzela co 12 ticków, trójząb: przerwa 2 ticki; ceny bez zmian) i 7A (każde zaklęcie coś daje, `Charm.java`: Moc i Przeszycie +4% szczęścia na poziom, Przywołanie burzy +10% szczęścia, Płomień +10% i Przebicie +5% na poziom szybkości strzał, Odrzut +10%, Nieskończoność +10%, Niezniszczalność +3% na poziom i Naprawa +5% zasięgu z treningu). Liczby w tabelach poniżej są sprzed tych zmian.
Numery wierszy w odnośnikach mogą się przesunąć po kolejnych zmianach.
Liczby z kodu mają podany plik i wiersz (np. `Weapon.java:12`). Liczby z zasad samego Minecrafta są oznaczone „(MC)”.
Wszystko, co oznaczyłem jako **szacunek**, zależy od założeń opisanych przy tabeli.
Skróty dla dużych liczb: tys. = 10³, mln = 10⁶, mld = 10⁹, bln = 10¹², bld = 10¹⁵, tryl. = 10¹⁸.

## Najważniejsze w skrócie

1. **Zasięg nie zależy od broni.** Daje go tylko tarcza treningowa. Broń zmienia jedynie to, jak często da się trafić w tarczę. Gra liczy najwyżej 1 trafienie na 0,6 s, czyli 100 na minutę.
2. **Niektóre droższe bronie strzelają wolniej od tańszych.** Działo gwiezdne, Snajperka i oba trójzęby trenują wolniej niż darmowy Łuk myśliwego. Przy strzelaniu z podestu Łuk mrozu, Łuk smoka, Karabin, Snajperka, Działo i oba trójzęby dają mniej na minutę niż tańsza broń przed nimi.
3. **Każda kolejna broń kosztuje 10 razy więcej**, a średnia wartość złapanego zwierzęcia rośnie tylko o 12–28%. Powód: szczęście powyżej 1 działa jak pierwiastek.
4. **Za Krainą Endu jest „ściana”.** Do Rewolweru broń kupuje się co kilka minut. Od Karabinu każda kosztuje od 40 minut do 2 dni zbierania monet. Odrodzenie zabiera broń, więc ostatnich 6–8 broni gracz prawie nie zobaczy.
5. **Działają tylko 2 zaklęcia z opisu broni:** Szybkie ładowanie i Wielostrzał. Moc, Odrzut, Płomień, Przebicie, Nieskończoność, Przeszycie, Przywołanie burzy, Niezniszczalność i Naprawa są tylko ozdobą.

## Jak gra to liczy (krótko)

- **Cena** (`Weapon.java:47-49, 107-116`): pierwsza broń za darmo, druga za 1 000. Każda następna kosztuje ×10, aż do Snajperki (16. broń). Od Strzelby burzy już tylko ×2.
- **Szczęście strzału** (`CatchRoll.java`, `Hunter.java`) = szczęście broni × (1 + 0,2 × poziom ulepszenia „Szczęście”) × (1 + odległość/180 m) × bonusy (odrodzenia, złote strony, pomocnicy, skrzynie).
- **Szczęście powyżej 1 działa jak pierwiastek** (`CatchRoll.java:63`). Szczęście ×100 daje w losowaniu tyle, co ×10. Szansa na rozmiar lub sierść „1 na N” wynosi √szczęście / N.
- **Każde trafienie dzikiego zwierzęcia to złapanie** (`HuntGame.java:2054-2083`). Nie ma losowania, czy trafienie się udało.
- **Zasięg z treningu** = zasięg za trafienie tarczy (`TargetTier.java:11-28`) × bonusy (`Hunter.java:644-646`). Broni w tym wzorze nie ma. Trafienia liczą się najwyżej co 0,6 s (`Hunter.java:29`). Tarcza stoi 8 kratek od gracza (`Plot.java:24`).
- **Tempo strzałów:**
  - Łuk: pełne naciągnięcie trwa 1 s (MC). Słabiej naciągnięty strzela szybciej, ale wolniejszą strzałą.
  - Kusza: ładowanie 1,25 s minus 0,25 s za każdy poziom Szybkiego ładowania (MC, poziomy w `WeaponLook.java:26-84`). Do tego ok. 0,15 s na sam strzał (**szacunek**).
  - Broń palna: stała przerwa w `WeaponLook.java:194-203`, w tickach (20 ticków = 1 s).
  - Trójząb: trzeba go trzymać co najmniej 0,5 s (MC), potem jest przerwa 16 ticków (`HuntGame.java:103`).
  - Luneta: strzał z każdej broni co ok. 1,2 s (`HuntGame.java:133-135`).
- **Prędkość pocisku:** łuk 3,0, kusza 3,15, trójząb 2,5 kratki na tick (MC), kula 3,5 (`HuntGame.java:109`). Każdą mnoży „Szybkość strzał” broni (`Hunter.java:591-593`), a Cięciwa dodaje +10% na poziom (`Upgrade.java:32`).
- **Zaklęcia:** naprawdę działają tylko Szybkie ładowanie i Wielostrzał (3 strzały naraz, `WeaponLook.java:20`). Pozostałe nic nie robią:
  - trafienie w zwierzę jest anulowane, a strzała znika na pierwszym zwierzęciu (`GameListener.java:139-141`, `HuntGame.java:2060-2062`), więc Moc, Odrzut, Płomień i Przebicie nie działają;
  - strzały gra dokłada sama (`HuntGame.java:2863-2865`), więc Nieskończoność też nic nie zmienia.
- **Broń palna ma wbudowaną lunetę poziomu 3.** Widzi zwierzęta do 250 kratek bez trzymania lunety (`HuntGame.java:107, 2013-2023`).
- **W trybie celownika** kamera leci za każdym strzałem (do 2,5 s, `HuntGame.java:115`) i zostaje na czas losowania. Dopiero potem można strzelić znowu, więc tam tempo broni prawie nic nie zmienia. Liczy się szczęście na jeden strzał.

## 1. Tabela broni (dane z kodu)

| # | Broń | Rodzaj | Cena ⛁ | Szczęście | Szybkość strzał | Pocisk (kratki/s) | Strzałów/min z podestu | Działające zaklęcia | Trening (trafień/min, max 100) |
|---|---|---|---|---|---|---|---|---|---|
| 1 | Łuk myśliwego | łuk | 0 | ×1 | ×1,0 | 60 | 60 (pełny naciąg) | – | 60 (krótki naciąg: 100) |
| 2 | Łuk cisowy | łuk | 1 tys. | ×1,4 | ×1,1 | 66 | 60 | – | 60 / 100 |
| 3 | Kusza traperska | kusza | 10 tys. | ×2 | ×1,2 | 76 | ~52 (szac.) | Szybkie ład. I | ~52 |
| 4 | Łuk elfi | łuk | 100 tys. | ×3 | ×1,3 | 78 | 60 | – | 60 / 100 |
| 5 | Kusza strażnika | kusza | 1 mln | ×4,5 | ×1,4 | 88 | ~67 (szac.) | Szybkie ład. II | ~67 |
| 6 | Łuk płomieni | łuk | 10 mln | ×7 | ×1,5 | 90 | 60 | – | 60 / 100 |
| 7 | Kusza burzy | kusza | 100 mln | ×11 | ×1,6 | 101 | ~92 (szac.), ×3 strzały | Szybkie ład. III, Wielostrzał | ~92 |
| 8 | Łuk mrozu | łuk | 1 mld | ×17 | ×1,7 | 102 | 60 | – | 60 / 100 |
| 9 | Łuk dusz | łuk | 10 mld | ×27 | ×1,8 | 108 | 60 | – | 60 / 100 |
| 10 | Kusza Endu | kusza | 100 mld | ×42 | ×1,9 | 120 | ~92, ×3 strzały | Szybkie ład. III, Wielostrzał | ~92 |
| 11 | Łuk smoka | łuk | 1 bln | ×65 | ×2,0 | 120 | 60 | – | 60 / 100 |
| 12 | Łuk gwiazd | łuk | 10 bln | ×100 | ×2,2 | 132 | 60 | – | 60 / 100 |
| 13 | Pistolet łowcy | palna | 100 bln | ×150 | ×2,6 | 182 | **100** (12 ticków) | – | **100** |
| 14 | Rewolwer szeryfa | palna | 1 bld | ×230 | ×2,9 | 203 | 86 (14 t.) | – | 86 |
| 15 | Karabin tropiciela | palna | 10 bld | ×350 | ×3,3 | 231 | 67 (18 t.) | – | 67 |
| 16 | Snajperka kosmiczna | palna | 100 bld | ×520 | ×3,8 | 266 | 50 (24 t.) | – | 50 |
| 17 | Strzelba burzy | palna | 200 bld | ×800 | ×4,2 | 294 | 60 (20 t.) | – | 60 |
| 18 | Łuk feniksa | łuk | 400 bld | ×1 250 | ×4,5 | 270 | 60 | – | 60 / 100 |
| 19 | Kusza otchłani | kusza | 800 bld | ×1 900 | ×4,8 | 302 | ~92, ×3 strzały | Szybkie ład. III, Wielostrzał | ~92 |
| 20 | Działo gwiezdne | palna | 1,6 tryl. | ×3 000 | ×5,4 | 378 | **40** (30 t.) | – | **40** |
| 21 | Trójząb głębin | rzucana | 3,2 tryl. | ×4 600 | ×5,8 | 290 | 46 (0,5 s + 16 t.) | – | 46 |
| 22 | Trójząb sztormu | rzucana | 6,4 tryl. | ×7 000 | ×6,4 | 320 | 46 | – | 46 |

Źródła: nazwy, szczęście i szybkość z `Weapon.java:12-33`, cena z `Weapon.java:107-116`, przerwy broni palnej z `WeaponLook.java:194-203`, zaklęcia z `WeaponLook.java:21-104`.
„Pocisk” = prędkość bazowa (MC lub `HuntGame.java:109`) × szybkość broni × 20, bez Cięciwy.
Żadna broń nie ma rozrzutu. Tylko Wielostrzał wypuszcza dwie boczne strzały, pod kątem ok. 10° (MC). Strzelba burzy strzela jedną kulą (`HuntGame.java:1817`).

## 2. Postęp: na strzał, na minutę i czas do następnej broni

- **Średni mnożnik złapania** = średni mnożnik rozmiaru × średni mnożnik sierści (`Size.java:8-14`, `Finish.java:5-18`). Liczony dla strzału z 90 m, jak przykład w sklepie (`Menus.java:25`), bez ulepszeń i odrodzeń.
- **„Rzadkie na minutę”** = strzałów na minutę × √(szczęście × 1,5). Mówi, jak często trafia się rzadkie zwierzę („1 na N”) przy strzelaniu z podestu, jeśli każdy strzał trafia. Łuk myśliwego = 1.
- Wielostrzału kusz w tej kolumnie nie liczyłem. W praktyce kusze 7, 10 i 19 są jeszcze mocniejsze.

| # | Broń | Szczęście działa jak (90 m) | Średni mnożnik złapania | Na strzał vs poprzednia | Rzadkie na minutę | Na minutę vs poprzednia | Cena vs poprzednia |
|---|---|---|---|---|---|---|---|
| 1 | Łuk myśliwego | 1,22 | 2,27 | – | 1,00 | – | – |
| 2 | Łuk cisowy | 1,45 | 2,54 | +12% | 1,18 | +18% | (z 0) |
| 3 | Kusza traperska | 1,73 | 2,91 | +14% | 1,23 | +4% | ×10 |
| 4 | Łuk elfi | 2,12 | 3,44 | +18% | 1,73 | +41% | ×10 |
| 5 | Kusza strażnika | 2,60 | 4,13 | +20% | 2,36 | +36% | ×10 |
| 6 | Łuk płomieni | 3,24 | 5,13 | +24% | 2,65 | +12% | ×10 |
| 7 | Kusza burzy | 4,06 | 6,51 | +27% | 5,10 | +93% | ×10 |
| 8 | Łuk mrozu | 5,05 | 8,24 | +27% | 4,12 | **−19%** | ×10 |
| 9 | Łuk dusz | 6,36 | 10,11 | +23% | 5,20 | +26% | ×10 |
| 10 | Kusza Endu | 7,94 | 12,41 | +23% | 9,97 | +92% | ×10 |
| 11 | Łuk smoka | 9,87 | 15,00 | +21% | 8,06 | **−19%** | ×10 |
| 12 | Łuk gwiazd | 12,25 | 18,37 | +22% | 10,00 | +24% | ×10 |
| 13 | Pistolet łowcy | 15,00 | 22,56 | +23% | 20,41 | +104% | ×10 |
| 14 | Rewolwer szeryfa | 18,57 | 28,38 | +26% | 21,67 | +6% | ×10 |
| 15 | Karabin tropiciela | 22,91 | 35,79 | +26% | 20,79 | **−4%** | ×10 |
| 16 | Snajperka kosmiczna | 27,93 | 43,19 | +21% | 19,00 | **−9%** | ×10 |
| 17 | Strzelba burzy | 34,64 | 52,46 | +21% | 28,28 | +49% | ×2 |
| 18 | Łuk feniksa | 43,30 | 65,22 | +24% | 35,36 | +25% | ×2 |
| 19 | Kusza otchłani | 53,39 | 80,49 | +23% | 67,06 | +90% | ×2 |
| 20 | Działo gwiezdne | 67,08 | 101,30 | +26% | 36,51 | **−46%** | ×2 |
| 21 | Trójząb głębin | 83,07 | 127,90 | +26% | 52,17 | +43% (nadal < nr 19) | ×2 |
| 22 | Trójząb sztormu | 102,47 | 163,22 | +28% | 64,36 | +23% (nadal < nr 19) | ×2 |

### Czas do następnej broni (szacunek)

**Założenia szacunku** (prosta symulacja pierwszego życia, bez odrodzeń, pomocników, księgi i skrzyń):

- W zagrodzie pracuje tyle zwierząt, ile pozwala jej rozmiar: 8 na start, potem 10, 12, 14… (`PenUpgrade.java:16-27`).
- Wszystkie zwierzęta są z najdalszej strefy gracza. Zarobek jednego to podstawa strefy 4^strefa (`Zone.java:74-80`) × 2 (średnio za gatunek) × średni mnożnik złapania.
- Gracz cały czas trenuje z tempem swojej broni (łuk: 60 na minutę). Po otwarciu strefy przez 2 minuty łowi, żeby wymienić zwierzęta.
- Kupuje zawsze najtańszą rzecz, na którą go stać: broń, tarczę, rozmiar zagrody, ulepszenia Szczęście, Mnożnik monet lub Mnożnik zasięgu (`Upgrade.java:16-20`).
- Wariant ostrożny: 30 trafień na minutę, 5 minut łowienia na strefę, ×1,5 za gatunek.

| Broń | Kupiona po (min od startu, optymistycznie / ostrożnie) | Czekanie od poprzedniej | Gdzie gracz wtedy jest | Zarobek wtedy (⛁/s, opt.) |
|---|---|---|---|---|
| Łuk cisowy | 0,6 / 0,8 | < 1 min | Łąka | 36 |
| Kusza traperska | 6 / 12 | 6–11 min | Sawanna | 210 |
| Łuk elfi | 11 / 23 | 5–11 min | Dżungla | 6,8 tys. |
| Kusza strażnika | 13 / 28 | 3–6 min | Dżungla | 39 tys. |
| Łuk płomieni | 17 / 36 | 4–8 min | Bagno | 230 tys. |
| Kusza burzy | 22 / 47 | 5–11 min | Tajga | 7 mln |
| Łuk mrozu | 26 / 56 | 3–9 min | Tundra | 39 mln |
| Łuk dusz | 29 / 63 | 3–7 min | Tundra | 220 mln |
| Kusza Endu | 36 / 75 | 7–12 min | Głębiny | 1,4 mld |
| Łuk smoka | 41 / 86 | 5–11 min | Karmazynowy las | 29 mld |
| Łuk gwiazd | 46 / 100 | 6–14 min | Wypaczony las | 170 mld |
| Pistolet łowcy | 51 / 110 | 5–10 min | Kraina Endu | 850 mld |
| Rewolwer szeryfa | 58 / 122 | 7–12 min | Kraina Endu | 4,2 bln |
| Karabin tropiciela | 97 / 174 | **39–52 min** | Kraina Endu | 6,3 bln |
| Snajperka kosmiczna | 386 / 559 | **4,8–6,4 h** | Kraina Endu | 9 bln |
| Strzelba burzy | 681 / 952 | 4,9–6,6 h | Kraina Endu | 11 bln |
| Łuk feniksa | 1 158 / 1 589 | 8–11 h | Kraina Endu | 14 bln |
| Kusza otchłani | 2 234 / 3 024 | 18–24 h | Kraina Endu | 22 bln |
| Działo gwiezdne | 3 188 / 4 296 | 16–21 h | Kraina Endu | 28 bln |
| Trójząb głębin | 5 760 / 7 725 | 43–57 h | Kraina Endu | 44 bln |
| Trójząb sztormu | 7 615 / 10 198 | 31–41 h | Kraina Endu | 58 bln |

- Do Rewolweru broń kosztuje tylko 0,2–4 minuty zarobku z chwili zakupu. Prawdziwym hamulcem jest wtedy zasięg, czyli kolejne tarcze.
- Za Krainą Endu nie ma już strefy z ×4 zarobku, a ceny broni dalej rosną. Cały komplet broni w pierwszym życiu to ok. 127–170 h gry (**szacunek**).
- Nawet z 20 odrodzeniami (+1000% monet, `Rebirth.java:15`) same bronie po Endzie to ok. 30 h (**szacunek**).
- Odrodzenie zabiera broń (`Hunter.java:283`).

## 3. Zasięg a strefy

Wymagany zasięg jest dokładny (`Zone.java:11-26`). Strefy 6–10 mają mnożnik ×3, a 11–16 mnożnik ×9 (`Zone.java:56-71`).
Tarcza, zasięg za trafienie i minuty to **szacunek** z symulacji optymistycznej. Zasięg za trafienie zawiera już kupiony Mnożnik zasięgu (+20% na poziom, `Upgrade.java:20`).

| Strefa | Wymagany zasięg (dokładnie) | Tarcza gracza wtedy (szac.) | Zasięg za trafienie (szac.) | Trafień od poprzedniej strefy | Minuty treningu przy 60/min | Strefa otwarta po (min, opt./ostr.) |
|---|---|---|---|---|---|---|
| Łąka | 0 | Słomiana (2) | 2 | – | – | 0 |
| Las | 300 | Drewniana (5) | 6 | ~50 | ~0,8 | 3 / 6 |
| Sawanna | 800 | Kamienna (13) | 16 | ~31 | ~0,5 | 5 / 12 |
| Pustynia | 2 000 | Miedziana (34) | 48 | ~25 | ~0,4 | 8 / 17 |
| Dżungla | 5 000 | Żelazna (90) | 144 | ~21 | ~0,3 | 11 / 23 |
| Bagno | 39 000 (13 000 × 3) | Złota (230) | 460 | **~74** | ~1,2 | 14 / 31 |
| Wyspa grzybowa | 105 000 (35 000 × 3) | Lazurowa (600) | 1 200 | ~55 | ~0,9 | 17 / 38 |
| Tajga | 270 000 (90 000 × 3) | Szmaragdowa (1 500) | 3 300 | ~50 | ~0,8 | 20 / 44 |
| Szczyty | 720 000 (240 000 × 3) | Diamentowa (4 000) | 9 600 | ~47 | ~0,8 | 23 / 51 |
| Tundra | 1 860 000 (620 000 × 3) | Ametystowa (10 000) | 26 000 | ~44 | ~0,7 | 26 / 57 |
| Jaskinie | 14 400 000 (1,6 mln × 9) | Netherytowa (27 000) | 81 000 | **~155** | ~2,6 | 31 / 68 |
| Głębiny | 37 800 000 (4,2 mln × 9) | Obsydianowa (70 000) | 210 000 | ~111 | ~1,9 | 35 / 76 |
| Karmazynowy las | 99 000 000 | Purpurowa (180 000) | 540 000 | ~113 | ~1,9 | 39 / 85 |
| Wypaczony las | 252 000 000 | Gwiezdna (470 000) | 1 410 000 | ~109 | ~1,8 | 43 / 94 |
| Dolina dusz | 675 000 000 | Kryształowa (1,2 mln) | 3 600 000 | ~118 | ~2,0 | 47 / 103 |
| Kraina Endu | 1 710 000 000 | Tarcza zorzy (3,1 mln) | 9 300 000 | ~111 | ~1,9 | 51 / 111 |

- **Tarcze i strefy rosną w tym samym tempie:** ok. ×2,6 zasięgu na krok (`TargetTier.java:11-28` i `Zone.java:11-26`). Gracz kupuje mniej więcej jedną tarczę na strefę.
- **Mnożniki ×3 i ×9 dają tylko jednorazowy skok.** Przy Bagnie trzeba ok. 3× więcej trafień, przy Jaskiniach znowu ok. 3×. Potem liczba trafień na strefę wraca do stałej (~110). Według szacunku te mnożniki wydłużają strefę z ok. 3 do 4–5 minut, a nie mocno.
- **Broń zmienia tylko te minuty treningu.** Pistolet albo krótko naciągnięty łuk (100 trafień na minutę) to ×0,6 czasu. Snajperka to ×1,2, trójzęby ×1,3, a Działo gwiezdne aż **×1,5**.
- Ostatnie 2 tarcze (Pustki 8 mln, Kosmiczna 21 mln) przydają się już tylko w rankingu zasięgu i po odrodzeniu.

## 4. Wnioski

1. **Broń nie daje zasięgu.** Daje go tylko tarcza (`Hunter.java:644-646`). Sklep tego nie mówi. W opisie broni jest „Szybkość strzał”, ale nie ma tempa strzelania.
2. **Drogie bronie trenują wolniej.** Po kupnie Snajperki, Działa albo trójzęba trening jest wolniejszy niż darmowym łukiem: 40–50 trafień na minutę zamiast 60–100. Do czasu PR 200 gracz nie może wrócić do starszej broni, więc jest na to skazany.
3. **Wolniejsze na minutę niż tańsza broń przed nimi (strzelanie z podestu):**
   - Łuk mrozu: −19% wobec Kuszy burzy;
   - Łuk smoka: −19% wobec Kuszy Endu;
   - Karabin: −4% wobec Rewolweru;
   - Snajperka: −9% wobec Karabinu i gorsza nawet od Pistoletu (19,0 wobec 20,4);
   - Działo gwiezdne: −46% wobec Kuszy otchłani;
   - oba trójzęby: dalej słabsze od Kuszy otchłani (52 i 64 wobec 67), a to bez liczenia jej Wielostrzału.

   W trybie celownika każda nowa broń jest lepsza (+12…28% na strzał), bo tam tempo prawie nie ma znaczenia.
4. **Najlepsze z podestu są kusze z Szybkim ładowaniem III i Wielostrzałem:** Kusza burzy, Kusza Endu i Kusza otchłani. Najsłabsza jest broń rzucana: najwolniejsze tempo (1,3 s) i najwolniejszy pocisk bazowy (2,5). Opłaca się tylko w trybie celownika.
5. **Kusza traperska prawie nic nie daje na minutę** (+4% wobec Łuku cisowego). Ładuje się wolniej (1 s + strzał), niż strzela łuk.
6. **Ceny rosną szybciej niż korzyść:** ×10 ceny za +20–25% średniej wartości złapania. Do Rewolweru tego nie czuć, bo zarobek rośnie ×4 na strefę. Za Krainą Endu ta sama zasada robi „ścianę”.
   - Najgorszy skok: Karabin → Snajperka (×10, ok. 5–6 h zbierania). Snajperka jest przy tym na minutę słabsza od Pistoletu, który gracz już ma.
   - Po ok. 20 sesjach gracz w Endzie będzie zbierał godzinami na broń, która nie czuć, że jest lepsza.
7. **Ceny ×2 od 17. broni były dodane, żeby liczba nie przekroczyła limitu.** Dziś monety są w BigInteger, więc ten powód zniknął. Tę krzywą można zaplanować od nowa.
8. **Mylące opisy:**
   - „Przebicie IV” sugeruje łapanie kilku zwierząt jednym strzałem, a strzała znika na pierwszym;
   - Moc, Płomień, Odrzut, Nieskończoność, Przeszycie, Przywołanie burzy, Niezniszczalność i Naprawa nic nie robią (nazwy z `WeaponLook.java:107-131`);
   - „Strzelba burzy” strzela jedną kulą, nie śrutem.
9. **Po PR 200 (powrót do starszej broni) warto wracać do:**
   - **Pistoletu łowcy** na trening: 100 trafień na minutę, czyli maksimum, które gra liczy; szczęście przy treningu nie ma znaczenia;
   - **Kuszy otchłani** (wcześniej Kuszy Endu lub burzy) do łowienia z podestu: szybko i z Wielostrzałem;
   - najnowszej broni do trybu celownika, gdzie liczy się szczęście na strzał.

   Wtedy Działo gwiezdne i trójzęby to bronie „tylko do celownika”. Gracz musi to jednak wiedzieć, a sklep tego nie pokazuje.

## 5. Rekomendacje

Każda zmiana w Łowcach i tak idzie do Fiqa przed scaleniem.

### (a) Małe i bezpieczne (bez zmiany cen)

1. **W opisie broni dopisać „Strzałów na minutę: N”.** Przy tarczy dopisać „Zasięg daje tarcza, nie broń” i „liczy się 1 trafienie na 0,6 s, wystarczy krótko naciągnąć łuk”. Same teksty w `Menus.java:268-290`.
2. **Zaklęcia ozdobne oznaczyć „(wygląd)”** albo pokazywać tylko Szybkie ładowanie i Wielostrzał. Blask przedmiotu może zostać.
3. **Wyrównać tempo, żeby droższa broń nigdy nie strzelała wolniej na minutę.**
   - Przerwy broni palnej (`WeaponLook.java:194-203`): Karabin 18→14, Snajperka 24→16, Strzelba burzy 20→16, Działo gwiezdne 30→16 ticków.
   - Przerwa trójzębów (`HuntGame.java:103`): 16→8 ticków.
   - Po tej zmianie „rzadkie na minutę” od Pistoletu w górę już nie spada: 20,4 → 21,7 → 26,7 → 28,5 → 35,4 → 35,4 → 67,1 → 68,5 → 75,4 → 93,0.
   - Ceny zostają bez zmian. Trening przyspiesza: 75–86 trafień na minutę zamiast 40–67. Pełne 100 na minutę da tylko przerwa 12 ticków lub krótsza.
4. **Strzelba burzy:** albo inna nazwa (sama nazwa wyświetlana, nazwa w kodzie zostaje, więc paczka zasobów bez zmian), albo 3 kule z rozrzutem jak Wielostrzał.

### (b) Zmiany ekonomii i cen — **do decyzji Fiqa**

1. **Łagodniejsze ceny po Rewolwerze: ×3 zamiast ×10 i ×2** — do decyzji Fiqa.
   - Nowe ceny: Karabin 3 bld, Snajperka 9 bld, Strzelba 27 bld, Feniks 81 bld, Otchłań 243 bld, Działo 729 bld, Trójząb głębin 2,19 tryl., Trójząb sztormu 6,56 tryl. (ostatnia prawie jak teraz, 6,4 tryl.).
   - **Szacunek:** Karabin i Snajperka po ok. 20 minut czekania zamiast 40 minut i 5 godzin. Komplet ok. 88 h zamiast ok. 127 h. Koniec nadal jest długi, ale bez nagłej ściany zaraz po Endzie.
2. **Nowy perk w sklepie odrodzeń, np. „Rusznikarz: −10% ceny broni na poziom”** — do decyzji Fiqa. Płaci się punktami odrodzeń, czyli walutą z gry, a nie mcoinami. Zasada „odrodzenie zabiera broń” zostaje, a ostatnie bronie stają się osiągalne dla graczy robiących odrodzenia.
3. **Większy skok szczęścia między broniami, np. ×2 na krok zamiast ×1,4–1,6** — do decyzji Fiqa. Przez pierwiastek gracz słabo czuje dzisiejsze +20%. To podnosi zarobki z zagród, więc trzeba by sprawdzić ceny zagród i tarcz.
4. **Łuki po kuszach z Wielostrzałem: więcej szczęścia albo świadomy podział** — do decyzji Fiqa. Chodzi o Łuk mrozu i Łuk smoka. Wersja z liczbami: np. Łuk mrozu 17→26, żeby na minutę był co najmniej tak dobry jak Kusza burzy. Wersja z podziałem: zostawić „łuk = mocny pojedynczy strzał, kusza = szybkie strzały”, napisać to w sklepie, a po PR 200 gracz sam wybiera.

Niczego tu nie proponuję za mcoiny. Wszystko, co daje przewagę, zostaje do zdobycia grą: monetami łowcy i punktami odrodzeń.
