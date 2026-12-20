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
| 11 | 10 animacji wejścia to ta sama kropkowana linia w 10 kształtach, bez dźwięku i bez zakończenia. | poprawione (część 3): dźwięk startu, narastanie, finał z własnym dźwiękiem i wybuchem |
| 12 | Tylko 6 animacji zwycięstwa, brak animacji wyjścia. | poprawione (część 3): 10 zwycięstw, nowa kategoria 10 wyjść |
| 13 | Koniec meczu: ściana tekstu na czacie (statystyki wszystkich graczy). | poprawione (część 3): tablica nad siatką + krótki czat |
| 14 | Po meczu trzeba od nowa iść na pole, żeby zagrać jeszcze raz. | poprawione (część 3): „Zagraj ponownie” na pasku w lobby |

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
### Część 3 – animacje i koniec meczu

- `CourtShow` ma teraz trzy rodzaje (`Stage`): wejście (56 ticków, w czasie odliczania), zwycięstwo (100 ticków) i
  **wyjście** (30 ticków, nowe). Każda animacja ma dźwięk na start, kształt, który narasta i gaśnie, oraz finał: wybuch
  własnych cząsteczek i drugi dźwięk. Identyfikatory 16 starych animacji bez zmian (zakupy graczy zostają, test
  `CourtShowTest`).
- 4 nowe animacje zwycięstwa: Krąg piorunów, Lodowy tron, Gwiezdna eksplozja, Reflektor MVP.
- 10 animacji wyjścia: Świetlne piksele, Zasłona dymu, Szczelina wymiarów, Ognisty błysk, Lodowe odłamki, Wir wiatru,
  Płatki sakury, Cyfrowy rozpad, Strzał energii, Złote gwiazdy. Grają w ostatnich 1,5 s ekranu końcowego, a finał wypada
  dokładnie w chwili przeniesienia do lobby. Gracz, który wychodzi w trakcie meczu, zostawia po sobie sam finał.
  Wyjście z serwera, zmiana świata i restart nic nie psują: animacja to tylko cząsteczki przy graczach meczu.
- Sklep Smecza: przycisk „Animacje wyjścia” (slot 44), okna wejścia i zwycięstwa pokazują po 10 pokazów, podgląd PPM
  działa dla wszystkich trzech rodzajów.
- Koniec meczu: tablica nad siatką zamienia się w podsumowanie (zwycięzcy, sety, MVP, smecze, bloki, asysty, najszybsza
  piłka i kto ją uderzył). Na czacie zostaje wynik, linia MVP i jedna linia z własnymi liczbami każdego gracza.
- W lobby po meczu na pasku (slot 6) jest „Zagraj ponownie • <tryb>”: PPM od razu zapisuje do tej samej kolejki albo
  włącza ten sam trening.

### PR 205 – rzadsze powtórki, ranking bez nabijania walkowerami, zamykanie serwera (drugi wątek, 8:40)

- Powtórka punktu jest wyróżnieniem, nie rutyną (audyt pkt 14): po powtórce co najmniej 3 punkty bez powtórki
  (`Replay.POINTS_BETWEEN`), wyjątek: punkt kończący seta albo mecz, zdobyty zagraniem, jest pokazywany zawsze.
  Wcześniej powtórka szła po prawie każdym punkcie (każdy smecz), ok. 7 s zamiast 2,5 s przerwy.
- Mecz rankingowy (audyt pkt 7): walkower przed 5. punktem nie daje zwycięzcy punktów rankingu (dwa konta nie
  nabiją ligi), a ten, kto wyszedł, dalej traci punkty (zasada Fiqa „wyjście = przegrana” zostaje). Zwycięzca dostaje
  wyjaśnienie na czacie.
- Pasek powtórki mówi, co pokazuje: „▶ POWTÓRKA Smecz • 87 km/h <nick> • Shift pomiń” (as i blok bez prędkości),
  żeby nagranie z powtórki od razu było zrozumiałe (np. na TikToka).
- Wyłączanie pluginu (audyt pkt 16): najpierw sprzątanie meczu (koniec powtórki), potem wysyłka do huba; wcześniej
  koniec powtórki mógł przenieść gracza z huba z powrotem na boisko.
- Przegląd części 2 i 3 pod kątem błędów, których kompilacja nie łapie: `Particle.FLASH` bez koloru (poprawione
  w PR 201), klucze dźwięków i materiały ikon w porządku, wszystkie cząsteczki z danymi mają dane.

### PR 206 – podpowiedzi dla nowych graczy (drugi wątek, 8:40)

- Kliknięcie, które nie sięgnęło piłki po własnej stronie (audyt pkt 15): na pasku „Za daleko od piłki • odbijesz,
  gdy pod stopami świeci zielone kółko”, najwyżej 3 razy w meczu, tylko gdy piłka była blisko (do 4 kratek poza
  zasięgiem). Uczy, co znaczy zielone kółko zasięgu.
- Kolejka: po 30 s czekania na niepełny mecz pasek podpowiada „długo? /smecz bot od razu” (zamiast napisu o barierze).

### PR 209 – piłka setowa i meczowa (drugi wątek, 8:40)

- Przed zagrywką, po której punkt kończy seta albo mecz: napis „PIŁKA SETOWA” / „PIŁKA MECZOWA” na środku ekranu
  (zagrywający widzi swój napis o zagrywce), dzwonek przy setowej, bicie serca przy meczowej, a na pasku u góry
  napis zostaje przez całą wymianę. Zasady w `MatchRules.setPoint` / `matchPoint` (z testami, także remis i przewaga 2).

### Zegar strony – ostrzeżenie przed „Koniec czasu!” (drugi wątek, 8:45)

- Piłka może być po jednej stronie najwyżej 8 s, ale gra nigdzie tego nie mówiła: punkt „Koniec czasu!” spadał
  znienacka. Teraz w ostatnich 3 sekundach drużyna, która ma piłkę, słyszy tyknięcie (coraz wyżej) i czyta na pasku
  akcji „Czas na stronie: 3 s • przebij piłkę na drugą stronę”, a pasek u góry robi się żółty.
- Napis po takim punkcie mówi wprost: „Koniec czasu! 8 s po jednej stronie”.
- Odliczanie w `MatchRules.clockWarning` / `clockRunningOut` (testy: „321” w ostatnich sekundach, przebicie piłki
  kasuje ostrzeżenie). Trening sam bez zmian (tam pasek zostaje zielony).

## Wyniki testów

| Kiedy | Co | Wynik |
|---|---|---|
| 3:45 | `./gradlew :smecz:build` (kompilacja, testy, spotless) po części 1 | zielony |
| 3:47 | build PR 199 na GitHubie | zielony |
| 8:10 | `./gradlew build` po części 2, nowe testy `ContactAndLobTest` (4) | zielony |
| 8:22 | `./gradlew build` po części 3, nowe testy `CourtShowTest` (3) | zielony |
| 8:25 | pełne `./gradlew build` po PR 201 (razem z częścią 2) | zielony |
| 8:31 | pełne `./gradlew build` po PR 205 (`ReplayTest`, `SmeczRankingTest` z nowymi przypadkami) | zielony |
| 8:35 | pełne `./gradlew build` po PR 206 | zielony |
| 8:38 | pełne `./gradlew build` po PR 209, nowe testy w `MatchRulesTest` (3) | zielony |
| 8:43 | pełne `./gradlew build` po zegarze strony, nowe testy w `MatchRulesTest` (2) | zielony |

## Do decyzji Fiqa

- **Ceny nowych animacji** (nowe produkty, stare ceny bez zmian): zwycięstwa 150–250 mcoinów (Reflektor MVP 250),
  wyjścia 80–150. Ustawione na wzór istniejących (wejścia 90–180, zwycięstwa 110–200); do zmiany jedną liczbą w `CourtShow`.
- Przeniesienie koszulek i rękawic do ogólnego sklepu robi wątek garderoby (sklep Smecza w tej sprawie nietknięty).
- Pierwsze odbicie jako lob to zmiana zasad, którą warto sprawdzić w prawdziwym meczu 2 na 2: jeśli za wolne, wystarczy
  zmniejszyć `Shots.LOB_TICKS` (teraz 38 ticków).

- **Granie piłki tuż za siatką po stronie rywala** (audyt pkt 9): dziś wolno do 1,5 kratki za siatką każdym
  zagraniem, prawdziwa siatkówka pozwala tam tylko na blok. Zostawione, bo zmienia odczucie gry przy siatce.
- **Ekonomia** (audyt pkt 6, 8, 18): walkower bez nagrody, +2 mcoiny za wygraną bez limitu dziennego, przegrana
  z botem płaci tyle co wygrana. Nietknięte.
- **Piorun z efektu „Błyskawica”** (audyt pkt 17) słychać na wszystkich boiskach i w lobby, bo to prawdziwy piorun
  świata. Do zamiany na piorun z cząsteczek tylko dla widzów meczu, ale to zmienia wygląd kupionego efektu.
- **Powtórki**: jeśli za rzadko, wystarczy zmniejszyć `Replay.POINTS_BETWEEN` (teraz 3).

## Do sprawdzenia w grze (nie dało się sprawdzić w kontenerze)

- Wygląd i głośność nowych dźwięków i cząsteczek (serwera Paper nie da się tu uruchomić).
- Czy przycisk w slocie 44 sklepu dobrze wygląda na obrazku okna z paczki zasobów.
- Czytelność tablicy podsumowania z różnych miejsc boiska.

## Na później (P3)

- Cieszynki po punkcie do kupienia (Fiq wspominał 19.12): naturalne miejsce to ten sam `CourtShow` jako czwarty rodzaj.
- Kamera powtórki z kilku ujęć (z góry przy smeczu, zza blokującego przy bloku).
- Tablica „MVP tygodnia” i rekordy prędkości w lobby z ostatnich 7 dni.
- Strefa odbijania piłki w lobby dla czekających w kolejce.
