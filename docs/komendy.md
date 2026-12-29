# Komendy i uprawnienia

Lista komend i uprawnień dostępnych obecnie w pluginach sieci.

## Komendy

| Komenda | Kto może użyć | Co robi | Plugin |
|---|---|---|---|
| `/profil` | każdy gracz | Pokazuje poziom, ile XP brakuje do kolejnego poziomu, monety i serię nagród dnia. | `MchostingCore` |
| `/konto <gracz>` | `mchosting.core.admin` (gracz lub konsola) | Pokazuje stan konta wybranego gracza. | `MchostingCore` |
| `/konto <gracz> xp <ilosc>` | `mchosting.core.admin` (gracz lub konsola) | Dodaje graczowi podaną liczbę XP (`<ilosc>` co najmniej 1). | `MchostingCore` |
| `/konto <gracz> monety <zmiana>` | `mchosting.core.admin` (gracz lub konsola) | Zmienia liczbę monet gracza; liczba ujemna zabiera monety i nie da się zejść poniżej zera (przy zbyt małej liczbie monet nic nie zmienia). | `MchostingCore` |
| `/spawn` | każdy gracz | Przenosi na punkt spawnu huba. | `MchostingHub` |
| `/nagroda` | każdy gracz | Odbiera dzienną nagrodę (XP i monety). | `MchostingHub` |
| `/wroc` | każdy gracz | Przenosi z powrotem na serwer klienta, jeśli gracz ma ważny bilet powrotu. | `MchostingHub` |
| `/hubadmin ustaw <punkt>` | `mchosting.hub.admin` (gracz) | Zapisuje miejsce stania jako wybrany punkt w dolinie (lista punktów poniżej). | `MchostingHub` |
| `/hubadmin brama <gra> rog1` | `mchosting.hub.admin` (gracz) | Zapisuje pierwszy róg bramy minigry (`spleef`, `tntrun`, `parkour`, `duels`). | `MchostingHub` |
| `/hubadmin brama <gra> rog2` | `mchosting.hub.admin` (gracz) | Zapisuje drugi róg bramy i włącza dołączanie do kolejki po wejściu w bramę. | `MchostingHub` |
| `/hubadmin zbuduj` | `mchosting.hub.admin` (gracz lub konsola) | Stawia od nowa wszystkie bloki huba tak, jak w planie, i mówi, ile poprawił. | `MchostingHub` |
| `/hubadmin punkty` | `mchosting.hub.admin` (gracz lub konsola) | Wypisuje wszystkie punkty w dolinie i ich zapisane współrzędne. | `MchostingHub` |
| `/graj` | każdy gracz | Otwiera menu gier (to samo co kompas). | `MchostingHub` |
| `/graj <gra>` | każdy gracz | Dołącza do kolejki minigry (`spleef`, `tntrun`, `duels`) lub otwiera menu parkouru (`parkour`). | `MchostingMinigry` |
| `/graj duels <zestaw>` | każdy gracz | Dołącza do zwykłej kolejki Duels z wybranym zestawem (`miecz`, `luk`, `mace`, `netheryt`, `uhc`). | `MchostingMinigry` |
| `/graj duels <zestaw> ranking` | każdy gracz | Dołącza do rankingowej kolejki Duels z wybranym zestawem. | `MchostingMinigry` |
| `/opusc` | każdy gracz | Wychodzi z kolejki, trwającego meczu (jako gracz lub widz) albo trasy parkouru. | `MchostingMinigry` |
| `/minigryadmin swiat <nazwa>` | `mchosting.minigry.admin` (gracz) | Tworzy pusty świat na areny i przenosi do niego. | `MchostingMinigry` |
| `/minigryadmin arena lista` | `mchosting.minigry.admin` (gracz lub konsola) | Wypisuje wszystkie areny i braki przed włączeniem. | `MchostingMinigry` |
| `/minigryadmin arena utworz <arena> <gra>` | `mchosting.minigry.admin` (gracz) | Tworzy nową arenę dla podanej gry w bieżącym świecie. | `MchostingMinigry` |
| `/minigryadmin arena spawn <arena>` | `mchosting.minigry.admin` (gracz) | Dodaje punkt startowy w miejscu stania. | `MchostingMinigry` |
| `/minigryadmin arena czyscspawny <arena>` | `mchosting.minigry.admin` (gracz) | Usuwa wszystkie punkty startowe areny. | `MchostingMinigry` |
| `/minigryadmin arena rog1 <arena>` | `mchosting.minigry.admin` (gracz) | Zapisuje pierwszy róg obszaru areny. | `MchostingMinigry` |
| `/minigryadmin arena rog2 <arena>` | `mchosting.minigry.admin` (gracz) | Zapisuje drugi róg i ustawia obszar areny. | `MchostingMinigry` |
| `/minigryadmin arena wysokosc <arena>` | `mchosting.minigry.admin` (gracz) | Ustawia wysokość Y, poniżej której gracz odpada. | `MchostingMinigry` |
| `/minigryadmin arena wlacz <arena>` | `mchosting.minigry.admin` (gracz) | Włącza gotową arenę. | `MchostingMinigry` |
| `/minigryadmin arena wylacz <arena>` | `mchosting.minigry.admin` (gracz) | Wyłącza arenę. | `MchostingMinigry` |
| `/minigryadmin arena usun <arena>` | `mchosting.minigry.admin` (gracz lub konsola) | Usuwa arenę. | `MchostingMinigry` |
| `/parkour` | każdy gracz | Otwiera menu wyboru trasy parkouru. | `MchostingMinigry` |
| `/parkour <trasa>` | każdy gracz | Rozpoczyna wskazaną gotową trasę parkouru. | `MchostingMinigry` |
| `/parkour top <trasa>` | każdy gracz (lub konsola) | Pokazuje 10 najlepszych czasów na wskazanej trasie. | `MchostingMinigry` |
| `/parkouradmin lista` | `mchosting.minigry.admin` (gracz lub konsola) | Wypisuje wszystkie trasy parkouru i braki przed włączeniem. | `MchostingMinigry` |
| `/parkouradmin generuj` | `mchosting.minigry.admin` (gracz) | Generuje 10 gotowych tras parkouru w świecie `parkour`. | `MchostingMinigry` |
| `/parkouradmin utworz <trasa> <trudnosc> <nazwa>` | `mchosting.minigry.admin` (gracz) | Tworzy własną trasę parkouru (trudność 1–10). | `MchostingMinigry` |
| `/parkouradmin start <trasa>` | `mchosting.minigry.admin` (gracz) | Ustawia start trasy w miejscu stania. | `MchostingMinigry` |
| `/parkouradmin punkt <trasa>` | `mchosting.minigry.admin` (gracz) | Dodaje punkt kontrolny w miejscu stania. | `MchostingMinigry` |
| `/parkouradmin czyscpunkty <trasa>` | `mchosting.minigry.admin` (gracz) | Usuwa wszystkie punkty kontrolne trasy. | `MchostingMinigry` |
| `/parkouradmin meta <trasa>` | `mchosting.minigry.admin` (gracz) | Ustawia metę na bloku pod graczem. | `MchostingMinigry` |
| `/parkouradmin wysokosc <trasa>` | `mchosting.minigry.admin` (gracz) | Ustawia wysokość upadku dla ostatniego punktu (lub startu). | `MchostingMinigry` |
| `/parkouradmin wlacz <trasa>` | `mchosting.minigry.admin` (gracz) | Włącza trasę parkouru. | `MchostingMinigry` |
| `/parkouradmin wylacz <trasa>` | `mchosting.minigry.admin` (gracz) | Wyłącza trasę parkouru. | `MchostingMinigry` |
| `/parkouradmin usun <trasa>` | `mchosting.minigry.admin` (gracz lub konsola) | Usuwa trasę parkouru. | `MchostingMinigry` |
| `/lowy` | każdy gracz | Wchodzi do gry „Łowcy Okazów”, a będąc w grze otwiera główne menu. | `MchostingLowy` |
| `/lowy wyjdz` | każdy gracz | Wychodzi z gry „Łowcy Okazów” z powrotem do huba. | `MchostingLowy` |
| `/lowy dodatki` | każdy gracz | W grze „Łowcy Okazów” otwiera sklep z dodatkami do strzału (iskierki, wstęga, finał). | `MchostingLowy` |
| `/lowy klasy` | każdy gracz | W grze „Łowcy Okazów” otwiera okno klas za mcoiny. | `MchostingLowy` |
| `/lowyadmin generuj` | `mchosting.lowy.admin` (gracz) | Tworzy świat `lowy`, buduje mapę i przenosi do gry. | `MchostingLowy` |
| `/lowyadmin monety <ile>` | `mchosting.lowy.admin` (gracz) | Testowo dodaje monety w swojej grze „Łowcy Okazów” (`<ile>` co najmniej 1). | `MchostingLowy` |
| `/lowyadmin zasieg <ile>` | `mchosting.lowy.admin` (gracz) | Testowo dodaje zasięg w swojej grze „Łowcy Okazów” (`<ile>` co najmniej 1). | `MchostingLowy` |
| `/lowyadmin wydarzenie` | `mchosting.lowy.admin` (gracz) | Od razu zaczyna wydarzenie krainy, w którą celuje administrator. | `MchostingLowy` |
| `/lowyadmin reset` | `mchosting.lowy.admin` (gracz) | Resetuje własny postęp w grze „Łowcy Okazów”. | `MchostingLowy` |
| `/lowisko` | `mchosting.budowa.wejscie` (Właściciel i Admin) | Wchodzi z huba do gry „Jak złowić Lewiatana” (w budowie). | `MchostingLowisko` |
| `/lowisko wyjdz` | `mchosting.budowa.wejscie` (Właściciel i Admin) | Wychodzi z „Wielkiego Łowiska” do huba. | `MchostingLowisko` |
| `/lowisko poziom <latwy, sredni, trudny>` | `mchosting.budowa.wejscie` (Właściciel i Admin) | Zmienia trudność holu od następnej ryby, żeby porównać trzy wersje. | `MchostingLowisko` |
| `/lowisko ryba <ryba> [mutacja]` | `mchosting.budowa.wejscie` (Właściciel i Admin) | Następna weźmie wybrana ryba, żeby obejrzeć każdą bez czekania na szczęście. | `MchostingLowisko` |
| `/pomysl <tekst>` (także `/pomysł`, `/blad`, `/błąd`) | każdy gracz | Zapisuje pomysł albo błąd razem z tym, w jakiej grze i miejscu jest gracz. Samo `/pomysl` mówi, jak to napisać. | `MchostingUwagi` |
| `/uwagi` | `mchosting.uwagi.admin` (gracz lub konsola) | Od razu wypisuje do konsoli serwera listę uwag graczy od ostatniego wieczoru. | `MchostingUwagi` |
| `/hub` | każdy gracz (na serwerze klienta, gdy `hub.command` włączone) | Zapisuje bilet powrotu i przenosi do huba `mchosting.pl`. | `MchostingLink` |
| `/serwer` | każdy gracz (na serwerze klienta z połączonymi serwerami) | Wypisuje listę połączonych serwerów tego właściciela. | `MchostingLink` |
| `/serwer <nazwa>` | każdy gracz (na serwerze klienta z połączonymi serwerami) | Przenosi na wskazany połączony serwer tego właściciela. | `MchostingLink` |
| `/lobby` | każdy gracz (na serwerze klienta, gdy ustawiono inne lobby) | Przenosi na serwer-lobby właściciela. | `MchostingLink` |

### Punkty do `/hubadmin ustaw <punkt>`

| Nazwa w komendzie | Nazwa wyświetlana |
|---|---|
| `spawn` | Spawn |
| `minigry` | Minigry (północ) |
| `tryby` | Tryby (wschód) |
| `aleja` | Aleja serwerów (południe) |
| `amfiteatr` | Amfiteatr (zachód) |

## Uprawnienia

| Uprawnienie | Co daje | Domyślnie |
|---|---|---|
| `mchosting.core.admin` | Podgląd i zmiana kont graczy (`/konto`). | `op` |
| `mchosting.hub.build` | Budowanie, niszczenie bloków i przesuwanie przedmiotów w hubie. | `op` |
| `mchosting.hub.admin` | Ustawianie punktów i bram w dolinie (`/hubadmin`). | `op` |
| `mchosting.minigry.admin` | Ustawianie aren (`/minigryadmin`), tras parkouru (`/parkouradmin`) i budowanie w światach aren. | `op` |
| `mchosting.lowy.admin` | Budowanie mapy Łowców Okazów (`/lowyadmin`) i komendy testowe. | `op` |
| `mchosting.uwagi.admin` | Lista uwag graczy do konsoli od razu (`/uwagi`). | `op` |
