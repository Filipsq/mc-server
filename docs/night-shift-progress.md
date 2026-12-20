# Nocna zmiana „Ultimate Server Polish” – postęp

Plik prowadzony na bieżąco, żeby dało się wznowić pracę po przerwie. Czasy w czasie polskim.

- Gałąź robocza: `claude/ultimate-server-polish` (wychodzi z wersji testowej `codex/lowy-tunele-test`).
- Do `main` nic nie scalamy. Bez produkcji, bez resetu danych graczy, bez zmian cen i dużych zmian ekonomii.
- Na serwer testowy wgrywa tylko wątek integrujący, zawsze z `claude/ultimate-server-polish`.

## Aktualny etap

Etap 2: audyt całego serwera (od 20.12, 3:45). Etap 1 (scalenie i wgranie) zakończony.

## Wykonane

### Wspólne scalenie (PR 198 → `codex/lowy-tunele-test`, commit `4516228`)

Scalone w całości: sklep mcoin 3.0 i garderoba (PR 190 ze stanem `ad97a43`, razem ze szkicami 188 i 189),
lochy Legend (PR 194), bronie i walka Legend (PR 196), kompas teleportacji Łowców (PR 191), maszyny Łowców (PR 195).

Co trzeba było pogodzić:

- `Pack.java` i `Expedition.java` (lochy + bronie): przeciwnik zatrzymany bronią stoi (`held`), gniazda w salach elity
  nie atakują (`nest`); stary kod ataku usunięty zgodnie z nowym systemem walki, `leaveDelve()` zostaje.
- `Fray.push`: odrzut i przyciąganie nie przesuwają gniazd i pilnują granic sali lochu (`Pack.outside`) zamiast stałego promienia.
- Okienka w paczce zasobów (`WINDOWS` w `generator.py`, czcionka `okna.json`): sklep i maszyny Łowców zajęły te same numery 28–31.
  Okienka sklepu zostały na 28–31, maszyny dostały 32–37 (`WindowGlyphs.Window`).
- `audio/sounds.json`: dźwięki broni i muzyka razem (350 zdarzeń), nic nie nadpisane.

Sprawdzone: `./gradlew build` zielony na GitHubie i lokalnie; paczka zasobów składa się (7364 pliki), wszystkie pliki JSON
poprawne, brak odwołań do nieistniejących tekstur, modeli, czcionek i dźwięków, brak zdublowanych znaków w czcionkach.

## Znalezione problemy

(lista audytu w `docs/night-shift-audit.md`)

## Decyzje projektowe

- Numery okienek sklepu mają pierwszeństwo przed numerami okienek maszyn (sklep został scalony pierwszy i ma więcej kodu od nich zależnego).

## Wątek Łowcy Okazów i hub

Postęp, znalezione problemy i decyzje tego wątku: `docs/night-shift-lowcy-hub.md`.

## Wyniki testów

| Kiedy | Co | Wynik |
|---|---|---|
| 20.12 3:33 | build PR 198 (GitHub) | zielony |
| 20.12 3:33 | `./gradlew build` lokalnie | zielony |
| 20.12 3:39 | wgranie `codex/lowy-tunele-test` (`4516228`) na serwer testowy | udane: 11 pluginów włączonych, brak wyjątków, paczka zasobów wgrana, start w 52 s |

## Pozostałe zadania

- Audyt całego serwera (P0–P3), poprawki stabilności i wydajności.
- Integracja prac wątków nocnych (Legendy, Smecz, Łowcy + hub).
- Raport końcowy.

## Smecz! (wątek Smecza)

Audyt, lista zmian i wyniki testów Smecza są w `docs/night-shift-smecz.md`.

- PR 1 (stabilność): błąd ticka po wyjściu gracza w trakcie szczupaka, izolacja błędów między meczami, wyjście w czasie
  powtórki, wyjście zagrywającego w trakcie wymiany, zagrywka zza linii końcowej.
- Część 2 (zasady uderzeń): pierwsze odbicie = lob, słabe odbicie z boku i zza pleców, PERFECT za szczyt skoku,
  własny wygląd i dźwięk każdego odbicia, oznaczenie miejsca upadku piłki przy punkcie.
- Część 3 (animacje i koniec meczu): dźwięk i finał w każdej animacji, 4 nowe zwycięstwa, nowa kategoria 10 animacji
  wyjścia, podsumowanie meczu na tablicy nad siatką, „Zagraj ponownie” w lobby. Ceny nowych animacji do decyzji Fiqa.
