# Hub „Wielkie drzewo”

Wyspa z ogromnym drzewem, strumieniem i czterema wejściami do gier. Jedno z nich stoi na osobnej wysepce, do której prowadzi most. Świat `hub_drzewo`, pusty dookoła, zawsze południe.

## Układ (patrząc od startu na południe)

| Miejsce | Gdzie | Klasa |
| --- | --- | --- |
| Start gracza | taras na północy (0, 103, -23) | `HubPlan.SPAWN` |
| Łowcy Okazów | po lewej, wielki lis | `HuntersGate` |
| Smecz! | na wprost, puchar i piłka | `TournamentGate` |
| Legendy | po prawej, zamek z rycerzami | `LegendsGate` |
| Jak złowić Lewiatana | w prawo, na końcu alejki, na własnej wysepce (-60, -11): laguna, głowa Lewiatana i wędka | `LeviathanGate`, `Leviathan` |
| Mostek do łowiska | zaczyna się w linii z dalszym rycerzem Legend, prowadzi przez szkielet węża morskiego nad przepaścią | `Alley` |
| Wolne miejsce na następną grę | dalej w lewo, ruina „Wkrótce” | `RuinGate` |
| Parkour „Na szczyt drzewa” | start obok wejścia Łowców (12, 8), meta w koronie | `Climb` |

Na placu stoją Herold (menu gier) i Kupiec (sklep mcoin), przy starcie parkouru Zegarmistrz, na pomoście łowiska Rybak.

Przeklęty Las nie ma już wejścia w hubie ani kafelka w menu (decyzja Fiqa z 26.12.2026), sam tryb zostaje: [las.md](las.md). Dawne wejście z sową jest w historii gita (PR 317).

## Portale

W każdym wejściu wisi przezroczysty, powoli wirujący portal w kolorze gry: Łowcy zielony, Smecz pomarańczowy, Legendy fioletowy, Lewiatan turkusowy (prośba Fiqa z 29.12.2026: „każdy powinien mieć swój kolor, w miarę przezroczysty”, „od razu ekran ładowania i można grać”).

- `PortalLook` mówi, która gra ma jaki portal i jaki kolor ekranu ładowania. Obrazki rysuje `resourcepack/hub_portals.py` (kolory i przezroczystość są na górze pliku i w `frame`). Nowa gra = linijka w obu miejscach i `PortalLook.X.hang(...)` w jej bramie.
- Dotknięcie portalu od razu zasłania świat ekranem w ciemnym odcieniu tego samego koloru, z nazwą gry i paskiem (`Departures`). Ekran znika, gdy gracz ma bloki dookoła. Tak samo jest po kliknięciu postaci przy wejściu i po wybraniu gry w menu. Łowcy mają własny ekran (`LoadingScreen`), w tym samym kolorze co portal.
- Za portalem zostały 4 kratki tunelu. Kogo gra nie przyjęła w 3 sekundy, tego portal wypycha z powrotem.

## Ścieżki

Od placu do każdego wejścia idzie ścieżka (`Ways`). Przy stawie to zwykły bruk, a im bliżej wejścia, tym więcej kamieni tej gry: przy Legendach łupek i obsydian, przy Łowcach ziemia i ściółka, przy Smeczu piasek. Brzegi rozsypują się w trawę, żeby nigdzie nie było ostrej granicy. Palety i długość przejścia to stałe na górze `Ways`.

Ścieżka do łowiska jest otwarta aż do mostku. Pierwsze kości stoją dopiero na wysokości rycerza Legend, który jest najdalej od środka wyspy (`Alley.JAWS`), i są niskie, żeby ze startu nie zasłaniały innych wejść ani napisu łowiska (uwaga Fiqa z 26.12.2026).

## Jak to działa

- **Mapa jest w kodzie.** `HubPlan.create()` liczy wszystkie bloki (`BlockMap`) i to, co stoi obok bloków: napisy, postacie, tabliczki (`Scene`). Przy starcie serwera `HubWorld` porównuje odcisk planu z tym, co zapisał w świecie. Gdy plan się zmienił, `MapSync` poprawia tylko inne bloki, więc po zmianie mapy wystarczy wgrać plugin.
- **Start i bramy** też idą z planu do `config.yml` przy każdym starcie. Punkty starego huba z wyspami (`wyspy`) usuwa `IslandFarewell`; stary świat zostaje na dysku, ale się nie ładuje.
- **Napisy, postacie i pola do klikania** stawia `SceneStage` i nie zapisuje ich w świecie.
- `/hubadmin zbuduj` naprawia bloki, gdy ktoś coś zepsuje.

## Parkour

Trasa ma 55 stopni i 5 punktów kontrolnych: korzeń, grzyby wokół pnia, deski na łańcuchach, drabina, korona. Wystarczy wejść na szmaragdowy blok. Kto spadnie przed pierwszym punktem, ląduje na ziemi i jest wolny; dalej wraca na ostatni punkt. Hub daje trasę przez `ParkourCourses` z `core-api`, a czas, rekordy i nagrody liczy `minigry`. `ClimbTest` pilnuje, żeby każdy skok dało się zrobić.

## Skok do przodu

Dwa razy spacja w hubie wyrzuca gracza ok. 9 kratek tam, gdzie patrzy (`LeapListener`, zasada w `AirJump`). Drugi raz można skoczyć dopiero po dotknięciu ziemi. Nie działa w czasie biegu parkouru, w wodzie, na drabinie i gdy ktoś ma włączone latanie (`/fly`, tryb kreatywny). W grach skoku nie ma.

## Zamknięta gra

Przełącznik to `UnderConstruction.GAMES` w `core-api`. Dopóki jest tam `lowisko`, na wejściu łowiska świeci „Otwarcie wkrótce”, kafelek w menu ma napis „W budowie” i wchodzą tylko Właściciel i Admin. Po usunięciu wpisu i restarcie serwera wejście i kafelek same zmieniają się w gotowe.
