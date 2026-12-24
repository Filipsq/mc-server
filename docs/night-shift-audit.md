# Nocna zmiana – audyt serwera (P0–P3)

Audyt z 20.12.2026 rano (ok. 8:15–8:55 PL), gałąź `claude/ultimate-server-polish`. Tylko czytanie kodu i poprawki
sprawdzone buildem i testami; nic z tego nie było jeszcze sprawdzane w grze.

- P0: awarie, utrata danych. P1: psuje rozgrywkę. P2: niedopracowane mechaniki, wygląd, UX. P3: pomysły.
- „naprawione” = poprawka jest na gałęzi nocnej (commit w nawiasie). „decyzja Fiqa” = dotyczy pieniędzy, cen albo zasad.
- Audyty trybów prowadzą ich wątki: Smecz w `night-shift-smecz.md`, Łowcy i hub w `night-shift-lowcy-hub.md`,
  Legendy w swojej sekcji w `night-shift-progress.md`.

## Konto gracza, mcoiny, znajomi, rangi, tab, /serwer (moduły core, znajomi, rangi, tab, link)

| # | Prio | Gdzie | Problem | Status |
|---|---|---|---|---|
| 1 | P0 | core `ProfileManager` (wyjście) | Gracz wchodzący ponownie, zanim serwer zauważył zerwane stare połączenie (crash gry, zerwany internet), dostawał konto ze starego pliku: do 5 min postępu (XP, monety, mcoiny) znikało, a stara kopia nadpisywała dobry zapis. Teraz bierze aktualne konto z pamięci. | naprawione (`86ce8a3`, z testem) |
| 2 | P0 | core `ProfileManager.update` | Zmiana mcoinów (zakup na stronie, kosmetyk, /konto) zapisywała się dopiero przy autozapisie co 5 min. Crash w tym czasie = utracony zakup. Teraz każda zmiana mcoinów zapisuje się od razu (w tle). Kwoty i ceny bez zmian. | naprawione (`ba35c78`, z testem) |
| 3 | P1 | core `CorePlugin` | Wczytane konto było porzucane po 1 min, a paczka zasobów pobiera się przed wejściem. Wolny internet albo długie „Pobierz” = wyrzucenie z „Nie udało się wczytać Twojego konta”. Limit teraz 10 min. | naprawione (`3dd17f9`) |
| 4 | P1 | core `ProfileManager.saveLater` | Zapis zlecony po wyłączeniu pluginu wyrzucał błąd w innym pluginie. Teraz tylko wpis w logu. | naprawione (`869449e`) |
| 5 | P1 | core `McoinDelivery:50` | Mcoiny kupione na stronie przez gracza, który zdążył wyjść, czekają tylko w pamięci. Po restarcie przepadają (zostaje wpis w logu), a panel uznaje zamówienie za wydane. | naprawione 20.12 (decyzja Fiqa 5A): zapis w `mcoiny-czekajace.txt`, wypłata przy wejściu |
| 6 | P1 | core `McoinDelivery:63` | Gdy konto nie wczyta się przy wejściu, czekające mcoiny znikały z listy, a dodanie się nie udawało. Teraz czekają do następnego wejścia (kwoty bez zmian). | naprawione (`edfe927`) |
| 7 | P2 | core `McoinDelivery:101` | Błędy połączenia z panelem były w logu na niewidocznym poziomie: nikt by nie zauważył, że mcoiny ze strony nie dochodzą. Teraz ostrzeżenie w konsoli. | naprawione (`edfe927`) |
| 8 | P2 | core `ProfileLifecycleListener:21` | Uszkodzony plik konta blokuje wejście na stałe (to chroni dane), a komunikat mówił tylko „Spróbuj ponownie za chwilę”. Teraz dodaje „jeśli to się powtarza, napisz do administracji”. | naprawione (`abb39e0`) |
| 9 | P2 | rangi `RankStore:57`, znajomi `FriendStore:57` | Nieudany zapis pliku (np. pełny dysk) nie był ponawiany: nadana ranga mogła zniknąć po restarcie. Teraz ponawiany przy następnym okresowym zapisie. | naprawione (`f136b9b`) |
| 10 | P3 | core `CorePlugin:22` | Autozapis co 5 min: crash zabiera do 5 min XP, monet i statystyk (mcoiny już od razu). | do zrobienia (np. co 1–2 min) |
| 11 | P3 | core `FileProfileStore:54` | Zapis nie wymusza zrzutu na dysk; po zaniku prądu plik konta może zostać pusty. | do zrobienia |
| 12 | P3 | core `AccountAdminCommand:71` | /konto <gracz> milczy, gdy konto nie jest wczytane; ogromna liczba w /konto … mcoin daje „nieoczekiwany błąd”. | do zrobienia |
| 13 | P3 | link `ServerCommand:101` | /serwer odliczał czas oczekiwania także wtedy, gdy gracz dostał „Najpierw się zaloguj”. | naprawione (`abb39e0`) |
| 14 | P3 | znajomi `FriendBook:156` | Po odrzuceniu zaproszenia można od razu wysłać kolejne (spam zaproszeniami). | do zrobienia |
| 15 | P3 | rangi `Ranks:95` | Nicki graczy, którzy wyszli, zostawały w drużynach rang na tablicy wyników świata; plik rósł. Teraz usuwane przy wyjściu, stare czyszczone po starcie. | naprawione (`d47dc30`) |
| 16 | P3 | tab `TabPlugin:17` | Nagłówek i stopka Tab wysyłane 5 razy na sekundę każdemu graczowi. | obserwować przy wielu graczach |

Sprawdzone bez uwag: bilety logowania między serwerami (podpisane, 2 min, jednorazowe), nicki w tekstach przez
`Placeholder.unparsed`, atomowe zapisy plików w core, rangach i znajomych, wątki.

## Sklep mcoin i garderoba (moduł kosmetyki)

| # | Prio | Gdzie | Problem | Status |
|---|---|---|---|---|
| 1 | P1 | `ShopMenu:818`, nowe `Confirmations` | „Kupuję” jest dokładnie tam, gdzie „Kup za X”: szybki podwójny klik kupował bez prawdziwego potwierdzenia. Teraz klik w pierwszych 0,4 s po otwarciu okna potwierdzenia jest pomijany. | naprawione (`a08f2d4`, z testem) |
| 2 | P1 | `Wearers.onTrack` | Gdy ktoś zobaczył dowolny kosmetyk, serwer wysyłał od nowa „co jedzie na graczu” za wszystkich graczy do wszystkich widzów (tysiące pakietów przy pełnym hubie). Teraz tylko za właściciela. | naprawione (`699c28f`) |
| 3 | P1 | `Wearers.showRiders` | Co sekundę pusty pakiet za każdego gracza, także bez peleryny i ozdoby. Teraz nic, gdy nic na graczu nie jedzie. | naprawione (`df2769e`) |
| 4 | P1 | `Cosmetic.byId` | Szukanie kosmetyku po id przeglądało 149 rzeczy co tick dla każdej noszonej rzeczy. Teraz mapa. | naprawione (`8fb91be`) |
| 5 | P2 | `LookStore`, `FavouriteStore` | Dwa szybkie kliknięcia (gwiazdka, zapis zestawu) zapisywały plik równocześnie; mógł zostać starszy stan. Teraz po kolei. | naprawione (`204377a`) |
| 6 | P2 | `KosmetykiPlugin:66` | Po przeładowaniu pluginu otwarte okno sklepu pozwalało wyjąć ikony. Teraz okna zamykane przy wyłączaniu. | naprawione (`fb24527`) |
| 7 | P2 | `ShopMenu` | Po kupieniu przymierzanej rzeczy przychodził komunikat „Koniec przymierzania… jeśli chcesz kupić”. Zakup kończy teraz przymierzanie. | naprawione (`0434b2e`) |
| 8 | P1 | `Collection:113` | Kto ma już 3 części kolekcji kupione osobno (np. rękawice + peleryna + skrzydła za 1000), dostaje czwartą przez „Kup całą” za 0 mcoin (nikt nie płaci za komplet więcej niż 899). Kto ma pelerynę i skrzydła, płaci za buty i rękawice 99 zamiast 350. Celowe wg testu, ale to darmowa rzecz. | naprawione 20.12 (decyzja Fiqa 2A): reszta kosztuje co najmniej tyle, co najdroższa brakująca część |
| 9 | P2 | `ShopMenu:651` | Okno potwierdzenia całej kolekcji pokazuje obrazek i nazwę jednej rzeczy z ceną kompletu („Ogniste buty – 899”). Potrzebna osobna grafika. | naprawione 24.12 (PR 328): kolekcja ma własne okno i potwierdzenie z postacią w całym stroju |
| 10 | P2 | `Wearers:1026` | Gdy gracz nosi czapkę, rękawice, buty albo skrzydła, prawdziwej zbroi nie da się włożyć przeciągnięciem ani Shift+klikiem (tylko prawy klik ze zbroją w ręce). Tryby zakładają zbroję kodem, więc dotyczy głównie trybów survival. | do zrobienia |
| 11 | P2 | `CosmeticLook:263`, `Wearers:616` | Cząsteczki aur, śladów i teleportów idą do wszystkich w promieniu 512 kratek (flaga „force”) zamiast 32; każdy punkt aury to osobny pakiet. | decyzja Fiqa (zasięg kontra wydajność) |
| 12 | P2 | `ShopMenu:410` | Kafelek „Aury” w garderobie nie pokazuje noszonego śladu ani efektu teleportu; prawy klik ich nie zdejmuje. | do zrobienia |
| 13 | P2 | `ShopMenu:907` | W „Moich zestawach” prawy dolny róg to „Zdejmij wszystko”, a wszędzie indziej „Zamknij”. Łatwo zdjąć wszystko przez pomyłkę. | do zrobienia |
| 14 | P2 | `ShopMenu:852` | Przymierzanie czapki, rękawic, butów, skrzydeł nic nie pokazuje przy prawdziwej zbroi w tym slocie; komunikat i tak mówi „naciśnij F5”. | do zrobienia |
| 15 | P3 | `ShopMenu:852` | Przymierzanie bez przerwy: co 15 s „Przymierz” = noszenie bez kupowania. | decyzja Fiqa |
| 15a | P2 | `ShopMenu:818` | Przy szybkim podwójnym kliknięciu „Kupuję” drugi klik trafiał w nowym oknie w „Zdejmij” i świeżo kupiona rzecz od razu się zdejmowała. Teraz klik w pierwszej chwili po otwarciu okna jest pomijany. | naprawione (`a45c4f3`) |
| 16 | P3 | paczka, `items/kosmetyki/glowa_*` | 5 czapek (czarodziej, cylinder, afro, pirat, kowboj) jest o 1–2 piksele większych niż slot w ekwipunku, więc gra ucina im czubek w slocie hełmu (brak `oversized_in_gui`, jak naprawiono w księdze Łowców). | do zrobienia (w `headwear.py`) |

Sprawdzone bez uwag: brak podwójnego pobierania mcoinów, nic nie kosztuje rzecz już posiadana, przymierzanie nic nie
zostawia, z okien sklepu nie da się nic wyjąć, kosmetyki znikają przy wyjściu, zmianie świata, śmierci, spectatorze
i wyłączeniu pluginu, zapisy poza głównym wątkiem, wszystkie 149 rzeczy mają grafiki w czcionkach sklepu.

## Minigry i Przeklęty Las (moduły minigry, las)

| # | Prio | Gdzie | Problem | Status |
|---|---|---|---|---|
| 1 | P1 | minigry `MinigameEngine.leftArena`, `ArenaListener` | Gracz, który w trakcie meczu wpisał /spawn albo trafił do innego świata, był teleportowany z powrotem na arenę jako widz i utykał („Nie czekasz w żadnej kolejce”). Teraz odpada z meczu tam, gdzie jest. | naprawione (`292e29d`, `6ca9cc1`) |
| 2 | P1 | minigry `join`, `joinQueue`, `formMatches` | /graj działało z wnętrza Łowców, Smecza, Lasu i Legend; gracz czekający w kolejce był w środku innej gry wyrywany na arenę i tracił ekwipunek. Teraz „Najpierw wyjdź z obecnej gry.”, a kto wszedł do innego trybu, wypada z kolejki z informacją. | naprawione (`f336b17`) |
| 3 | P1 | minigry `startParkour` | /parkour i „dołącz do znajomego” na parkourze wyrywały z innego trybu. | naprawione (`7955223`) |
| 4 | P1 | minigry `ArenaListener` | Widz meczu mógł z menu widza teleportować się do dowolnego gracza (do huba, podglądać Łowców). Teraz blokowane poza areną. | naprawione (`8f08541`) |
| 5 | P1 | minigry `BlockChanges`, las `Timber` | Zmiany na arenach i ścięte drzewa w Lesie są tylko w pamięci: przy zwykłym wyłączeniu wracają, ale po awarii serwera w trakcie gry zostają zniszczone na stałe. | do zrobienia |
| 6 | P2 | las `LasPlugin.join` | Świat Lasu wczytywał się dopiero przy pierwszym /las po restarcie, w głównym wątku (chwilowe przycięcie serwera); do tego czasu /las ranking odsyłał do /las. Teraz wczytuje się zaraz po starcie serwera. | naprawione (`f2731b2`) |
| 6a | P2 | las `LasPlugin.Run.enter` | Las nie liczył rozegranych gier, więc w menu Graj nie dało się go ocenić. Teraz wejście do rozgrywki liczy się jako gra (jak w Łowcach). | naprawione (`f2731b2`) |
| 7 | – | las `ForestShop` | Leśniczy (250 mcoinów), Kieszenie (120) i Szybkie zbiory (160) dają przewagę i nie da się ich zdobyć grą; zasada z CLAUDE.md mówi, że przewaga musi dać się zdobyć grą. | decyzja Fiqa |
| 8 | – | minigry `quit` → `pay` | Wyjście z serwera w trakcie meczu daje nagrodę za ostatnie miejsce tylko wtedy, gdy kończy mecz; niespójne. | naprawione 20.12 (decyzja Fiqa 9A): wychodzący przed końcem nic nie dostaje |
| 9 | P2 | minigry `ArenaListener.onQuit` | Obsługa z uprawnieniem budowania wraca po wyjściu w trakcie meczu w trybie widza. | do zrobienia |
| 10 | P2 | minigry `eliminate` | Kto spadł w czasie odliczania, wracał na pierwszy punkt startowy, nie na swój (w pojedynku obaj w jednym miejscu). Teraz wraca na swój. | naprawione (`8cdd18f`) |
| 11 | P3 | minigry `leftArena` | Gdy ktoś opuścił mecz przez /spawn, inni nie widzieli, że odpadł. Teraz widzą „X opuszcza mecz. Zostało: N”. | naprawione (`2f55e3b`) |
| 12 | P3 | las `LasPlugin` | Teksty Lasu są zwykłym tekstem, nie MiniMessage (bez ryzyka wstrzyknięcia). | do zrobienia |

Sprawdzone bez uwag: zapisy aren i tras w tle, Las bez zapisu na dysk w głównym wątku, sklep Lasu nie pobiera podwójnie,
nagroda za mecz raz, ucieczka z rankingowego pojedynku nie omija utraty punktów, sprzątanie przy zwykłym wyłączeniu.
