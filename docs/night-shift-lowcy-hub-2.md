# Nocna zmiana – Łowcy Okazów i hub, część 2

Ciąg dalszy wątku „Łowcy + hub” (20.12.2026, od 8:12 do 10:00 czasu polskiego). Część 1 i PR 200
(księga bez ucinania, skiny na podium, powrót do starej broni) opisuje `docs/night-shift-lowcy-hub.md`.
Wszystko idzie do `claude/ultimate-server-polish`; scala i wgrywa wątek integrujący.

## Zrobione

| Co | Gdzie | Jak sprawdzone |
|---|---|---|
| Powitanie nowego gracza mówi o tunelach przed nim i nazywa przedmioty jak na pasku (Graj, Profil, Znajomi, Sklep mcoin, zielony barwnik) | PR 204, `HubJoinListener` | `./gradlew :hub:build` zielony; w grze niesprawdzone |
| „Serwery graczy” nie odsyłają do nieistniejącej Alei serwerów | PR 204, `HubItemListener` | jw. |
| Opisy kompasu i profilu na pasku zgodne z tym, co otwierają | PR 204, `HubItems` | jw. |
| Menu gier: „Grają teraz: N”, „Znajomi w tej grze: N”, „(oceny: N)”, „ta gra była lepsza” | PR 204, `ModeMenu` | jw. |
| Łowcy: karta „Sklep z bronią” w menu głównym pokazuje „W ręce: …”, gdy gracz strzela starszą bronią | PR 216, `Menus` | `:lowy:build` zielony |
| Tabela balansu broni z rekomendacjami | `docs/lowcy-balans-broni.md` | liczby z kodu, czasy oznaczone jako szacunek |
| Przeklęty Las w menu *Graj* (był tylko tunel w hubie): nowy kafelek z obrazkiem (księżyc, świerki, ognisko), klik dołącza do gry | PR 204, `HubDestination`, `MenuGlyphs`, `generator.py` (kafelek na końcu `TILES`), `font/menu.json`, `tile_las.png` | `:hub:build` zielony; paczka składa się, w `menu.json` brak brakujących plików i zdublowanych znaków; obrazek obejrzany obok innych kafelków |
| Profil w hubie: karty wszystkich czterech gier (Łowcy, Smecz, Legendy, Przeklęty Las; klik = zagraj) i przycisk *Zamknij* w prawym dolnym rogu | PR 214, `ProfileMenu` | `:hub:build` zielony; okno profilu z paczki to zwykła siatka pól, więc nic nie zasłania grafiki |
| Poprawka po PR 200: menu główne Łowców, lista strat przy odrodzeniu i profil w hubie pokazują najlepszą broń, a nie starszą broń w ręce | PR 204, `Menus`, `LowyGameEntry` | `:lowy:build` zielony |

## Sprawdzone w kodzie, bez zmian

- **Jeden przedni rząd działek** (punkt 21.2 briefu): już jest od zmian Codexa z 15.12. `Layout.PLOT_COUNT = 5` działek
  w jednym rzędzie, `TunnelPool.next` wpuszcza do pierwszego tunelu z wolnym miejscem (`Layout.hasRoom`: mniej niż 5 graczy),
  a gdy wszystkie są pełne, otwiera kolejny tunel co 512 kratek. Postęp gracza jest w jego pliku, nie w działce, więc
  przejście do innego tunelu go nie rusza. W grze niesprawdzone przy więcej niż 5 graczach.
- **Front działki** (21.3): w kodzie już zmienia się razem ze stylem zagrody (`Pens.decorate`, styl z `PenStyle.forSlots`,
  czyli z liczby miejsc): podest przed zagrodą ma posadzkę i brzegi w kolorach stylu, boczne płotki i belka nad bramą też.
  Manekin przy tarczy zmienia materiał razem z tarczą (`TargetTier`). Stały zostaje tylko złoty blok, na którym się staje
  do treningu, bo to znak dla gracza. Jeśli Fiq miał na myśli inną „ramę”, trzeba to pokazać na zrzucie.
- **Kompas teleportacji (PR 191), drugi przegląd:** przed skokiem zdejmuje tryb celownika i trening, a w trakcie lotu
  kamery za strzałą nie skacze. **Maszyny (PR 195):** Mieszalnik i Kuźnia zapisują wynik, zanim zacznie się animacja,
  więc zamknięcie okna albo wyjście z serwera w jej trakcie nic nie zabiera.
- **Wyjście z gry w trakcie** (rozłączenie przy kamerze za strzałą, celowaniu, skrzyni): `HuntGame.end` zdejmuje kamerę,
  przywraca tryb przygody, cofa gracza na podest, zwalnia działkę i zapisuje gracza; pokaz skrzyni i koło mają własne
  sprzątanie przy wyjściu. Nie znalazłem tu błędu.
- **Skrzynie na placu** (21.5): trzy skrzynie stoją ok. 15 kratek od siebie (środki policzone z `PlazaArc`), każda ma
  4,2 kratki szerokości, więc na siebie nie nachodzą. Na co dzień skrzynie tylko unoszą się i opadają (nie obracają się).
  W animacji otwierania promienie, gwiazdki i nagroda kręcą się wokół własnej pionowej osi; sama skrzynia kiwa się
  na swojej podstawie (tak ma być, to „trzęsienie” przed otwarciem).
- **Tunel** (21.6): 16 krain po 84 kratki (`Layout.ZONE_DEPTH`), razem ok. 1,3 km. W każdej krainie 3–4 zwykłe gatunki
  i 1 gatunek z wydarzenia safari (`Species`), naraz 18 zwierząt na krainę (`Herd.PER_ZONE`). Każda kraina ma własny zestaw
  dekoracji (`TunnelDecor.style`: wzgórza, chatki, drzewa, skały, filary, grzyby, kolce lodu, igloo). Wymagany zasięg rośnie
  ok. ×2,6 na krainę, w krainach 6–10 ×3, a w 11–16 ×9; to wychodzi ok. 3–5 minut na krainę w pierwszym życiu (szacunek
  z `docs/lowcy-balans-broni.md`). Ryzyko nudy jest dopiero na końcu: za Krainą Endu nie ma nic nowego, a gracz zbiera
  tam godzinami na ostatnie bronie. Propozycja na później (P3): wydarzenie safari w Endzie co tydzień albo nowa kraina
  za Endem, razem z łagodniejszymi cenami broni.
- **Hub, pierwsze 30 sekund:** gracz pojawia się na wyspach (świat `wyspy`) i patrzy na południe: Smecz na wprost,
  Łowcy 36° w lewo, Legendy 36° w prawo, napisy na środku ekranu. Przeklęty Las jest 56° w prawo (tuż poza ekranem),
  prowadzi do niego ścieżka. Po wejściu i po zmianie świata gracz dostaje pasek, tryb przygody i wyłączone latanie;
  spadek poniżej y=60 wraca na spawn.

## Znalezione, niepoprawione

| Priorytet | Problem | Propozycja |
|---|---|---|
| P2 | Legend i Lasu nie da się ocenić w menu gier: te gry nie zapisują liczby rozegranych gier (`Stats.gamesPlayed`), więc Shift+klik zawsze mówi „Najpierw zagraj” | Przy wejściu do gry dopisać `recordStat(..., Stats.gamesPlayed(id), 1)` w module legendy i las (wątek Legend i integrator). |
| P2 | Bronie: kilka droższych strzela wolniej niż tańsze, a 9 z 11 zaklęć w opisie to tylko ozdoba | Szczegóły i liczby: `docs/lowcy-balans-broni.md`. |
| P3 | Świat Przeklętego Lasu tworzy się w głównym wątku przy pierwszym wejściu po restarcie (możliwe krótkie zacięcie) | Wczytać świat przy starcie pluginu (moduł las, integrator). |

## Do decyzji Fiqa

1. **Tempo broni bez zmiany cen:** krótsze przerwy Karabinu, Snajperki, Strzelby burzy, Działa i trójzębów, żeby droższa broń
   nigdy nie strzelała wolniej. Przyspiesza łowienie i zarobek późnych graczy, więc nie wprowadzone bez Twojej zgody.
2. **Ceny broni po Rewolwerze ×3 zamiast ×10:** znika „ściana” 5–6 godzin przed Snajperką (szacunek). Zmiana ekonomii.
3. **Perk odrodzeń „Rusznikarz” (taniej bronie za punkty odrodzeń, nie za mcoiny).**
4. **Ozdobne zaklęcia na broniach:** zostawić, podpisać „(wygląd)” albo pokazywać tylko działające.
5. **Strzelba burzy** strzela jedną kulą: inna nazwa albo 3 kule z rozrzutem.
6. **„Serwery graczy” na pasku huba:** na razie zostają z napisem „wkrótce”. Można je schować, dopóki nie będzie menu serwerów.

## Do sprawdzenia w grze

- Nowe konto: tytuł „Witaj!” z podpisem „Wejdź w tunel albo kliknij Graj” i 6 linijek powitania na czacie.
- Kompas i głowa na pasku: nowe opisy. Oko Endera: nowy komunikat.
- Menu *Graj*: „Grają teraz: N” przy otwartych grach; kafelek Przeklętego Lasu w zakładce Wszystkie, klik przenosi do lobby lasu.
- Łowcy z 6 graczami naraz: szósty trafia do drugiego tunelu, a jego postęp się zgadza.
