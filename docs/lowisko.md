# Wielkie Łowisko

**W budowie od 25.12.2026, etap 1: próba samego łowienia.** Wchodzą tylko Właściciel i Admin (uprawnienie `mchosting.budowa.wejscie`), komendą `/lowisko` z huba. Gry nie ma jeszcze w menu ani na bramie w hubie. Żeby otworzyć ją dla wszystkich, usuń `"lowisko"` ze zbioru `GAMES` w `core-api/.../UnderConstruction.java`.

## Jak się łowi

1. Zarzuć wędkę prawym przyciskiem. Po 3 do 8 sekundach podpływa ryba, widać i słychać bąbelki.
2. Gdy spławik zniknie i pojawi się „!”, kliknij prawym. Masz na to 1,6 sekundy. Kliknięcie w pierwszych 0,65 sekundy to szybkie zacięcie: pasek zaczyna od 45% zamiast 30%.
3. Na pasku trzymaj rybę w swoim polu. Spacja (albo Shift) przesuwa pole w prawo, puszczenie w lewo. Ryba stoi, mruga i patrzy tam, gdzie zaraz skoczy, a potem skacze. Ryba w polu: pasek rośnie. Poza polem: spada, ale dopiero po 0,2 sekundy.
4. Pierwszej ryby nie da się zgubić, a hol rusza dopiero po pierwszym naciśnięciu. Kto ani razu nie wypuści ryby z pola, dostaje na karcie „Idealny hol!”.

Złowiona ryba wyskakuje z wody i obraca się przed graczem z kartą: rzadkość, waga, mutacja, nowy gatunek albo rekord. W etapie 1 nic się nie zapisuje, rekordy znikają po wyjściu.

Do huba wraca się drzwiami z ostatniego pola paska, komendą `/lowisko wyjdz` albo `/spawn`.

## Ryby

24 gatunki Portu są w `Species.java`, szanse w `Rarity.java`: zwykła 55%, niezwykła 27%, rzadka 12%, epicka 4,8%, legendarna 1%, mityczna 0,2%. Mutacje (`Mutation.java`): Błyszcząca 1 na 15, Lodowa 1 na 60, Złota 1 na 200, Widmowa 1 na 1000.

## Port

Świat `lowisko_port_v1` powstaje z kodu przy starcie serwera (`Harbour` i klasy obok). Miejsca do łowienia są w `Harbour.FISHING`, a miejsca dla przyszłych sprzedawców w `Harbour.SELLERS`. Po zmianie mapy zmień nazwę świata w `LowiskoPlugin`, bo gotowe kawałki świata nie budują się same od nowa.

## Paczka zasobów

- Ryby i pasek holu: `python3 resourcepack/lowisko.py` (kształty także w `lowisko_fish.py`). Wszystkie ryby mają jedną wspólną paletę 16 na 16 kolorów, a mutacja to ta sama ryba z inną paletą. Zajęte są 182 z 256 kolorów.
- Dźwięki: `resourcepack/lowisko_sfx.py`, opis w [lowisko-dzwieki.md](lowisko-dzwieki.md).

## Próby

`ReelTest` gra tysiące holi z opóźnioną ręką i pilnuje, że przy zwykłym internecie da się złowić każdą rybę. `HarbourTest` sprawdza, czy da się przejść do każdego miejsca łowienia i czy pierwszy rzut wpada do wody.
