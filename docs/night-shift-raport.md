# Nocna zmiana 20.12 – raport dla Fiqa

Stan na 20.12.2026, ok. 9:10 (czas polski). Gałąź testowa: `claude/ultimate-server-polish`. Do `main` nic nie poszło,
na produkcję nic, dane graczy nietknięte, ceny bez zmian.

## W skrócie

- Wszystko z nocy jest scalone w jedną wersję testową i wgrane na serwer testowy (ostatnie wgranie: 9:00, wersja `95eef39`).
  Serwer wstaje bez błędów, wszystkie 11 pluginów się włącza, paczka zasobów wgrana.
- Nikt jeszcze tego nie sprawdzał w grze. Sprawdzone są: kompilacja, testy automatyczne, przeglądy kodu i start serwera.
- Przerwa: od ok. 3:50 do 8:12 wszystkie wątki stały na limicie użycia. Praca szła 2:40–3:50 i 8:12–10:00.
- Najważniejsze do zrobienia przez Ciebie: zagrać po kolei w Legendy, Smecz, Łowców i sklep (lista niżej) i podjąć
  decyzje z sekcji „Decyzje dla Ciebie”.

## Co nowego na serwerze testowym

### Legendy (PR 203, 207, 211, 215)

- Przeciwnicy żyją: wyrastają z podłogi, chodzą i biegają z kołysaniem, robią zamach przed ciosem, odskakują
  z czerwonym błyskiem po trafieniu, chwieją się po zamrożeniu, a każda kraina ma swoją śmierć.
- Głosy przeciwników (okrzyk na widok drużyny i przed ciosem, odgłos śmierci), dźwięk trafienia zależny od broni.
- Skrytobójca doskakuje z boku, zaklinacz rzuca szerszy czar, elita jest większa i ma gwiazdkę.
- Czytelniejsze ataki: lont i dym zapalnika, widoczny lot strzały, czar spadający słupem iskier, promień leczenia
  szamana (już nie leczy gniazd w sali elity), złote iskry skarbnika, błysk bossa przy trafieniu.
- Ostatni wróg w sali dogrywa śmierć do końca, oczyszczona sala ma krótką fanfarę.

### Smecz! (PR 199, 201, 202, 205, 206, 209, 213)

- Stabilność: wyjście gracza w trakcie meczu, powtórki czy zagrywki nie psuje już meczu; błąd jednego meczu nie
  zatrzymuje innych; wynik zostaje, gdy ktoś wyjdzie po ostatnim punkcie; ranking nie nadpisze się po błędzie odczytu.
- Odczucie gry: pierwsze odbicie to lob, słabe odbicie z boku, PERFECT za szczyt skoku, każde odbicie ma swój wygląd
  i dźwięk, widać miejsce upadku piłki.
- Prezentacja: animacje zwycięstwa z dźwiękiem i finałem, nowa kategoria 10 animacji wyjścia, podsumowanie meczu
  nad siatką, „Zagraj ponownie”, napis PIŁKA SETOWA / MECZOWA, ostrzeżenie przed końcem czasu na stronie,
  rzadsze powtórki (najwyżej co 4. punkt), podpowiedzi dla nowych graczy.
- Porządek: wyjście z meczu wymaga dwóch kliknięć w 3 s, trening sam się kończy, /smecz działa tylko z huba.

### Łowcy Okazów i hub (PR 200, 204, 208, 214, 216)

- Księga okazów: figurki nie są już ucięte. Podium TOP 3 pokazuje prawdziwy skin także po wylogowaniu.
- Do wcześniej kupionej broni można wrócić bez płacenia drugi raz.
- Hub: powitanie nowego gracza, Przeklęty Las w menu Graj, profil z kartami wszystkich gier i przyciskiem Zamknij.

### Sklep mcoin i garderoba

- 10 kolekcji (40 rzeczy: buty, rękawice, peleryny, skrzydła), zakup całej kolekcji za 899, animowane peleryny.
- Poprawki z przeglądu: szybki podwójny klik nie kupuje już bez potwierdzenia, mniej ruchu sieciowego przy pelerynach
  i ozdobach (ważne przy pełnym hubie), po kupieniu przymierzanej rzeczy przymierzanie się kończy, drugi klik po
  zakupie nie zdejmuje od razu kupionej rzeczy.

### Konto gracza, mcoiny, minigry, Przeklęty Las (przegląd i poprawki)

- Konto: gracz, który wraca po crashu gry, nie traci już do 5 minut postępu. Mcoiny zapisują się od razu po zmianie.
  Mcoiny z zamówienia nie giną, gdy konto się nie wczyta. Wolne pobieranie paczki nie wyrzuca już z serwera.
  Nieudany zapis rang i znajomych jest ponawiany, a nicki graczy, którzy wyszli, nie zaśmiecają już tablicy rang.
  Jaśniejszy komunikat, gdy konto się nie wczyta.
- Minigry: /spawn w trakcie meczu nie więzi gracza na arenie, kolejka nie wyrywa z innej gry, widz nie ucieka z areny,
  spadnięcie w czasie odliczania wraca na własne miejsce startowe.
- Las: świat wczytuje się przy starcie serwera (pierwsze /las nie przycina serwera). Las i Legendy liczą rozegrane
  gry, więc można je ocenić w menu. Gdy ktoś opuści mecz minigry przez /spawn, inni to widzą.

## Co sprawdzone

- Pełny build (kompilacja bez ostrzeżeń, wszystkie testy, formatowanie) zielony po każdym scaleniu, lokalnie i na GitHubie.
- Nowe testy automatyczne m.in.: animacje przeciwników Legend (12), zasady Smecza (piłka setowa, zegar strony,
  wyjście z meczu), potwierdzenie zakupu w sklepie, zapis konta przy zmianie mcoinów.
- Cztery wgrania na serwer testowy (8:36, 8:46, 8:53, 9:00): za każdym razem 11 pluginów włączonych, brak błędów
  w konsoli, start ok. 1 min.
- Przegląd kodu: konto i mcoiny, znajomi, rangi, Tab, logowanie między serwerami, sklep i garderoba, minigry, Las,
  Smecz (18 punktów), Legendy (styk lochów i walki), Łowcy (kompas, maszyny, sprzątanie).

## Decyzje dla Ciebie

Pieniądze i zasady (nic z tego nie zmieniałem):

1. **Przeklęty Las sprzedaje przewagę za mcoiny**: Leśniczy (250), Kieszenie (120), Szybkie zbiory (160) nie dają się
   zdobyć grą. To niezgodne z zasadą „przewaga musi dać się zdobyć grą”. Zostawić, dodać do zdobycia grą, czy usunąć?
2. **Kolekcje w sklepie**: kto ma już 3 części kupione osobno, dostaje czwartą przez „Kup całą” za 0 mcoin. Kto ma
   pelerynę i skrzydła, płaci za buty i rękawice 99 zamiast 350. Tak ma zostać?
3. **Smecz, nagrody**: +2 mcoiny za wygraną bez dziennego limitu (da się nabijać drugim kontem); przegrana z botem
   płaci tyle co wygrana; walkower bez nagrody.
4. **Ceny nowych animacji Smecza**: zwycięstwa 150–250, wyjścia 80–150 mcoinów. Zatwierdzić albo podać inne.
5. **Mcoiny kupione przez gracza offline**: czekają tylko w pamięci serwera i po restarcie przepadają (zostaje wpis
   w logu). Najlepiej, żeby panel uznawał zamówienie za wydane dopiero po dostarczeniu. Robimy?
6. **Łowcy, balans broni**: krótsze przerwy drogich broni, ceny po Rewolwerze ×3 zamiast ×10, perk „Rusznikarz”
   (taniej bronie za punkty odrodzeń). Szczegóły: `docs/lowcy-balans-broni.md`.
7. **Minigry**: gracz, który wyjdzie z serwera w trakcie meczu, czasem dostaje nagrodę za ostatnie miejsce, czasem nie.
   Dawać zawsze czy nigdy?

Wygląd i gra:

8. **Legendy**: czy robić ruchome kończyny przeciwników (dużo lepszy efekt, 6 modeli na przeciwnika zamiast 1;
   szkielet już jest). Głośność okrzyków. Jeśli przeciwnicy pochylają się do tyłu przy biegu, to drobna poprawka.
9. **Smecz**: tempo lobu, granie piłki tuż za siatką po stronie rywala, piorun „Błyskawicy” słychać na całym świecie
   Smecza, częstość powtórek.
10. **Łowcy**: nazwa „Strzelba burzy” (strzela jedną kulą), ozdobne zaklęcia w opisie broni, ukrycie „Serwerów graczy”
    w hubie do czasu menu serwerów.
11. **Sklep**: cząsteczki aur widać z 512 kratek (ładnie z daleka, ale dużo ruchu przy pełnym hubie); przymierzanie
    bez przerwy pozwala nosić rzecz bez kupowania co 15 s.

## Do sprawdzenia w grze (po kolei)

1. Legendy: wejście, pierwsza wyprawa, czy przeciwnicy chodzą, atakują i giną ładnie, okrzyki, sala elity, boss.
2. Smecz: mecz z botem i z kolegą, lob, smecz, PERFECT, piłka setowa, koniec czasu na stronie, animacja zwycięstwa,
   „Zagraj ponownie”, wyjście z meczu (dwa kliknięcia).
3. Łowcy: księga okazów (całe figurki), podium, powrót do starej broni u Rusznikarza, kompas, maszyny, W/A/S/D.
4. Sklep: kolekcje, „Kup całą”, przymierzanie, podwójny klik przy kupowaniu, peleryny i skrzydła u innych graczy.
5. Hub: nowe konto (powitanie), menu Graj z Przeklętym Lasem, profil z kartami gier.
6. Minigry: /spawn w trakcie meczu, /graj z wnętrza Łowców (ma odmówić).

## Co zostało (bez pilności)

- Z przeglądu: ok. 25 drobniejszych punktów „do zrobienia” (lista w `docs/night-shift-audit.md`), m.in. areny
  i drzewa w Lesie po awarii serwera, osobna grafika okna „Kup całą”, czapki ucięte o 1–2 piksele w slocie hełmu.
- Legendy: ruchome kończyny (szkic PR 218, nie scalony, czeka na decyzję 8), nowe archetypy, pozostałe 49 lochów w nowym układzie mapy.
- Przeniesienie koszulek i rękawic Smecza do ogólnego sklepu (zaplanowane w wątku garderoby).

## Gdzie szczegóły

- Ten raport do czytania w przeglądarce: https://claude.ai/artifact/8XuLipCoKERP748nAhbJw1

- `docs/night-shift-progress.md` – przebieg nocy, scalenia, wyniki testów.
- `docs/night-shift-audit.md` – przegląd modułów wspólnych (P0–P3).
- `docs/night-shift-legendy.md`, `docs/night-shift-smecz.md`, `docs/night-shift-lowcy-hub.md`,
  `docs/night-shift-lowcy-hub-2.md`, `docs/lowcy-balans-broni.md` – szczegóły trybów.
