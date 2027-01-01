# Pełny reset wszystkich trybów

Fiq 29.12.2026: „31 stycznia robimy full reset na wszystkich trybach”. O rzeczach kupionych za mcoiny w samych trybach: „Zostają graczom”.

Reset robi serwer sam, w czasie startu, zanim jakikolwiek plugin przeczyta swoje zapisy. Rusza tylko wtedy, gdy ktoś o niego poprosi. Nie ma żadnego automatu ani daty, o której reset zrobiłby się sam. Przed 31 stycznia 2027 przez GitHuba działa tylko próba, a komenda w grze działa w każdy dzień.

## Co znika, a co zostaje

| Gdzie | Znika | Zostaje |
|---|---|---|
| Konto | poziom konta, monety huba, seria nagród dziennych, statystyki i rankingi minigier, rekordy parkouru | mcoiny (także te, które czekają na gracza), kosmetyki i co gracz ma na sobie, data pierwszego wejścia |
| Łowcy | monety, zasięg, bronie, zwierzęta, zagroda, ulepszenia, odrodzenia, księga | klasy, dodatki do strzału, stare ślady, klucze, dopalacze, wyniki konkursów o Premium |
| Legendy | kompani, kryształy, lochy, bronie, zbroje, rekordy, samouczek, gildie ze skarbcami | rzeczy od Alchemika kupione za mcoiny, tęczowe koniczyny, ustawienia |
| Smecz | ranking | koszulka i jej wygląd, a rękawice, ślady i animacje są w koncie |
| Jak złowić Lewiatana | wszystko: dzienniki, łodzie, domki, załogi, korona, wyścigi, a także podróże między wyspami kupione za muszelki | podróże między wyspami kupione za mcoiny, mapa morza |
| Przeklęty Las | postęp i tablice wyników | rzeczy ze sklepu za mcoiny, są w koncie |
| Hub i reszta | | rangi, znajomi, oceny gier, zapisane stroje, uwagi graczy, ustawienia huba, areny i trasy, hasła i skiny |

Trzy rzeczy, których nie da się rozdzielić:

- Zwierzę ulepszone w Kuźni blasku za mcoiny znika razem ze zwierzętami. W zapisie nie ma śladu, za co było ulepszone.
- Klucze i dopalacze w Łowcach oraz mikstury, jajka i koniczyny w Legendach można też znaleźć w grze. Zapis tego nie odróżnia, więc zostają wszystkie. Tylko mikstury i jajka od Alchemika zostają u tych, którzy choć raz zapłacili u niego mcoinami.
- Talizman w Legendach traci poziomy, o których wiadomo, że były za kryształy. Gra pamięta 20 ostatnich zakupów, starszych nie zabiera.

Świata, map i zwykłych zapisów Minecrafta (ekwipunek, osiągnięcia) reset nie rusza.

## Komenda w grze

Działa tylko dla rangi Właściciel (nie dla Admina, operatora ani konsoli) i tylko na tym serwerze, na którym się ją wpisze.

1. `/pelnyreset` niczego nie zmienia. Sprawdza zapisy i mówi, co zniknie, co zostanie i na co się zgadzasz. Gdy reset i tak by się nie udał, mówi dlaczego i nie daje kodu.
2. `/pelnyreset tak KOD` z kodem, który się pokazał, w ciągu 2 minut. Zły kod unieważnia pytanie.
3. Serwer odlicza 15 sekund. `/pelnyreset stop` jeszcze wszystko przerywa.
4. Serwer zapisuje wszystko, wyrzuca graczy i się wyłącza. Reset robi się przy następnym starcie. Jeśli serwer sam nie wstanie, włącz go w panelu, tego samego dnia: prośba z wczoraj już się nie liczy.
5. Po wejściu do gry Właściciel widzi na czacie, czy się udało.

`/pelnyreset cofnij` cofa ostatni reset (do 7 dni), też z kodem i odliczaniem.

Komenda nie czeka na 31 stycznia ani na zwycięzcę konkursu w Łowcach. Gdy konkurs trwa, mówi o tym przed kodem: monety wszystkich spadają do zera i wyścig zaczyna się od nowa. Pozostałych zabezpieczeń nie omija.

## Przez GitHuba

Ten sposób też działa, na przykład 31 stycznia: Actions → „Wgraj na serwer” → Run workflow, gałąź `claude/ultimate-server-polish`, pole „reset”, a w polu „serwer” ten, o który chodzi. Niczego to nie wgrywa, reset robią pluginy, które już są na tym serwerze. Serwer za każdym razem się restartuje.

Dopóki nie ma osobnej kopii do testów, `testowy` to ten serwer, na którym się gra. Gdy kopia już jest, `testowy` to kopia, a `gracze` to prawdziwy serwer.

1. **`proba`** w dowolny dzień. Niczego nie zmienia, liczy i wypisuje, co by zrobił. Puść ją parę dni wcześniej i jeszcze raz tego samego dnia, na tym serwerze, który ma być resetowany. Jeśli odpowie `ODMOWA`, wypisze co jest nie tak i jest czas to naprawić.
2. Jeśli jest już kopia do testów: odśwież ją w panelu, zrób 31 stycznia najpierw prawdziwy reset na niej i sprawdź go w grze. Dopiero potem rób resztę kroków na serwerze graczy.
3. W panelu zrób ręczną kopię serwera. To drugie zabezpieczenie, gdyby zepsuł się cały dysk.
4. Najlepiej, żeby nikt wtedy nie grał, bo restart wyrzuca graczy.
5. **`reset`**, a w polu „dzien” dzisiejsza data (`2027-01-31`). Bez niej nic się nie stanie.
6. Na końcu ma być `RESET-WYNIK: OK`. Wejdź do gry i sprawdź konto, na którym coś kupiono.

Gdy coś jest nie tak: **`cofnij`** z dzisiejszą datą, najdalej 7 dni po resecie. Wraca wszystko sprzed resetu, a to, co gracze zrobili po nim, znika. Mcoiny doładowane po resecie i rzeczy kupione za nie po resecie zostają, także klasy i dodatki w Łowcach, rzeczy od Alchemika i koniczyny w Legendach. Wyjątek to zwierzęta ulepszone w Kuźni blasku. Kto po resecie wydał mcoiny, które miał już wcześniej, dostaje je z powrotem i zakup też mu zostaje: lepiej oddać za dużo, niż komuś zabrać zapłacone. Najlepiej cofać od razu, zanim gracze zaczną grać od nowa.

## Zabezpieczenia

- Reset zmienia wszystko albo nic. Najpierw liczy zmiany w pamięci, potem robi kopię plików, które zmieni, i sprawdza ją, a dopiero na końcu zapisuje. Gdy coś się nie uda albo serwer padnie w połowie, wraca kopia (najpóźniej przy następnym starcie).
- Odmawia, gdy znajdzie plik albo klucz, którego nie zna, albo zapis, którego nie umie przeczytać.
- Przez GitHuba odmawia, dopóki w Łowcach nie ma zapisanego zwycięzcy konkursu do 15 stycznia (`plugins/MchostingLowy/zwyciezcy.txt`), bo wynik liczy się z monet, które reset zeruje.
- Prośba o reset albo cofnięcie działa tylko w dniu, który jest w niej wpisany, i tylko raz. Próbę można puścić zawsze.
- Kopie i raporty leżą w `plugins/MchostingCore/kopie-resetu/`. Kopia z końcówką `_nieudane` należy do resetu, którego nie było. Nie kasuj tam niczego, dopóki jest plik `w-toku.txt`. W konsoli nie ma nicków ani numerów kont, pełny raport jest tylko w tym folderze.

## Dla kodu

- Każdy plugin rejestruje w `onLoad` swój `ResetPlan` (`core-api`): reguły dla plików z jego folderu oraz dla kluczy na graczach i światach. Pierwsza pasująca reguła wygrywa. Gdy zapis trzyma coś kupionego za mcoiny, reguła ma też `Undo`, żeby cofnięcie nie zabrało zakupów po resecie.
- `MchostingCore` włącza się pierwszy i w `ResetStart` zbiera plany, a `FullReset` je wykonuje (`ResetSurvey` liczy reset, `ResetUndo` cofnięcie). Zapisy graczy (`world/players/data/*.dat` i `.dat_old`) i światów czyta i pisze `NbtFile`, bo Paper daje dostęp tylko do graczy, którzy są na serwerze.
- Nowy zapis w trybie = nowa reguła w planie. Nowy klucz w zapisie łowcy zatrzyma test `LowyResetTest`, a nowy plugin bez planu test `ResetPlanTest`.
- Prośba to plik `plugins/MchostingCore/reset.txt`: `co=proba`, `co=reset` albo `co=cofnij`, i `dzien=2027-01-31`. Komenda w grze (`ResetCommand`, kod w `ResetConsent`) dopisuje `zgoda=wlasciciel`, co omija `RESET_DAY` i to, co plan podał w `unlessOwnerAgrees`.
- Na próbnym serwerze (nigdy na tym dla graczy) `-Dmchosting.reset.dzis=2027-01-31` udaje dzień resetu.
- Następny pełny reset: zmień `ResetRequest.RESET_DAY` oraz konkurs w `LowyReset`.
