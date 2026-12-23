# Hub „Wielkie drzewo”

Jedna wyspa z ogromnym drzewem, strumieniem i czterema wejściami do gier. Świat `hub_drzewo`, pusty dookoła, zawsze południe.

## Układ (patrząc od startu na południe)

| Miejsce | Gdzie | Klasa |
| --- | --- | --- |
| Start gracza | taras na północy (0, 103, -23) | `HubPlan.SPAWN` |
| Łowcy Okazów | po lewej, wielki lis | `HuntersGate` |
| Smecz! | na wprost, puchar i piłka | `TournamentGate` |
| Legendy | po prawej, zamek z rycerzami | `LegendsGate` |
| Przeklęty Las | dalej w prawo, sowa | `ForestGate` |
| Wolne miejsce na następną grę | dalej w lewo, ruina „Wkrótce” | `RuinGate` |
| Parkour „Na szczyt drzewa” | start obok wejścia Łowców (12, 8), meta w koronie | `Climb` |

Na placu stoją Herold (menu gier) i Kupiec (sklep mcoin), przy starcie parkouru Zegarmistrz.

## Jak to działa

- **Mapa jest w kodzie.** `HubPlan.create()` liczy wszystkie bloki (`BlockMap`) i to, co stoi obok bloków: napisy, postacie, tabliczki (`Scene`). Przy starcie serwera `HubWorld` porównuje odcisk planu z tym, co zapisał w świecie. Gdy plan się zmienił, `MapSync` poprawia tylko inne bloki, więc po zmianie mapy wystarczy wgrać plugin.
- **Start i bramy** też idą z planu do `config.yml` przy każdym starcie. Punkty starego huba z wyspami (`wyspy`) usuwa `IslandFarewell`; stary świat zostaje na dysku, ale się nie ładuje.
- **Napisy, postacie i pola do klikania** stawia `SceneStage` i nie zapisuje ich w świecie.
- `/hubadmin zbuduj` naprawia bloki, gdy ktoś coś zepsuje.

## Parkour

Trasa ma 55 stopni i 5 punktów kontrolnych: korzeń, grzyby wokół pnia, deski na łańcuchach, drabina, korona. Wystarczy wejść na szmaragdowy blok. Kto spadnie przed pierwszym punktem, ląduje na ziemi i jest wolny; dalej wraca na ostatni punkt. Hub daje trasę przez `ParkourCourses` z `core-api`, a czas, rekordy i nagrody liczy `minigry`. `ClimbTest` pilnuje, żeby każdy skok dało się zrobić.

## Zamknięta gra

Przełącznik to `UnderConstruction.GAMES` w `core-api`. Dopóki jest tam `las`, wejście wygląda jak plac budowy (`ForestGate`, `SiteSigns`) i wchodzą tylko Właściciel i Admin. Po usunięciu wpisu i restarcie serwera wejście samo zmienia się w gotowe.
