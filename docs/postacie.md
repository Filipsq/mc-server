# Postacie sprzedawców

Zamiast zwykłych wieśniaków w grach stoją nasze rzeźbione postacie. Każda pracuje przy czymś swoim (kowal wali w kowadło, drwal rąbie drewno, bankier podrzuca monetę), a gdy gracz podejdzie na 8 kratek, odwraca do niego głowę. Kliknięcie działa tak samo jak wcześniej na wieśniaku.

| Gra | Postacie (`resourcepack/npc`) |
| --- | --- |
| Legendy | przy jajkach `kowal` i `druid`; stanowiska: `bronie`, `opiekunka`, `kronikarz`, `kupiec`, `trener`, `herold`, `zegarmistrz`, `kustosz`, `mistrz_gildii`, `straznik_prob` |
| Łowcy | `rusznikarz`, `optyk`, `platnerz`, `hodowca`, `bankier`, `paser` (typek w kapturze, sprzedaje klasy) |
| Las | `kupiec`, `drwal`, `budowniczy`, `straznik` |
| Smecz! | `sprzedawca` |
| Jak złowić Lewiatana | własne: `rybak` (skupuje ryby: podrzuca jedną z ręki do ręki, obok waga i skrzynka z lodem), `wedkarz` (sprzedaje wędki: wygina jedną, a z koszyka wygląda ryba), `pirat` (tratwa) i `karczmarz` (tawerna w osadzie, na ladzie wysokości jednej kratki stoi jego garnek). Pozostali to postacie z gier: Szkutnik = `las/budowniczy`, Kronikarz = `legendy/kronikarz`, Gospodarz osady = `lowcy/hodowca` |
| Hub | własna: `rybak` (na pomoście łowiska). Pozostałe to postacie z gier: Łowczy = `lowcy/rusznikarz`, Trenerka = `smecz/sprzedawca`, Strażnik Legend = `legendy/straznik_prob`, Herold = `legendy/herold`, Kupiec = `legendy/kupiec`, Zegarmistrz = `legendy/zegarmistrz` |

Zbrojmistrz w Legendach ma własny, starszy kod (`Armourer`).

## Jak to działa

- **Wygląd i ruch** powstają w `resourcepack/npc` (Python): `python3 -m npc.build [nazwa …]` w katalogu `resourcepack` zapisuje modele do paczki i rozpiskę ruchu do `core/src/main/resources/postacie/<gra>/<nazwa>.txt`. Tych plików nie poprawia się ręcznie.
- **Plugin `core`** (`FigureStage`) stawia postać z części (`ItemDisplay`) i mówi każdej, dokąd ma się przesunąć i w ile ticków; ruch pomiędzy rysuje gra gracza. Postać pojawia się, gdy ktoś jest bliżej niż 72 kratki, a rusza się, gdy ktoś jest bliżej niż 28. Iskry i ciche dźwięki (`FigureEffects`) słychać z 9 kratek.
- **Gra** woła `Figures` z `core-api` i sama stawia pole do klikania (`Interaction`):

```java
Figures figures = getServer().getServicesManager().load(Figures.class);
Optional<Figures.Figure> figure = figures.place(
        "lowcy/bankier", new Figures.Place(world.getUID(), x, y, z, yaw), Figures.Style.of(1.5f));
// na koniec: figure.get().remove()
```

`place` zwraca pusty wynik, gdy serwer nie wymaga paczki zasobów. Wtedy gra stawia zwykłego wieśniaka, żeby sklep dalej działał.

## Imię nad postacią

Imię stawia gra, zawsze trochę wyżej niż `figure.get().top()`. To najwyższe miejsce, do którego postać sięga w całym swoim ruchu (kapelusz, młot, podrzucona piłka), w kratkach od jej stóp. Liczy je generator i zapisuje w linii `figura` w rozpisce ruchu, a `FigurePlanTest` pilnuje, żeby zgadzało się z modelem.

Nie wpisuj tej wysokości ręcznie: po następnej zmianie wyglądu albo ruchu imię znowu weszłoby postaci w głowę. W hubie napisy wiszą jeszcze o ponad kratkę bliżej gracza i obracają się tylko na boki, żeby nie zasłaniała ich wędka ani piłka (`Scene.Host.signs`).

## Postacie, które grają scenę

Postać z wpisem `once=True` (w rozpisce słowo `raz`) nie powtarza ruchu w kółko: stoi w pierwszej pozie, gra raz od początku do końca i zostaje w ostatniej. Tak działają `legendy/wedrowiec`, `legendy/goblinek` i `legendy/cien` ze scenki o bossie krainy ([legendy.md](legendy.md), „Opowieść wędrowca”).

```java
Optional<Figures.Actor> actor = figures.act("legendy/cien", place, Figures.Style.of(1.5f).shadowless(), widzowie);
actor.get().play();         // zaczyna grać
actor.get().grow(2f, 5);    // w 5 ticków urośnie dwa razy
actor.get().remove();
```

`widzowie` to lista graczy, którzy ją widzą (inni nie widzą jej wcale, można ją zmieniać w trakcie). Taka postać nie patrzy na graczy.

## Nowa postać

1. Dodaj funkcję w `resourcepack/npc/<gra>.py` (wzór: `drwal`) i wpis w `FIGURES` na dole pliku.
2. `python3 -m npc.build <gra>/<nazwa>`. Test `FigurePlanTest` sprawdza, czy każda część ma model, a `PackModelsTest`, czy gra go przeczyta.
3. Postaw ją przez `Figures.place`, dodaj imię nad `top()` i pole do klikania.
