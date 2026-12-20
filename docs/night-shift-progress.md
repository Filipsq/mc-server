# Nocna zmiana „Ultimate Server Polish” – postęp

Plik prowadzony na bieżąco, żeby dało się wznowić pracę po przerwie. Czasy w czasie polskim.

- Gałąź robocza: `claude/ultimate-server-polish` (wychodzi z wersji testowej `codex/lowy-tunele-test`).
- Do `main` nic nie scalamy. Bez produkcji, bez resetu danych graczy, bez zmian cen i dużych zmian ekonomii.
- Na serwer testowy wgrywa tylko wątek integrujący, zawsze z `claude/ultimate-server-polish`.

## Aktualny etap

Zakończone 20.12 ok. 9:10. Etap 3 (8:12–9:10): integracja prac wątków nocnych, audyt modułów wspólnych, cztery
wgrania na serwer testowy (ostatnie o 9:00, kod `95eef39`), raport dla Fiqa (`docs/night-shift-raport.md`).
Etapy 1 (scalenie i wgranie) i 2 (start audytu) zakończone w nocy. Wątki nocne stały od ok. 3:50 do 8:12 na limicie
użycia i wznowiły pracę o 8:12.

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

### Integracja rano (8:12–9:30, wątek integrujący)

Scalone do `claude/ultimate-server-polish` (każdy PR z zielonym buildem na GitHubie):

| PR / gałąź | Co |
|---|---|
| PR 199 | Smecz: stabilność meczu po wyjściu gracza, izolacja błędów między meczami |
| `claude/mchosting-cosmetics-v3` (`a917689`, `c29bc78`) | garderoba: 10 kolekcji, „Cała kolekcja” za 899, peleryny P04–P10, tęczowe buty i rękawice, folder `MCHOSTING_COLLECTIONS` |
| `audit/core` | konto gracza: ponowne wejście bez utraty postępu, mcoiny zapisywane od razu, 10 min na pobranie paczki |
| `audit/kosmetyki` | sklep: podwójny klik nie kupuje bez potwierdzenia, mniej pakietów za peleryny i ozdoby, szybsze szukanie kosmetyków |
| `audit/minigry` | minigry: /spawn w trakcie meczu nie więzi na arenie, kolejka nie wyrywa z innego trybu, widz nie ucieka z areny |
| PR 201, 202, 205 | Smecz: poprawki z audytu, odczucie uderzeń, animacje z dźwiękiem, 10 animacji wyjścia, podsumowanie meczu, „Zagraj ponownie”, rzadsze powtórki |
| PR 200 | Łowcy: księga bez ucinania figurek, skiny na podium, powrót do kupionej broni |
| PR 203 | Legendy: przeciwnicy ożywają (animacje, głosy, zabójca i zaklinacz), elitarna gwardia |
| PR 204 | Łowcy i hub: teksty huba dla nowego gracza, menu Łowców przy starszej broni, tabela balansu broni |
| PR 206, 209 | Smecz: podpowiedzi dla nowych graczy, napis i dźwięk przy piłce setowej i meczowej |
| PR 207 | Legendy: szaman nie leczy gniazd, widoczny promień leczenia, iskry skarbnika, błysk bossa |
| PR 208 | hub: Przeklęty Las w menu Graj (kafelek w paczce zasobów) |
| PR 211, 215, 217 | Legendy: lont zapalnika, lot strzały, spadający czar, jeden okrzyk na salę; ostatni wróg dogrywa śmierć, fanfara po oczyszczeniu sali; opis szkieletu kończyn (szkic PR 218, nie scalony, czeka na decyzję Fiqa) |
| PR 216 | Łowcy: karta „Sklep z bronią” pokazuje broń w ręce, gdy gracz strzela starszą bronią |
| `f136b9b` | rangi i znajomi: nieudany zapis listy ponawiany przy następnym okresowym zapisie |
| `d47dc30`, `a45c4f3`, `05d9e08`, `abb39e0`, `2f55e3b` | rangi: nicki graczy, którzy wyszli, nie zostają w drużynach rang; sklep: drugi klik po zakupie nie zdejmuje kupionej rzeczy; Legendy liczą rozegrane wyprawy (ocena w menu); jaśniejszy komunikat, gdy konto się nie wczyta; /serwer najpierw sprawdza zalogowanie; minigry: inni widzą, że ktoś opuścił mecz |
| PR 213 | Smecz: ostrzeżenie w ostatnich 3 s zegara strony, jaśniejszy napis po końcu czasu |
| PR 214 | hub: profil z kartami wszystkich gier (Legendy i Las doszły) i przyciskiem Zamknij |
| `f2731b2`, `8cdd18f` | Las: świat wczytywany po starcie serwera, liczenie rozegranych gier (ocena w menu); minigry: spadnięcie w odliczaniu wraca na własny start |
| `edfe927` | mcoiny czekające na gracza nie giną, gdy jego konto się nie wczyta; błędy połączenia z panelem widać w konsoli |

## Znalezione problemy

Pełna lista audytu (P0–P3, co naprawione, co czeka na decyzję): `docs/night-shift-audit.md`.

## Decyzje projektowe

- Numery okienek sklepu mają pierwszeństwo przed numerami okienek maszyn (sklep został scalony pierwszy i ma więcej kodu od nich zależnego).

## Łowcy Okazów i hub (wątek Łowców)

Szczegóły: `docs/night-shift-lowcy-hub.md` (noc) i `docs/night-shift-lowcy-hub-2.md` (rano), balans broni: `docs/lowcy-balans-broni.md`.

- Zrobione: PR 200 (księga bez ucinania, skiny na podium po wylogowaniu, powrót do kupionej broni), PR 204 (teksty huba,
  menu Łowców przy starszej broni, tabela balansu broni), PR 208 (Przeklęty Las w menu Graj), PR 214 (profil z kartami
  wszystkich gier i przyciskiem Zamknij). Drugi przegląd kompasu i maszyn bez błędów.
- Sprawdzone w kodzie, w grze nie: kompas PR 191, W/A/S/D PR 193, maszyny PR 195, jeden rząd 5 działek z przejściem do
  kolejnego tunelu (od Codexa), front działki w kolorach stylu, skrzynie, sprzątanie po wyjściu z gry.
- Do decyzji Fiqa: krótsze przerwy drogich broni, ceny broni po Rewolwerze ×3 zamiast ×10, perk odrodzeń „Rusznikarz”,
  ozdobne zaklęcia w opisie broni, nazwa Strzelby burzy, ukrycie „Serwerów graczy”.
- Zostaje: Legendy i Las nie zapisują liczby rozegranych gier, więc w menu nie da się ich ocenić.

## Legendy (wątek Legend)

Szczegóły: `docs/night-shift-legendy.md`.

- PR 203: animacje przeciwników bez nowych encji (pojawianie, chód i bieg, zamach i wypad wg roli, odskok z błyskiem,
  chwianie, śmierć wg krainy), głosy, doskok skrytobójcy, szerszy czar zaklinacza, żywe gniazda, elita z gwiazdką,
  sprzątanie poprzedniej grupy. PR 207: szaman nie leczy gniazd, promień leczenia, iskry skarbnika, błysk bossa.
  PR 211: lont i dym zapalnika, widoczny lot strzały, czar spadający słupem iskier, jeden okrzyk na wejście do sali.
  PR 215: ostatni wróg w sali dogrywa śmierć, fanfara po oczyszczeniu sali.
- Sprawdzone: build lokalny i na GitHubie, 12 testów `PuppetTest`, przegląd styku lochów i walki bez błędów krytycznych.
  W grze niesprawdzone.
- Do decyzji Fiqa: kierunek „do przodu” modeli (gdyby był odwrotny: 2 znaki w `Pack.Unit.matrix`), głośność okrzyków,
  czy robić ruchome kończyny (szkielet na gałęzi `claude/project-thread-7pu4oi`, 6 modeli na przeciwnika).

## Wyniki testów

| Kiedy | Co | Wynik |
|---|---|---|
| 20.12 3:33 | build PR 198 (GitHub) | zielony |
| 20.12 3:33 | `./gradlew build` lokalnie | zielony |
| 20.12 3:39 | wgranie `codex/lowy-tunele-test` (`4516228`) na serwer testowy | udane: 11 pluginów włączonych, brak wyjątków, paczka zasobów wgrana, start w 52 s |
| 20.12 8:28 | `./gradlew build` lokalnie po scaleniu PR 199 i garderoby (`d976ac3`) | zielony |
| 20.12 8:30 | testy modułów po poprawkach audytu: core (31 testów), kosmetyki (35), minigry i las | zielone |
| 20.12 8:33 | `./gradlew build` lokalnie po audycie, PR 201, 202, 200 (`c5c21b6`) | zielony |
| 20.12 8:36 | wgranie nr 1 (`c5c21b6`) na serwer testowy | udane: 11 pluginów włączonych, brak wyjątków, paczka wgrana, start w 58 s |
| 20.12 8:41 | `./gradlew build` lokalnie po PR 203–209 (`d3a1ac0`), paczka `--zip-only` | zielony, paczka się składa |
| 20.12 8:46 | wgranie nr 2 (`d3a1ac0`) na serwer testowy | udane: 11 pluginów włączonych, brak wyjątków, paczka wgrana, start w 57 s |
| 20.12 8:50 | `./gradlew build` lokalnie po PR 211–216 i poprawkach Lasu, minigier, rang i znajomych (`057f3e0`); paczka: 7456 plików, brak brakujących odwołań i zdublowanych znaków | zielony |
| 20.12 8:53 | wgranie nr 3 (`057f3e0`) na serwer testowy | udane: 11 pluginów włączonych, brak wyjątków, paczka wgrana, świat Lasu wczytany przy starcie, start w 57 s |
| 20.12 8:57 | `./gradlew build` lokalnie po porannych poprawkach (`95eef39`) | zielony |
| 20.12 9:00 | wgranie nr 4 (`95eef39`, ostatnie tej nocy) na serwer testowy | udane: 11 pluginów włączonych, brak wyjątków, paczka wgrana, start w 62 s |

## Pozostałe zadania

- Sprawdzenie w grze wszystkiego z tej nocy (nic nie było jeszcze testowane w grze).
- Decyzje Fiqa z `docs/night-shift-audit.md`, `docs/night-shift-smecz.md` i sekcji wątków.
- Punkty audytu „do zrobienia” (P2–P3).

## Smecz! (wątek Smecza)

Audyt, lista zmian i wyniki testów Smecza są w `docs/night-shift-smecz.md`.

- PR 1 (stabilność): błąd ticka po wyjściu gracza w trakcie szczupaka, izolacja błędów między meczami, wyjście w czasie
  powtórki, wyjście zagrywającego w trakcie wymiany, zagrywka zza linii końcowej.
- Część 2 (zasady uderzeń): pierwsze odbicie = lob, słabe odbicie z boku i zza pleców, PERFECT za szczyt skoku,
  własny wygląd i dźwięk każdego odbicia, oznaczenie miejsca upadku piłki przy punkcie.
- Część 3 (animacje i koniec meczu): dźwięk i finał w każdej animacji, 4 nowe zwycięstwa, nowa kategoria 10 animacji
  wyjścia, podsumowanie meczu na tablicy nad siatką, „Zagraj ponownie” w lobby. Ceny nowych animacji do decyzji Fiqa.
- PR 201: wynik meczu zostaje, gdy ktoś wyjdzie po ostatnim punkcie; kolega nie nadpisze smeczu ani zagrywki; trening
  sam kończy się po 3 min bez gry albo gdy kolejka czeka na boisko; ranking.txt bez nadpisu po nieudanym odczycie
  (+ .bak); wyjście z meczu = dwa PPM w 3 s; /smecz, bot, trening tylko z huba lub w Smecz!; poprawka Particle.FLASH
  bez koloru (każdy smecz przerywałby mecz).
- PR 205: powtórki najwyżej co 4. punkt (koniec seta zawsze), podpis paska powtórki (zagranie, km/h, nick), walkower
  rankingowy przed 5. punktem bez punktów dla zwycięzcy (wychodzący traci), sprzątanie meczu przed wysyłką do huba
  przy wyłączaniu.
- Sprawdzone: pełny build zielony po każdym PR; przegląd części 2 i 3 pod błędy, których kompilator nie łapie
  (cząsteczki z danymi wg paper-api 26.3, klucze dźwięków, ikony, sloty kosmetyków), poza FLASH OK. W grze niesprawdzone.
- Do decyzji Fiqa: ceny nowych animacji (zwycięstwa 150–250, wyjścia 80–150 mcoinów); tempo lobu (`Shots.LOB_TICKS` 38);
  granie piłki tuż za siatką po stronie rywala (audyt pkt 9); ekonomia (pkt 6, 8, 18: walkower bez nagrody, +2 mcoiny
  bez limitu, przegrana z botem płaci jak wygrana); piorun „Błyskawicy” słychać w całym świecie smecz (pkt 17, poprawka
  zmieni wygląd kupionego efektu); częstość powtórek (`Replay.POINTS_BETWEEN` 3).
- PR 206: podpowiedzi dla nowych graczy (chybione kliknięcie, długie czekanie w kolejce).
- PR 209: napis i dźwięk przy piłce setowej i meczowej, dopisek na pasku meczu (logika w `MatchRules` z testami).
- PR 213: ostrzeżenie w ostatnich 3 s zegara strony (tyknięcie, odliczanie na pasku akcji, żółty pasek), jaśniejszy
  napis po końcu czasu.
