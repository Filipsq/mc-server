# Nocna zmiana – Łowcy Okazów i hub

Postęp wątku „Dopracować Łowców i hub w nocnej zmianie”. Czasy w czasie polskim, 20.12.2026.
Wszystko trafia do `claude/ultimate-server-polish` przez PR-y; scala i wgrywa wątek integrujący.

## Wykonane

| Kiedy | Co | Jak sprawdzone |
|---|---|---|
| 4:40 | Przegląd PR 191 (kompas teleportacji), PR 193 (chodzenie W/A/S/D), PR 195 (maszyny) w kodzie | testy `TeleportsTest`, `AimDriveTest`, `MachinesTest` zielone; w grze niesprawdzone |
| 4:55 | Księga okazów: figurki nie są przycinane (`oversized_in_gui` w 134 plikach paczki) | `generator.py --zip-only`, `check_book.py`, plansza wszystkich 67 figurek obejrzana |
| 5:15 | Podium TOP 3: skin gracza zapisywany z jego grą i pokazywany po wylogowaniu | `PodiumSkinTest`, `./gradlew :lowy:build` |
| 5:35 | Broń: powrót do wcześniej kupionej broni bez płacenia drugi raz (klik w sklepie Rusznikarza) | `WeaponChoiceTest`, `./gradlew :lowy:build` |

## Znalezione problemy

- P1 (naprawione): figurki w księdze okazów ucięte u góry i po bokach. Przyczyna: gra od wersji 1.21.6 ucina każdy
  przedmiot w okienku do jego pola; figurki mają skalę 1,55. Ta sama przyczyna dotyczy modeli w `kosmetyki` (38 plików)
  i `legendy` (632 pliki), jeśli są pokazywane w okienkach — przekazane wątkowi integrującemu.
- P2 (naprawione): figurka na podium po wylogowaniu gracza brała skin „po nicku”, więc gracz bez konta premium
  albo ze skinem nadanym przez serwer zmieniał się w kogoś innego.
- P2 (naprawione): po kupieniu nowej broni nie dało się wrócić do poprzedniej (np. z pistoletu do łuku).

## Decyzje projektowe

- Starsza broń strzela ze swoim szczęściem i szybkością, nie z liczbami najlepszej. Balans się nie zmienia,
  a gracz wybiera, czym woli strzelać.
- W pamięci serwera trzymane są tylko skiny trójki z podium, nie wszystkich graczy.

## Do sprawdzenia w grze

- Księga: czy figurki mieszczą się w całości (także z blaskiem złotych okazów).
- Podium: gracz z TOP 3 wychodzi z serwera, figurka ma dalej jego skin (do minuty po wyjściu).
- Rusznikarz: klik na kupioną wcześniej broń daje ją do ręki, klik na najlepszą wraca do niej.
