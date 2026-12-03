# Łowcy Okazów

Gra w łapanie zwierząt, plugin `MchostingLowy` (moduł `lowy`). Własna gra w gatunku „strzelaj, łap, zarabiaj”: nazwa, mapa, zwierzęta, broń i liczby są nasze.

## Jak się gra

1. Gracz staje na podeście i strzela z łuku albo kuszy do zwierząt na polach przed sobą. Strzały nikogo nie ranią: trafione zwierzę zostaje złapane.
2. Złapane zwierzę trafia do zagrody gracza (za placem) i co sekundę daje monety łowcy (⛁). Monety są tylko w tej grze, nie mieszają się z monetami huba.
3. Przy każdym złapaniu losuje się odmiana: rozmiar (Duży ×2, Wielki ×5, Olbrzymi ×15) i futro (Złote ×3, Szmaragdowe ×10, Netherytowe ×50). Mnożniki się łączą. Szansę zwiększa broń (szczęście) i odległość strzału (co 60 m tyle szczęścia, ile daje broń).
4. Pola mają 6 stref, od podestu w dal: Łąka, Las, Sawanna, Pustynia, Tundra, Bagno. Dalsze strefy mają lepsze zwierzęta, ale wymagają zasięgu. Strzała gracza znika nad strefą, której jeszcze nie odblokował.
5. Zasięg rośnie od trafień w tarczę na strzelnicy (po prawej od podestu). Lepsze tarcze (sklep) dają więcej zasięgu za trafienie.
6. W szmaragdzie na pasku: sklep z bronią, tarcze, lista zwierząt (wstaw/zdejmij, sprzedaj, „Wstaw najlepsze”) i rozbudowa zagrody (8 → 16 miejsc).

Zarabiają tylko zwierzęta w zagrodzie i tylko wtedy, gdy gracz jest w grze. Nic nie da się kupić za prawdziwe pieniądze.

## Liczby

Wszystkie liczby są w czystych klasach Javy (bez Bukkit), łatwo je zmienić i przetestować:

| Co | Gdzie |
|---|---|
| Strefy i wymagany zasięg | `Zone` |
| Zwierzęta, zarobek na sekundę, jak często się pojawiają | `Species` |
| Rozmiary i futra (szanse, mnożniki) | `Size`, `Finish` |
| Losowanie przy złapaniu | `CatchRoll` |
| Broń (cena, szczęście, szybkość strzał) | `Weapon` |
| Tarcze treningowe | `TargetTier` |
| Rozbudowa zagrody | `PenUpgrade` |
| Stan gracza i zakupy | `Hunter` |
| Zapis gracza | `HunterCodec` (plik `plugins/MchostingLowy/gracze/<uuid>.properties`) |
| Mapa (koordynaty i bloki) | `Layout`, `MapPlan` |

## Mapa

Świat `lowy` (pusty, bez generowania terenu). `/lowyadmin generuj` stawia mapę z `MapPlan`:

- plac ze spawnem (0, 64, -10), patrzy na południe,
- podest do strzelania (z 0..6, y 63) nad polami (y 57, z 12..161, po 25 bloków na strefę, x -36..36),
- strzelnica (x 42..56), tarcza z bloków `TARGET` na z 28,
- 12 zagród w dwóch rzędach za placem, przydzielanych graczom, którzy są w grze.

Zwierzęta na polach i w zagrodach oraz napisy nie zapisują się ze światem: plugin tworzy je od nowa po starcie.

## Na później

- Wejście z kompasu w hubie (teraz `/lowy`).
- Ranking najlepszych łowców, zadania dzienne, wydarzenia (np. podwójne monety na godzinę dla wszystkich).
