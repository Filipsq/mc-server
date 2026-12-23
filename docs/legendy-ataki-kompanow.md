# Legendy: ataki kompanów

Fiq, 23.12.2026: „myślę, że można je zmienić adekwatnie do postaci i jego charakteru i też dodać więcej wariantów zależnych
od upgrade'u” oraz „tak jak robiłeś bronie”. Każdy ze 180 kompanów (165 z jajek krain, dziesiątka Ultimate i pięć par z legend) ma więc własny
atak, który pasuje do niego i do jego charakteru, a każdy z sześciu poziomów ulepszenia (▲1 do ▲6, w kodzie `stars` 0 do 5) dodaje do tego ataku coś nowego.

- ▲1 pełny, czytelny atak podstawowy, 1 do 2 ciosów, cały do 30 ticków (20 ticków = 1 s).
- ▲2 akcent: ślad, iskry, znak przed ciosem.
- ▲3 drugi etap: nowy ruch ciała i nowy cios albo pocisk.
- ▲4 mocniejsze uderzenie: ziemia, słup światła, odłamki.
- ▲5 finał z własnym, dużym kształtem postaci.
- ▲6 ostateczna wersja finału, którą pamięta się z gry.

Suma obrażeń ataku się nie zmienia: ciosy dzielą ją między siebie według `weight`, a poziom dokłada 4 %. Atak to więcej
widowiska, nie więcej siły.

## Pliki

| Co | Gdzie |
|---|---|
| Ataki | `legendy/src/main/resources/pomocnicy/ataki/<grupa>.yml`, klucz = numer kompana |
| Grupy | `klasyka` 0–14, potem po 15: `knieja, wydmy, zima, glebiny, grzyby, bazalt, jadeit, geoda, pioruny, kres`, na końcu `ultimate` 165–174 i `pary` 175–179 |
| Własne kształty grupy | `resourcepack/legendy_companion_attacks_<grupa>.py`, nazwy zaczynają się od `<grupa>_` |
| Kształty wspólne wszystkich | `resourcepack/legendy_companion_attacks_wspolne.py` (`wspolne_`) |
| Pędzle do rysowania | `resourcepack/legendy_attack_kit.py` |
| Nagrania | `resourcepack/legendy_attack_sfx_kompan.py`, w grze `legendy.atak.kompan.<nazwa>` |
| Wzrost kompanów | `legendy/src/main/resources/pomocnicy/wzrost.txt` (pisze go `legendy_companion_sizes.py`) |
| Czytanie danych i zegar | pakiet `act` (`ActBook`, `Act`, `Track`, `Shot`, `Size`), czysta Java z testami |
| Ruch ciała w grze | `CompanionPose` (szkielet zwykłych), `Limbs` (prawdziwe kości postaci Ultimate), `CompanionAttack` (jeden atak na zegarze walki) |

Wzór do naśladowania: wpisy 0, 10, 11 i 12 w `klasyka.yml` i ich kształty w `legendy_companion_attacks_klasyka.py`.

## Wpis kompana

Jeden wpis to jeden zegar w tickach, liczony od kliknięcia. **Każdy element każdej listy może mieć `od: n` (jest od poziomu
n) i `do: n` (jest do poziomu n)**; z tego powstaje sześć ataków. Nie używaj kluczy `on`, `off`, `yes`, `no` (YAML zamienia
je na prawda/fałsz). Komentarze w środku wpisu z wcięciem.

```yaml
15: # Wilk z porożem
  name: Zew Stada                      # do 26 znaków, inna niż u wszystkich
  look: {1: skacze i kłapie szczękami, 3: dwa wilki z liści gryzą razem z nim, 5: wyje i odpycha wrogów, 6: na zew przybiega cała wataha}
  color: 0x6FBF4A                      # główny kolor (tint: main)
  second: 0xD9C27A                     # drugi kolor (tint: second)
  radius: 2.2                          # w ilu blokach wokół celu cios rani; 1.4 do 3; co poziom +3 %; liczy się do balansu
  hits: [{t: 12, weight: 3}, {t: 22, weight: 2, od: 3}, {t: 26, weight: 2, od: 3, next: true}, {t: 44, weight: 4, od: 5}]
  end: {1: 25, 3: 40, 5: 58}           # kiedy znowu stoi przy graczu; bez tego: ostatni cios + 10
  pivot: 0.5                           # wokół jakiej wysokości obraca się ciało (0 = stopy); dla ludzi 0.12 do 0.15
  body: [...]
  shots: [...]
  fx: [...]
  struck: [...]
  sounds: [...]
  basic: [...]
```

- `look`: krótko, od czasownika, po polsku, do 62 znaków na poziom. Gracz widzi to w menu kompana.
- `hits`: `next: true` = cios przechodzi na innego wroga, jeśli jakiś stoi w pobliżu (6 bloków). Pierwszy cios najpóźniej w
  16. ticku, cały atak na ▲6 do 70–76 ticków, najwyżej 8 ciosów.

### `body`: ruch ciała

Lista kluczy `{t, ease, kanały}`. Kanał idzie od klucza do klucza i zostaje tam, gdzie go zostawił ostatni; przez ostatnie 8
ticków wszystko samo wraca do spoczynku. `ease` opisuje dojście do tego klucza: `smooth` (domyślnie), `out` (szybki start),
`in` (przyspiesza, dobre na sam cios), `back` (przestrzeli i wróci), `linear`, `heave`, `swing`, `snap` (nagle).

| Kanał | Co robi |
|---|---|
| `way` | 0 = u siebie, 1 = tuż przed wrogiem. Kto na ▲1 dochodzi dalej niż do 0.5, ten szarżuje i ma zasięg 16 bloków, inni 20; ulepszenia tylko go wydłużają |
| `fwd`, `side`, `up` | dodatkowo do przodu, w prawo, w górę, w jednostkach U |
| `yaw`, `lean`, `roll` | obrót w prawo, dziobem w dół, przechył w prawo, w stopniach; 720 = dwa obroty i dobrze się kończy |
| `size`, `tall` | wielkość; sama wysokość (0.8 = kuca i robi się szerszy, 1.15 = wyciąga się) |
| `shake` | drżenie 0–1 |
| `run`, `flap`, `wag` | nogi biegną, skrzydła biją, ogon macha (0–1). Nogi biegną też same, gdy ciało jedzie po ziemi |
| `arm`, `arm2`, `arms` | ręka z bronią (lewa, patrząc od tyłu), druga, obie: 0 wisi, 90 do przodu, 180 nad głową |
| `open` | rozkłada ręce na boki (a kilka ogonów w wachlarz) |
| `wings`, `legs` | skrzydła w górę; nogi przednie i tylne od siebie (u ludzi kopniak) |
| `tuck` | 0–1 chowa głowę, nogi i ogon (skorupa, kulka) |
| `head`, `turn`, `tail`, `curl` | głowa w dół, głowa w prawo, ogon w prawo, ogon w górę (skorpion) |
| `jaw`, `knee` | tylko Ultimate: otwarcie paszczy; zgięcie kolan i łokci, w stopniach |
| `pace` | tylko Ultimate: jak szybko płyną części, które ruszają się same (macki, płomienie, planety); 1 = zwykle |
| `left`, `middle`, `right` | tylko Ultimate z trzema głowami: ile z ruchu `head`, `turn` i `jaw` robi ta głowa; 1 = całość, 0 = nic |
| `load` | tylko Ultimate: jak duże jest to, co postać niesie (kości `load*`: góra nad głową Waligóry, dąb Wyrwidęba); 0 = właśnie to rzuciła, 1 = ma to znowu |

U = 0.55 + 0.6 · wzrost w blokach, więc małe ▲1 rzuca się na mniej, a duże ▲6 na więcej. Kompan sam skręca do wroga i sam idzie
za nim, gdy wróg się rusza. Jeśli po ciosie zostaje przy wrogu (`way` 1 i brak klucza z `way: 0`), wróci do gracza jednym
susem. Wartości, które nie wróciły do spoczynku w kluczu na samym `end`, to błąd.

#### Dwoje w jednym ataku: `one` i `two`

Para z legendy to jeden kompan z jednym szkieletem, w którym kość ma przed nazwą `1:` albo `2:` (czyja jest), a bez przedrostka jest wspólna. Obok
`body` jej wpis może mieć listy `one` i `two` z tymi samymi kluczami `{t, ease, kanały}`:

- `body` prowadzi całą parę: `way`, `tall`, `shake`, `run` i `pace` są tylko tu (w `one` i `two` to błąd).
- `one` i `two` ruszają kończynami tej jednej postaci, a `fwd`, `side`, `up`, `yaw`, `lean`, `roll` i `size` całą nią, od jej pierwszej kości: może
  wyskoczyć z gniazda, zaszarżować albo obrócić się, a druga stoi.
- Każda kość słucha dokładnie jednej listy. Gdy wpis ma `one` i `two`, kości z przedrostkiem nie robią tego, co każe `body`, więc głowę Licha rusza
  tylko `two`.
- Gdy jedno niesie drugie (Leszy z Lichem, Kogut z Twardowskim, jaskinia ze smokiem), kości niosącego są wspólne: pisze się tylko `body` i `two`.
- Kość `lid*` otwiera się w górę od `jaw`, tak jak `jaw*` w dół (kamienna paszcza jaskini).

Dobry cios ma trzy części: zamach w przeciwną stronę (2–4 ticki), szybki ruch z `ease: in` (2–3 ticki) i odprowadzenie (3–4
ticki). Gotowe ruchy do przerobienia (każda postać rusza się po swojemu, więc zmieniaj je):

```yaml
# skok i kłapnięcie (cztery nogi)
- {t: 4, fwd: -0.25, lean: 12, tall: 0.86, head: -12, curl: 14}
- {t: 9, way: 0.9, up: 0.6, lean: -16, tall: 1.06, legs: 42, head: -20}
- {t: 12, way: 1, up: 0, fwd: 0.15, lean: 18, head: 24, legs: 0, ease: in}
- {t: 16, fwd: -0.3, lean: 0, head: 0}
# szarża, która przebiega przez wroga
- {t: 5, fwd: -0.5, lean: 10, head: 16, run: 0.7, shake: 0.3}
- {t: 12, way: 1, fwd: 0.6, lean: 6, head: 24, run: 1, ease: in}
- {t: 16, fwd: 1.7, lean: -10, head: -18, ease: out}
# kulka albo skorupa (żółw, łuskowiec, pancernik): lean toczy, yaw kręci jak bączkiem
- {t: 3, tuck: 1, tall: 0.92}
- {t: 12, way: 1, tuck: 1, lean: 720, ease: in}
- {t: 17, tuck: 1, lean: 720, fwd: -0.5, up: 0.5, ease: out}
- {t: 21, tuck: 0, up: 0}
# nurkowanie ptaka
- {t: 4, up: 0.9, fwd: -0.3, lean: -34, wings: 40}
- {t: 7, up: 1.0, lean: 34, wings: 62, flap: 0.2, way: 0.12}
- {t: 12, way: 1, up: 0, lean: 26, wings: 14, flap: 0, ease: in}
- {t: 15, up: 0.8, fwd: 1.4, lean: -22, wings: -10, flap: 1, ease: out}
# skok galaretki
- {t: 3, tall: 0.6}
- {t: 8, way: 0.8, up: 1.3, tall: 1.35, ease: out}
- {t: 12, way: 1, up: 0, tall: 0.5, ease: in}
- {t: 15, tall: 1.2}
- {t: 18, tall: 1}
# cięcie z rozbiegu (człowiek, pivot 0.13)
- {t: 4, way: 0.25, arm: 160, arm2: -24, yaw: 26, lean: -8}
- {t: 9, way: 0.95, arm: 172, yaw: 36, lean: 6}
- {t: 12, way: 1, arm: 22, yaw: -40, lean: 18, ease: in}
- {t: 16, arm: 8, yaw: -30, lean: 10}
# dwa proste (mnich)
- {t: 8, way: 0.9, arm2: 60, arm: -20, yaw: 20}
- {t: 10, way: 1, arm: 92, arm2: 10, yaw: -26, lean: 8, ease: in}
- {t: 14, arm: 20, arm2: 94, yaw: 26, ease: in}
# czar: unosi laskę i wskazuje wroga
- {t: 5, way: 0.3, arm: 168, arm2: 26, lean: -10, up: 0.15}
- {t: 10, arm: 176, up: 0.25}
- {t: 13, arm: 74, lean: 12, up: 0, ease: in}
# strzał z łuku albo kuszy
- {t: 5, way: 0.35, arms: 90, yaw: -14, lean: -4}
- {t: 9, arms: 92, arm2: 76}
- {t: 11, arms: 104, fwd: -0.25, lean: -14, ease: out}
# uderzenie w ziemię (golem, tytan)
- {t: 9, way: 1, arms: 172, lean: -16, tall: 1.12, up: 0.4}
- {t: 12, arms: 42, lean: 36, tall: 0.8, up: 0, ease: in}
```

### `outcomes` i `gdy`: atak, który za każdym razem jest inny

Umiejętność Rechota losuje jeden z czterech wywarów, a Arlekin zmienia maski po kolei. `outcomes: 4` mówi, ile jest wersji (liczone od 0, tak jak losuje
je walka w `Battle`), a każdy element każdej listy może mieć `gdy: 1` (jest tylko w drugiej wersji) albo `gdy: [0, 2]`. `color` i `second` mogą być
listą, po jednym kolorze na wersję. Sprawdzanie i podgląd przechodzą przez wszystkie wersje.

### `fx`: co widać

Warstwy takie jak u broni; wszystkie klucze (`model, tint, pos, rot, start, life, scale, spin, travel, rise, ease, fade, lod,
ring, tumble, swing, pivot, flap, hop, rough, heading, face, around, repeat, particle…`) opisuje nagłówek `walka/efekty.yml`.
Tu nie ma `beat`: `start` to tick ataku. `scale` to liczba, `[od, do]` (liczby albo `[x, y, z]`) albo stałe `[x, y, z]`.

| `at` | Gdzie | Jedność skali i przesunięć |
|---|---|---|
| `self` | na kompanie, leci razem z nim (domyślnie) | 1 = wzrost kompana |
| `home` | miejsce, w którym stał | 1 = wzrost kompana |
| `steps`, `trail` | zostaje za nim na ziemi / w powietrzu, co `every` ticków | 1 = wzrost kompana |
| `target` | ziemia pod wrogiem | 1 = promień ciosu, wysokości w blokach |
| `sky` | wysoko nad wrogiem | jak wyżej |
| `path` | na pocisku | 1 = U |
| `trace`, `wake` | zostaje za pociskiem na ziemi / w powietrzu, co `every` | 1 = U |
| `line`, `cord` | ciągła linia za pociskiem / lina od kompana do pocisku, `every: 1` | 1 = U |
| `beam` | promień od kompana (`pos`) do wroga (`aim`) | grubość w U, długość sama |

- `sized: false` = wszystko w blokach.
- `hit: n` przy `target` i `sky`: warstwa należy do ciosu n (liczone od 0), czyli stanie tam, gdzie jest wróg tego ciosu. Numer
  liczy się wśród ciosów danego poziomu. Bez `hit` warstwa bierze cios według zegara.
- `nth: n` przy warstwach pocisków: który strzał z `shots` je niesie (od 1, liczone na danym poziomie). Bez tego niosą je wszystkie.
- `beam`: obrazek rozciąga się na całą drogę, więc wzór powtarzaj przez `ring: [3, 0]` (trzy kawałki dzielą się długością).
- `model: ground` to kawałek prawdziwej podłogi. Broń kompana jest po jego lewej stronie, czyli `pos` ma tam ujemne x.

### `shots`: co leci

`{t, end, from: body|sky|ground|target, to: target|body, pos, aim, arc, curve, swirl: [promień, obroty], ease, repeat: {times, t,
end, pos, aim, curve, arc}}`. Domyślnie leci od kompana (pół wzrostu) w środek wroga. `from: sky` zaczyna 9 bloków nad wrogiem,
`ground` 1,6 bloku pod ziemią. `aim` w promieniach ciosu od ziemi pod wrogiem, `~` = środek wroga. `arc` łuk w górę, `curve` łuk w
prawo, w blokach. `to: body` = wraca do kompana (bumerang). Strzał należy do ciosu, przy którym kończy lot.

### `struck`, `basic`, `sounds`

- `struck`: znak na każdym trafionym wrogu przy każdym ciosie; `at: origin` pierś (nie `target`), `at: target` ziemia pod nim. 2–3 warstwy,
  krótkie (3–10 ticków).
- `basic`: wygląd małych strzałów, które kompan sam oddaje przez całą walkę: `at: path` (4 ticki lotu, można dodać `wake`) i `at:
  origin` (co widać, gdy trafi). Drobne, 2–4 warstwy, ale w stylu postaci.
- `sounds`: `{play, t, volume, pitch 0.5–2, at: target}`. Każdy cios musi mieć dźwięk w granicach 3 ticków, a do tego głos albo ruch
  postaci na początku. `play` to `<broń>.<nazwa>` albo `kompan.<nazwa>` (lista niżej). Ten sam dźwięk w innym `pitch` brzmi jak inny:
  małe postacie 1.2–1.5, olbrzymy 0.6–0.8. 4 do 9 dźwięków na ▲6, głośność 0.5–1.

## Czego nauczył wzór

1. **Cały pokaz dzieje się przy wrogu.** W walce chodzący kompani krążą 3–6 bloków od gracza, a lecący wiszą za jego
   ramieniem, więc gracz często nie widzi kompana, tylko wroga. Ten, kto czaruje z miejsca, niech wyjdzie krok (`way` 0.3–0.45).
2. Klient pokazuje obrazki 1–2 ticki później, więc to, co ma być na ciosie, zaczyna się w ticku ciosu −1 albo −2.
3. Rzeczy z nieba startują tylko 4–6 bloków nad wrogiem (największe 8), lecą 7–9 ticków, `ease: linear`. Wyżej i z `ease: in` nikt ich
   nie zobaczy.
4. Duży kształt musi stać co najmniej 6–8 ticków, inaczej znika, zanim oko go nazwie. Najpierw ruch (rośnie, wyskakuje, `ease:
   back` albo `heave`), potem krótki bezruch, potem gaśnie.
5. Obrazek z postacią (wilk, łapa, twarz, drzewo) ma mieć **obrys, jasne i ciemne miejsca i wyraźną sylwetkę**, jak dobra grafika w
   stylu Minecrafta. Kolorowa plama z poświatą nie wystarczy.
6. Prawdziwa bryła (`box`) wygląda lepiej niż obrazek wszędzie tam, gdzie rzecz jest twarda: kamień, muszla, kryształ, młot, dzwon.
7. Płaskie rzeczy leżące na ziemi: `pos` y 0.04–0.12, każda na innej wysokości, żeby nie migały.
8. Zwierzę albo duch, który przebiega przez wrogów, niech biegnie **w poprzek** (`travel` z `heading: 90` albo `-90`, `face: upright`):
   wtedy gracz i jego przyjaciele widzą go z boku, a nie od ogona. Rysunek patrzy w prawo, więc biegnie w prawo.
9. Każda postać ma inny pomysł. Jeśli dwa ataki w grupie dałoby się pomylić na zdjęciu, jeden trzeba zmienić.
10. Dwie, trzy duże rzeczy na ▲6 są lepsze niż dziesięć małych. Obrazek, który stoi tuż przed wrogami dłużej niż pół sekundy, ma być pusty w środku,
    cienki, wysoko nad nimi albo leżeć na ziemi, żeby było widać walkę.
11. Kompan, który staje między graczem a wrogiem, zasłaniałby wroga, więc gra sama odsuwa go na bok, na którym i tak chodzi (`CompanionOrbit.aside`):
    tym dalej, im jest szerszy i bliżej oczu gracza; przy samym wrogu, za plecami i wysoko w górze wcale. `side` jest więc tylko do samego ruchu.

## Pułapki

- Kanał ciała, którego klucz nie wymienia, nie odpoczywa, tylko jedzie już do swojego następnego klucza (postać „ślizga się”). Zatrzymaj go kluczem z tą
  samą wartością tuż przed ruchem.
- Środek bryły z `box` jest w połowie jej wysokości, więc na ziemi stoi dopiero z `pos` y równym połowie wysokości razy skala. Obrazki ze `standing` stoją na
  swoim punkcie, chyba że mają inne `foot`.
- Bryła, która ma być biała (śnieg), potrzebuje `glow=True`: gra ściemnia ścianki od spodu i z boku, więc toczący się śnieg byłby szary.
- Przód bryły to −z: zwierzę, strzała i pięść, które lecą na wroga, muszą tam patrzeć (albo dostają `rot: [180, 0, 0]`).
- `arm` i `arms` w jednym kluczu to błąd. `hit` nie działa na `self`, a `nth` wskazuje tylko jeden strzał.
- `at: line` potrzebuje `sized: false`. `at: beam` potrzebuje skali z równej 1, bo z rozciąga się na całą drogę. `flap` potrzebuje `life` co najmniej 4, a na
  pocisku (`path`) uderzenia co 6 ticków.
- `fade` nie dłuższe niż `life`, a `life` co najmniej 1 na każdym poziomie (inaczej „Bad layer timing”).
- Kiedy warstwa kończy się w tym samym ticku, w którym zaczyna się następna z tym samym kształtem, przez tick widać obie. Jeśli pierwsza szybko się rusza, zacznij drugą tick
  później.
- Gdy lecąca albo spadająca rzecz (`path`, `travel`) po trafieniu ma zostać, na przykład olbrzym, pieczęć albo księżyc, warstwa tej stojącej zaczyna się tick po
  końcu lecącej. Tę lecącą klient pokazuje z opóźnieniem, więc zaczęte razem widać dwa olbrzymy obok siebie.
- Nazwy kształtów nie mogą być takie jak kroki gaśnięcia: gdy jest `gwiazda`, to `gwiazda_1` do `gwiazda_3` są już zajęte.
- Skala dokładnie 0 psuje obrót modelu w grze. Najmniejsza to 0.001.
- `spin` razem z `face` i `around` obraca każdy obrazek osobno, a nie cały krąg. `roll` i `swing` przy `face: true` kręcą w drugą stronę.

### Światło i obracane obrazki

Gra oświetla model według kierunku jego ścianek. Obrazki zbudowane przez `facing` są jasne, dopóki nie obróci się ich o około 58°, więc przy kręceniu i rozlatywaniu się iskier
połowa byłaby ciemna. Dlatego obrazki z `face: true`, które się przechylają, mają w paczce jeszcze trzy modele (`obrot1_`, `obrot2_`, `obrot3_`) z rysunkiem obróconym o ćwierć, pół i
trzy czwarte obrotu, a gra sama wybiera najjaśniejszy (klasa `Turned`). Listę takich kształtów (`walka/obroty.txt`) i modele pisze polecenie

    cd resourcepack && python3 legendy_companion_attacks.py turned

**Uruchom je po każdej zmianie ataków albo kształtów**, po zbudowaniu kształtów. `crossed` ciemnieje na stromej drodze; na promienie i rzeczy spadające z nieba są jasne odmiany
(`beamed()` w `geoda`, `falling()` i `level()` w `pioruny`).

### Błysk nie chowa się we wrogu

Duży wróg i boss zasłoniliby błysk, który jest w środku ich ciała. Każdy obrazek z `face: true` przy celu i w `struck`, którego miejsce wypada w ciele wroga, gra sama wysuwa przed to
ciało, w stronę oczu gracza, i zmniejsza tak, żeby wyglądał na tyle samo (`VfxStage.front`). Nie trzeba więc zgadywać `pos` z dla największego wroga. Nie dotyczy to `face: upright` i
`around: true`.

## Granice

- Najsłabsza jakość pokazuje najwyżej 16 modeli kompana, najwyższa 66. Główne kształty zostaw bez `lod` (razem do 26 naraz), a pył,
  odłamki i drugie pierścienie oznacz `lod: medium` albo `high` (razem do 44 naraz). `ring: [8, …]` to osiem modeli.
- Cząsteczki to drobny akcent: `count` do 12, najwyżej jedna–dwie warstwy. Dozwolone tylko te bez danych (np. CLOUD, CRIT, END_ROD, SNOWFLAKE,
  CHERRY_LEAVES, SPORE_BLOSSOM_AIR, WAX_ON, ELECTRIC_SPARK, FLAME, SMALL_FLAME, LAVA, SPLASH, BUBBLE_POP, SCULK_SOUL, HEART, NOTE) oraz `element`.
- Obrazki: boki to wielokrotność 16. 64×64 na zwykłe, 96 na finały, 128 tylko na jeden–dwa największe w grupie. Grupa razem do 1,1 mln
  pikseli (obrazek zajmuje ok. 2,5 swojej powierzchni przez cztery kroki gaśnięcia, a klatki animacji mnożą to dalej).
- Bez znaków religijnych i bez sześcioramiennych gwiazd; twarze tylko zabawne albo baśniowe.

## Kształty, które już są

- **Wspólne, białe, barwią się przez `tint`** (`main`, `second`, `core`): `wspolne_pazury, _cios, _pylki, _kula, _dlon, _nuta, _serce, _siec_p,
  _lapa_p` (dawaj im `face: true`), `_plusk, _pnacze, _lejek` (stoją na ziemi, `face: upright`), `_szczeki` (zęby; `rot` z przechyłem 180 to dolna
  szczęka), `_grzbiet` (grzbiet fali), `_siec, _lapa` (płasko na ziemi), `_glos` (lecące łuki głosu), `_pchniecie, _kropla, _kolec, _pioro, _strzala,
  _ped` (wzdłuż lotu), `_ciecie` (smuga klingi), `_kamyk` (kamień 3D). Do tego stare białe: `ring, shock, vortex, circle, arc, crescent, flare, glow,
  rift, star, lines, burst, leaf, petal, mote, gem, cloud, bolt, beam, streak, pillar, orb, spiral, crystal, shard`.
- **Kolorowe z broni** (`tint: none`): `tytan_` ziemia, `feniks_` ogień, `wiatr_` wiatr, `bestia_` pazury, `cien_` cień, `neon_` elektronika, `woda_` woda,
  `lod_` lód, `swiatlo_` słońce, `atrament_` papier i tusz, `piorun_` pioruny, `gwiazda_` gwiazdy, `sakura_` płatki, `kosa_` widma, `pryzmat_` tęcza,
  `smok_` smok, `rubin_` czerwony kryształ, `czas_` zegary, `gala_` kosmos, `stw_` rośliny i stworzenie. Prawdziwe nazwy = pliki w
  `resourcepack/pack/assets/mchosting/items/legendy/fx/`. Bierz z nich akcenty; to, co ma być znakiem postaci, narysuj sam.

## Rysowanie własnych kształtów

`legendy_companion_attacks_<grupa>.py` wystawia `PICTURES = {nazwa: (funkcja, klatki, ticki na klatkę)}` i `models()` = `{nazwa: (tekstury, elementy)}`
albo `(tekstury, elementy, display)`. Pędzle i bryły są w `legendy_attack_kit.py` (każdy ma opis): obrazki `grid, plane, soft, paint, over, tone, bands,
noise, fbm, blur, swept, crescent, ribbon, bolt, pen, star, puff, glint, cracks, flame, recolored, resized, drawn, halo`; modele `facing` (z `face: true`), `standing` i `shining`
z `UPRIGHT` (z `face: upright`), `flat` (na ziemi), `gliding` z `GLIDING`, `strip, alongside, crossed, swath, tilted, mirrored` oraz `box` i `swatches` (bryły).
**Postacie, zwierzęta, twarze i przedmioty rysuj przez `drawn(rozmiar, części, …)`**: podajesz kolorowe kształty (wielokąt, `"soft"` =
zaokrąglony, linia o grubości, elipsa), a funkcja sama daje światło z góry, cień i ciemny obrys, więc wszystko wygląda jak z jednej gry.
`mirror=True` rysuje obie połowy (twarz od przodu), `glow=(kolor,)` to świecące miejsca. `halo(obrazek, kolor, …)` dodaje poświatę, a
`recolored(drawn(…), rampa)` robi z tej samej postaci ducha ze światła.

```python
def knieja_wilk():
    return drawn(96, [
        (HORN, [(-.05, -.42), (-.18, -.7), (-.42, -.86)], (.09, .03)),                       # linia od grubej do cienkiej
        (DARK, [(-.9, .95), (-.72, .1), (-.3, -.38), (.2, -.45), (.4, .2), (.2, .95)], "soft"),   # szyja
        (FUR, [(-.6, .35), (-.4, -.3), (.05, -.46), (.42, -.26), (.92, .02), (.94, .2), (.5, .26), (-.1, .62)], "soft"),
        (TOOTH, [(.8, .2), (.86, .2), (.83, .36)]),                                          # wielokąt
        ((30, 30, 30), (.92, .04, .07, .06)),                                                # elipsa: x, y, rx, ry
        (EYE, [(.3, -.14), (.46, -.1), (.34, -.04)])], glow=(EYE,))
```

To, czego można dotknąć, da się też wyrzeźbić z klocków tak jak samych kompanów (`v2/sculpt.py`), także wyjmując kawałek gotowej postaci: góra z rąk
Waligóry, Licho, łeb smoka. Wzór: funkcje na początku `legendy_companion_attacks_pary.py` i `sculpted()`, które robi z nich kształt grupy.

## Dźwięki

Własne nagrania kompanów, `kompan.<nazwa>` (po 1–1,5 s):

- zwierzęta: wilk_klapniecie, wilk_wycie, pies_warkot, lis_skowyt, kot_syk, lew_ryk, niedzwiedz_ryk, kon_rzenie, kopyta, sowa_huk, kruk_krakanie,
  orzel_krzyk, zuraw_klekot, nietoperz_pisk, skrzydla, skrzydla_male, smok_ryk, smok_kichniecie, waz_syk, zaba_kum, zaba_jezyk, foka_ryk,
  wieloryb_spiew, wydra_pisk, kogut_pianie, owca_beczenie, owad_bzyk, owad_roj, zadlo, szczypce, pajak_syk, siec, pancerz_toczenie, pancerz_uderzenie
- stworki, golemy, ludzie: sluz_skok, sluz_plask, maluch_radosc, maluch_zlosc, golem_krok, golem_ryk, maszyna_start, maszyna_tlok, krzyk_wojownika,
  krzyk_wojowniczki, smiech_mnicha, spiew_syreny, szept, chichot_wiedzmy, starzec_zaklecie, gniew_wladcy
- żywioły i rzeczy: liscie, pnacza, drewno_trzask, drzewo_pada, piasek_podmuch, piasek_zapada, snieg_podmuch, sniezka, kra_peka, babelki, babel_peka,
  gejzer, muszla, zarodniki_puf, grzyb_boing, mikstura, lawa_chlup, erupcja, para_syk, kowadlo, bambus, gong, dzwon, dzwoneczki, wachlarz, luk_strzal,
  kusza_strzal, lancuch, krysztal_dzwiek, krysztal_peka, grad, iskra, grzmot_krotki, beben, portal, grawitacja, laser, kosmos_szum, swist, skok, cios_piesc, ciecie

Nagrania broni, `<broń>.<nazwa>`:

- arcanum (kryształ i czary): barwa, helisa, kolumna, krag, krysztal, luk, pekniecie, promien, rozprysk, spirala, trafienie, wybuch, wyrok,
  zamkniecie, zapadka
- astra (gwiazdy, łuk): akord, linia, naciag, napiecie, nuta, orbita, otwarcie, promien, spadek, strzal, trafienie, ulewa, wybuch
- chronos (zegar): ciecie, cios, cykniecie, echo, pekniecie, przewiniecie, sekunda, skok, stop, strefa, trafienie, uderzenie, uwolnienie,
  wyjscie
- crimson (krew i kryształ): ciernie, fala, final, hak, krople, krysztal, krysztaly, krzyz, ostrze, pchniecie, rana, serce, trafienie, wir,
  wysysanie
- draven (smok): fala, glowa, klapniecie, ladowanie, ogon, paszcza, rozbicie, rozlam, ryk, skrzydla, spadek, trafienie, wzlot, zagarniecie,
  zianie
- eternum (dzwon, stworzenie): akord, brama, dwa, dzwon, fala, gasnie, korzen, rozdarcie, sad, ton, trafienie
- feral (bestia, pazury): fala, furia_start, klapniecie, lapa, mlot, pazury, ryk, szarza, trafienie, wdech, werbel, zamach
- grimor (księga, karty): kartka, karty, lancuchy, odcisk, otwarcie, piec, pieczec, przebudzenie, ptak, rozsyp, runa, stempel, szepty,
  trafienie, trojkat, wbita, zatrzask
- hanami (płatki, wstęgi): akord, burza, ciecie, drzewo, dzwonek, krag, kwiat, ostatnie, paki, platki, powiew, rzeka, trafienie, wstega,
  zrywa
- hyora (lód): bryla, ciecie, fala, kolec, krzyz, lustro, pekniecie, przeciecie, rozpad, szron, trafienie, wiatr
- ignar (ogień): ciecie, doskok, fala_ognia, iskra, kwiat, lot, miecz_w_dol, skrzydla, spadek, trafienie, wbicie, wybuch, wybuch_maly, wzlot
- kazen (wiatr, ostrza): ciecie, doskok, opada, ostrza, ostrze, smiglo, tornado, trafienie, trzask, wiertlo, wzbicie
- nebula (kosmos): dziura, galaktyka, gasnie, kometa, krater, nowa, ogon, pas, planeta, skrzydla, stuk, trafienie, zaplon
- nereus (woda): bable, chlust, fala, gejzer, huk, odplyw, powrot, przyplyw, rzut, strumienie, trafienie, wieloryb, wir
- noctis (kosa, duchy): ciecie, dusza, lapie, oko, powrot, rozdarcie, rzut, szczeki, szczelina, szepty, trafienie, wdech, wysysanie,
  zatrzask, zawrot, zniwa
- raigen (piorun): blysk, doskok, galaz, grzmot, iskra, niebo, rozped, skok, trafienie, uderzenie, ulewa, wyrzut, wzywa, zbiera
- solaris (słońce, włócznia): chor, dwa, dzwonek, krag, pchniecie, promien, rozblysk, rozped, rzut, slonce, spadek, trafienie, uderzenie,
  wachlarz, wbicie
- terron (ziemia, młot): fala, glaz, gruz, kly, kolos, kolos_w_dol, odbicie, trafienie, trzask, trzesienie, trzesienie_final,
  trzesienie_start, uderzenie, unos, wyrwanie, zamach, zamiatanie
- umbra (cień): ciecie, echo, klon, mrok, nozyce, rozdarcie, serce, taniec, trafienie, uklucie, wylot, zamkniecie, zapad
- vortex (elektronika, rakiety): beben, emp, luska, namiar, pikanie, ping, przeladowanie, rakieta, rozkladanie, start, strzal, trafienie,
  wybuch

## Sprawdzanie

`ActRules` (w testach) pilnuje tego wszystkiego: każdy kompan ma atak, każdy poziom coś dodaje, pierwszy cios do 16. ticku, przy każdym ciosie coś
widać i słychać, kształty są w paczce i umieją gasnąć, limity modeli. Test `CompanionActsTest` sprawdza nim wszystkich 180, a `PackModelsTest` pilnuje, żeby gra umiała wczytać
każdy model.

## Scenki, gdy pomocnik stoi

Plik `legendy/src/main/resources/pomocnicy/gesty.yml` (`act/GestureBook`) ma trzy części:

- `gesty`: scenka ma nazwę, długość w tickach (`end`) i klucze ciała (`body`) takie same jak w atakach. Ostatnie 8 ticków to zawsze powrót do stania.
- `klasy`: scenki dla 15 klas z regionów (numer pomocnika % 15).
- `postacie`: osobne scenki pierwszych piętnastu pomocników i postaci Ultimate.

Kanały, których używają tylko scenki:

| Kanał | Co robi |
|---|---|
| `sit` | 0–1: siada na tylnych łapach, a dwunożny na ziemi |
| `tilt` | stopnie: przechyla głowę w prawo |
| `cross`, `cross2` | stopnie: ręka z bronią i druga ręka skręcają do środka |
| `bow` | stopnie: tułów pochyla się od bioder, nogi stoją |

Większość ludzi ma przedramiona ustawione do przodu: `arm: 0` to dłoń przed sobą, 90 uniesiona w górę, a `open` nic u nich nie zmienia.

`puffs` to cząsteczki (`magic`, `smoke`, `sparks`, `snow`, `drops`, `embers`, `light`, `leaves`) od `t` do `end`, w miejscu podanym w wysokościach pomocnika. `sounds` to ciche dźwięki gry. Pełną składnię opisuje komentarz na górze pliku.
