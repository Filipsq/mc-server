# Nocna zmiana – Smecz! (wątek Smecza)

Plik prowadzony przez wątek Smecza. Czasy w czasie polskim, 20.12.2026.

## Audyt (stan przed zmianami)

Przeczytany cały moduł `smecz` (ok. 7 tys. linii) i pliki paczki Smecza. Priorytety jak w briefie.

### P0 – krytyczne

Nie znaleziono. Ranking zapisuje się poza głównym wątkiem, zakupy są na koncie gracza (moduł `core`), a
wszystko, co mecz stawia w świecie (piłka, bot, tablica, figury powtórki, fajerwerki), jest nietrwałe i
znika razem z meczem albo przy restarcie.

### P1 – psuje rozgrywkę

| Nr | Problem | Stan |
|---|---|---|
| 1 | Gracz wychodzi z meczu zaraz po szczupaku: przez ok. sekundę każdy tick meczu kończył się błędem (`NullPointerException` w `tryHit`), a razem z nim stawały wszystkie inne mecze. | naprawione (PR 1) |
| 2 | Błąd w jednym meczu zatrzymywał tick wszystkich meczów i lobby. | naprawione (PR 1): mecz z błędem kończy się, gracze wracają do lobby, reszta gra dalej |
| 3 | `/hub` albo teleport do znajomego w trakcie powtórki punktu wciągał gracza z powrotem na boisko i zostawiał go tam bez meczu i bez lobby. | naprawione (PR 1) |
| 4 | Gdy zagrywający wychodził w trakcie wymiany (2 na 2, 3 na 3), wymiana była przerywana i piłka wracała do zagrywki. | naprawione (PR 1) |
| 5 | PERFECT SMASH liczył „szczyt skoku” z prędkości gracza, której serwer dla graczy nie śledzi wiarygodnie (zwykle zero), więc wychodził prawie przy każdym ataku z bliska. | naprawione (część 2): własny pomiar wysokości stóp co tick |
| 5a | W treningu samemu wyrzutnia wystawiała piłkę „od rywala”: gracz przy siatce mógł ją zablokować, a atak liczył się jako pierwsze odbicie. | naprawione (część 2): wystawa wyrzutni liczy się jak wystawa kolegi |

### P2 – niedopracowane

| Nr | Problem | Stan |
|---|---|---|
| 6 | Zagrywający mógł podejść z piłką pod siatkę i zagrać stamtąd. | naprawione (PR 1): zostaje za linią końcową |
| 7 | Pierwszy kontakt mógł być od razu pełnym smeczem (ustalenie: bezpośrednia przebitka = wolniejszy lob). | naprawione (część 2) |
| 8 | Odbicie piłki daleko z boku albo zza pleców było tak samo mocne jak czyste. | naprawione (część 2) |
| 9 | Każde odbicie wygląda i brzmi prawie tak samo (jeden dźwięk, chmurka). | naprawione (część 2) |
| 10 | Miejsce upadku piłki po punkcie jest słabo zaznaczone. | naprawione (część 2) |
| 11 | 10 animacji wejścia to ta sama kropkowana linia w 10 kształtach, bez dźwięku i bez zakończenia. | część 3 |
| 12 | Tylko 6 animacji zwycięstwa, brak animacji wyjścia. | część 3 |
| 13 | Koniec meczu: ściana tekstu na czacie i 8 sekund stania. | część 3 |
| 14 | Po meczu trzeba od nowa iść na pole, żeby zagrać jeszcze raz. | część 3 |

### P3 – pomysły

Zapisane na końcu pliku, w części „Do decyzji i na później”.

## Wykonane

### PR 1 – stabilność

- `Match.remove` czyści wszystko, co mecz pamięta o graczu (szczupak, zamach, rękawice, animacja), więc tick nie
  sięga już po gracza, którego nie ma w meczu; `tryHit` dodatkowo sam to sprawdza.
- `SmeczGame.tick`: każdy mecz tyka osobno; błąd w jednym trafia do logu („Smecz!: mecz na boisku N przerwany”),
  mecz się zamyka, gracze dostają komunikat i wracają do lobby.
- Wyjście z meczu w czasie powtórki: gracz, który jest już w innym świecie, nie jest przenoszony z powrotem.
- Wyjście zagrywającego: nowa zagrywka tylko wtedy, gdy piłka była jeszcze w jego rękach.
- Zagrywka zza linii końcowej (`keepBehindTheLine`).

### Część 2 – zasady uderzeń i odczucie

- Pierwsze odbicie drużyny lewym przyciskiem (piłka przyszła od rywali) leci **lobem**: wysoko i wolno (`ShotKind.LOB`,
  `Shots.lob`, co najmniej 1,9 s lotu). Mocny atak dopiero po przyjęciu albo wystawie. Szczupak i wystawa (PPM) działają
  jak dotąd. Gracz dostaje podpowiedź na pasku (najwyżej 3 razy w meczu). Bot gra według tej samej zasady.
- **Słabe odbicie**: piłka daleko z boku (ponad 2,6 kratki) albo za plecami (ponad 1,4 kratki) leci wolniej i nigdy nie
  jest smeczem (`Contact`, `Shots.weak`). Piłka przed graczem, nad nim, lekko z boku i lekko za nim to czyste odbicie;
  patrzenie w dół przy smeczu nie przeszkadza.
- **PERFECT SMASH**: tylko czyste uderzenie w szczycie skoku (stopy prawie nie zmieniają wysokości), blisko piłki, i nie
  przy pierwszym odbiciu.
- Każde odbicie ma swój wygląd i dźwięk (`HitFeedback`): przyjęcie miękkie, wystawa z turkusowym kręgiem i światłem w górę,
  smecz z błyskiem, białym kręgiem i trzema warstwami dźwięku, PERFECT ze złotymi kręgami i grzmotem, blok z falą w kolorze
  drużyny wzdłuż siatki, szczupak z kurzem i kawałkami podłogi, szybka piłka zostawia smugę od białej do koloru drużyny.
- Miejsce upadku piłki przy punkcie: krąg i słup światła w kolorze drużyny, która zdobyła punkt.

Symulacja lotu (te same kroki fizyki co w grze, cel 3 kratki w bok, 10 w głąb połowy rywala):

| Zagranie | Czas lotu | Prędkość startowa | Najwyżej (kratki) |
|---|---|---|---|
| Zagrywka lob (z końca) | 3,0 s | 73 km/h | 14,9 |
| Zagrywka mocna (z końca) | 1,7 s | 79 km/h | 6,5 |
| Lob, pierwsze odbicie (z tyłu) | 2,2 s | 59 km/h | 8,5 |
| Odbicie, drugi kontakt (z tyłu) | 1,4 s | 69 km/h | 4,9 |
| Słabe odbicie (z tyłu) | 2,0 s | 68 km/h | 8,9 |
| Smecz przy siatce | 0,6 s | 71 km/h | 4,2 |
| Smecz przy siatce, wymiana x10 | 0,5 s | 96 km/h | 4,2 |
| Szybki atak | 0,8 s | 56 km/h | 3,5 |
| Wystawa z tyłu pod siatkę | 2,7 s | 44 km/h | 9,3 |

Wniosek: przyjęcie zagrywki ma teraz sens (lob rywala daje ok. 2 s na ustawienie), a smecz po wystawie zostaje
najszybszym zagraniem. Zegar strony (8 s) spokojnie wystarcza na przyjęcie, wystawę i atak.

### PR 201 – poprawki z audytu integratora (drugi wątek Smecza, od 8:15) (`/mnt/project-files/nocna-zmiana/audyt-smecz-0345.md`)

- Pkt 1: gracz wychodzi w pauzie albo powtórce po ostatnim punkcie meczu → wynik zostaje (zwycięzca wygrywa
  normalnie, bez walkowera i bez przeniesienia rankingu na przegranego).
- Pkt 2 i 5: zrobione już w PR 1.
- Pkt 3: trening sam kończy się po 3 minutach bez kliknięcia; gdy wszystkie boiska są zajęte, a kolejka ma
  komplet graczy, kończy się trening grany najdawniej; w kolejce napis „wszystkie boiska zajęte”.
- Pkt 4: ranking nie jest zapisywany, jeśli przy starcie nie dało się go odczytać (stary plik zostaje);
  przy starcie kopia `ranking.txt.bak`.
- Pkt 10: kolega z drużyny nie nadpisze smeczu ani zagrywki drugim kliknięciem (zatrzymanie piłki i 15 ticków
  po ataku); wystawa, obrona i blok dalej dla kolegów od razu.
- Pkt 11: wyjście z meczu barierą wymaga drugiego PPM w ciągu 3 sekund.
- Pkt 13: `/smecz`, `/smecz bot`, `/smecz trening` działają tylko z huba albo w Smecz! (z innych trybów
  czyściły ekwipunek).
- Pkt 9 (granie piłki 1,5 kratki po stronie rywala) zostawiony: zmienia odczucie gry przy siatce, do decyzji Fiqa.
- Pkt 6, 7, 8, 18 (nagrody, walkowery, ranking z kont-bliźniaków) zostawione: ekonomia, decyzja Fiqa.
- Pkt 12 (sklep) robi wątek garderoby.
- Znaleziony przy przeglądzie części 2: `Particle.FLASH` wymaga od Minecrafta 1.21.9 koloru. Bez niego Paper rzuca
  wyjątek, czyli każda mocna zagrywka i każdy smecz kończyłyby się błędem (mecz przerywany). Poprawione
  (`Color.WHITE`). Sprawdzone wszystkie cząsteczki modułu na liście typów z danymi z paper-api 26.3.

## Wyniki testów

| Kiedy | Co | Wynik |
|---|---|---|
| 3:45 | `./gradlew :smecz:build` (kompilacja, testy, spotless) po części 1 | zielony |
| 3:47 | build PR 199 na GitHubie | zielony |
| 8:35 | `./gradlew :smecz:build` po części 2, nowe testy `ContactAndLobTest` (4) | zielony |
| 8:25 | pełne `./gradlew build` po PR 201 (razem z częścią 2) | zielony |

## Do decyzji i na później

(uzupełniane na bieżąco)
