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
| 5 | PERFECT SMASH liczy „szczyt skoku” z prędkości gracza, której serwer dla graczy nie śledzi wiarygodnie. | PR 2: własny pomiar z pozycji |

### P2 – niedopracowane

| Nr | Problem | Stan |
|---|---|---|
| 6 | Zagrywający mógł podejść z piłką pod siatkę i zagrać stamtąd. | naprawione (PR 1): zostaje za linią końcową |
| 7 | Pierwszy kontakt mógł być od razu pełnym smeczem (ustalenie: bezpośrednia przebitka = wolniejszy lob). | PR 2 |
| 8 | Odbicie piłki daleko z boku albo zza pleców było tak samo mocne jak czyste. | PR 2 |
| 9 | Każde odbicie wygląda i brzmi prawie tak samo (jeden dźwięk, chmurka). | PR 2 |
| 10 | Miejsce upadku piłki po punkcie jest słabo zaznaczone. | PR 2 |
| 11 | 10 animacji wejścia to ta sama kropkowana linia w 10 kształtach, bez dźwięku i bez zakończenia. | PR 3 |
| 12 | Tylko 6 animacji zwycięstwa, brak animacji wyjścia. | PR 3 |
| 13 | Koniec meczu: ściana tekstu na czacie i 8 sekund stania. | PR 3 |
| 14 | Po meczu trzeba od nowa iść na pole, żeby zagrać jeszcze raz. | PR 3 |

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

### PR 2 – poprawki z audytu integratora (`/mnt/project-files/nocna-zmiana/audyt-smecz-0345.md`)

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

## Wyniki testów

| Kiedy | Co | Wynik |
|---|---|---|
| 4:15 | `./gradlew :smecz:build` (kompilacja, testy, spotless) po PR 1 | zielony |
| 8:20 | pełne `./gradlew build` po PR 2 | zielony |

## Do decyzji i na później

(uzupełniane na bieżąco)
