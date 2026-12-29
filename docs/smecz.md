# Smecz! (siatkówka)

Plugin `MchostingSmecz` (moduł `smecz`). Własna wersja zręcznościowej siatkówki: ta sama pętla co w grach tego typu (wystawa, smecz, kółko lądowania piłki, zegar akcji, gra do 9), ale nazwa, wygląd i kod są nasze.

## Jak się gra

- Wejście: portal „SMECZ!” na wyspach huba, kafelek w menu gier albo `/smecz` przenosi do **lobby Smecz!** (hala 73 × 97 z trybunami i pokazowym boiskiem).
- W lobby jest sześć pól na podłodze. Stanie na białym (1 na 1), jasnoniebieskim (2 na 2) albo niebieskim (3 na 3) = kolejka, zejście = wyjście z kolejki. Czerwone pole uruchamia trening z botem, zielone trening solo, a fioletowe mecz rankingowy. Śnieżka na pasku otwiera to samo jako menu, łóżko wraca do huba.
- Sklep dodatków piłki (sprzedawca za ladą albo szmaragd na pasku), tylko w lobby: ślady piłki (ogień, serduszka, iskry, śnieżynki, nutki) i efekty smeczu (fajerwerki, błyskawica, konfetti, wybuch) za mcoiny. Tylko wygląd. Widać je też jako sekcję w `/kosmetyki`, gdy jesteś w lobby.
- Po meczu wracasz do lobby.
- LPM: atak tam, gdzie patrzysz. W skoku, gdy piłka jest nad siatką: smecz (szybko w dół).
- PPM: wystawa, wysoko i miękko, maksymalnie 6 kratek dalej.
- Shift: szczupak do przodu; w trakcie sam broni niskiej piłki.
- Blok: skok przy siatce, gdy rywal przebija piłkę; działa sam albo kliknięciem. Piłka spada z powrotem na stronę rywala, blok nie liczy się do 3 odbić.
- Spacja 2×: podwójny skok. Skoki są wyższe (Jump Boost III), wystawa leci wyżej z mniejszą grawitacją.
- Wełna w kolorze drużyny w ekwipunku. Ten sam gracz nie odbije piłki dwa razy w ciągu 0,75 s (szczupak + klik liczą się raz).
- Zagrywka: LPM zwykła, PPM szybka (niżej). Celuje się wzrokiem.
- Kółko na ziemi pokazuje, gdzie spadnie piłka (szare = aut).
- Zasady: maks. 3 odbicia na stronę, 8 s na stronie (pasek u góry), punkt gdy piłka spadnie, aut liczy się przeciw temu, kto ostatni dotknął. Do 9 punktów z 2 punktami przewagi, przy 13 koniec.
- Po meczu: podsumowanie, MVP, nagroda (XP i monety jak w minigrach, bez mcoinów (decyzja Fiqa 20.12)). Trening z botem daje tylko małą nagrodę za grę.

## Rozmiary i odczucie (7.12)

Boisko 19×35 (2× większe niż na start), siatka 3 kratki wysoko, piłka większa (promień 0,5).
Po mocnym uderzeniu piłka na chwilę staje (smecz 7 ticków), a przy smeczu i szybkiej zagrywce na
ziemi od razu widać czerwone pole lądowania. Przy zagrywce serwujący widzi przerywaną linię lotu.
Atak (LPM) i zagrywka zawsze lecą na drugą stronę, nawet spoza boiska. Shift: gracz kładzie się na
ziemi i sam odbija niską piłkę wysoko w górę, jak do wystawy.

## Celowanie (7.12 po południu)

- Zagrywka: LPM zagrywa tam, gdzie patrzysz, na całą drugą połowę (patrzysz w dół = tuż za siatkę,
  lekko w górę = koniec boiska). PPM przełącza lob (wysoko, wolno) i mocną (nisko, szybko).
  Przerywana linia pokazuje lot wybranej zagrywki.
- Atak (LPM) tak samo: gdzie patrzysz na drugiej połowie.
- Wystawa (PPM): piłka zatrzymuje się na rękach na 1,75 s, celujesz wzrokiem i W/A/S/D (o 3 kratki),
  linia pokazuje lot, piłka leci sama po 1,75 s (jedno kliknięcie). Wystawa zostaje na swojej połowie, z końca boiska pod siatkę też.
- Piłka odbija się od ścian bocznych i tylnych (nie od nieba); punkt tylko, gdy spadnie na ziemię.

## Płynność wymiany (8.12)

- Każde przejście piłki przez siatkę przyspiesza ataki o 3,5% (do 35% po 10 przejściach, `RallyPace`).
- Od 3. przejścia licznik „Wymiana xN” i dźwięk, który rośnie z każdym przejściem.
- Kółko lądowania kurczy się, gdy piłka spada: im mniejsze, tym bliżej upadku.
- Zielone kółko pod nogami = możesz teraz odbić piłkę.
- Po punkcie piłka odbija się i toczy, drużyna, która zdobyła punkt, podskakuje z radości.

## Szybki atak (8.12)

- Skok przy siatce (do 4 kratek) i LPM, gdy wystawa kolegi jeszcze leci w górę: płaski, bardzo szybki atak, zanim rywal ustawi blok.
- Tarcza „idealnie” była, ale Fiq ją usunął (słabo widoczna).

## PPM i pasek (8.12 wieczorem)

- Główna ręka pokazuje skórkę. Ukryty przedmiot w drugiej ręce pozwala wystawiać piłkę prawym przyciskiem w powietrzu.
- Piłka większa (skala 2.2), zasięg 4,5.

## Sety (8.12)

- Mecz do 2 wygranych setów. Set do 9 punktów z 2 punktami przewagi (najwyżej 13), trzeci, decydujący set do 7 (najwyżej 11).
- Kto przegrał seta, zaczyna zagrywką następny. Na tablicy i pasku: punkty w secie i sety w nawiasach.

## Trening sam i poprawki z 8.12 po południu

- Tryb „Trening sam” (menu, `/smecz trening`): jeden gracz, bez punktów i nagród. Wyrzutnia z czerwonej strony na zmianę zagrywa i wystawia wysoką piłkę pod siatkę. Pasek liczy udane (piłka w boisku po drugiej stronie).
- Zagrywka lobem: niższa grawitacja (0,03) i 60 ticków lotu, szybka 32 ticki: więcej czasu na doskok.
- Przy zagrywce piłka trzymana nisko z prawej, nie zasłania celu.
- PPM czeka na piłkę 16 ticków (LPM 8), bo w pierwszej osobie łatwo kliknąć za wcześnie. Widoku F5 serwer nie może wymusić.
- W zasięgu piłka iskrzy na zielono (widać to w pierwszej osobie).

## Rękawice i sklep (9.12)

- Rękawice ze sklepu (90–200 mcoinów) to od 29.12 bryły 3D z żywą aurą na obu dłoniach. Gra sama wiesza na ręce to, co gracz trzyma, więc łapka i aura idą za ręką przy ciosie, biegu, skoku i szczupaku, dla gracza i dla innych; serwer nie zgaduje już, gdzie jest dłoń. `GloveHands` wkłada je do drugiej ręki i do pustych miejsc paska (`smecz/dlon/<klucz>`, w pasku widać tylko pierwszy obrazek; `smecz/aura/<klucz>` w drugiej ręce, niewidoczny z własnych oczu). Rysunki: `resourcepack/smecz_gloves.py` i po jednym pliku `smecz_glove_<klucz>.py` na parę. Bez kupionego wzoru dłoń jest zwykła. Bez paczki zasobów łapek nie ma w głównej ręce.
- Drugą rękę ustawiać zawsze przez `setItem(40, …)`, nie `setItemInOffHand`: po wyczyszczeniu ekwipunku i włożeniu tego samego przedmiotu w jednym ticku gra gracza nie dostaje go z powrotem (tak znikała aura po drugim wejściu na boisko).
- Sklep ma 6 rzędów i okno z paczki zasobów (`smecz_sklep` w `WINDOWS`, indeks 23, `ShopWindow`): rząd 1 ślady, 2 efekty punktu, 3 rękawice; każda rzecz ma swój obrazek 64×64 (`mchosting:smecz/sklep/...`; obrazki rysuje `resourcepack/smecz_art.py`, okno z nagłówkiem o zachodzie słońca i piłką `resourcepack/smecz_shop.py`). Obrazki śladów pokazują sam ślad, bez piłki.
- Nad sprzedawcą krąży 8 rzeczy ze sklepu (ItemDisplay), żeby było widać, co można kupić.

## Powtórka punktu

Po ładnym punkcie (smecz, blok, as serwisowy albo długa wymiana) wszyscy oglądają ostatnie 3 sekundy
jeszcze raz, wolniej, z kamery z boku boiska. Gracze są wtedy pokazani jako figury z ich głową i w
kolorach drużyny. Shift pomija powtórkę (tylko dla siebie). Kod: `Replay` (nagrywanie, czysta klasa)
i część „replay of the point” w `Match`.

## Ranking

W lobby stoją dwie tablice TOP 10: najwięcej wygranych (tylko pełne mecze z innymi graczami, bez
bota i walkowerów) i najszybszy smecz w km/h (liczy się każdy mecz, także z botem). `/smecz ranking`
pokazuje własne wyniki. Zapis: `plugins/MchostingSmecz/ranking.txt`, jedna linia na gracza
(uuid, nick, wygrane, mecze, najszybszy smecz), oddzielone tabulatorem. Kod: `SmeczRanking` (czysta
klasa), `RankingStore` (zapis poza głównym wątkiem).

## Mecze rankingowe

Fioletowe pole w środku lobby: „Rankingowy 1 na 1”. Każdy zaczyna z 1000 punktami. Wygrana zabiera
punkty przegranemu (Elo, najwyżej 32 za mecz; za pokonanie silniejszego więcej). Wyjście z meczu
rankingowego = przegrana. Ligi: Brąz, Srebro od 1100, Złoto od 1250, Diament od 1400, Mistrz od
1600. Tablica TOP 10 i lista lig stoją przy polach. Do kolejki rankingowej nie da się dołączyć
„za znajomym” (żeby nie oddawać sobie punktów). Punkty są w `ranking.txt` (kolumny 6 i 7).

## Dla obsługi

- Po zmianie `CourtPlan.VERSION` boiska przebudowują się same przy starcie.
- `/smeczadmin zbuduj` stawia 6 boisk w świecie `smecz` (pusty świat, zawsze dzień). Trzeba raz po pierwszym wgraniu.
- `/smeczadmin tp` przenosi nad pierwsze boisko.
- `/smecz wyjdz` wychodzi z meczu albo z kolejki; w meczu też bariera na pasku.

## Kod

- Czysta logika (testy JUnit): `BallPhysics` (lot piłki, siatka, przewidywanie lądowania), `Shots` (zagrania z kliknięć), `MatchRules` (punkty, odbicia, zegar), `MatchQueue`, `BotBrain`, `CourtPlan`, `SmeczRewards`.
- `Match` łączy to z Bukkitem: piłka to `ItemDisplay` (z paczką zasobów model `mchosting:smecz/pilka` z `resourcepack/generator.py`, bez niej biała wełna), bot to `ArmorStand`, wynik na pasku bossa i nad siatką.
- Hub: wejście rysuje `TournamentGate`, opis całego huba w [hub.md](hub.md).
