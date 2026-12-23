# Legendy: przeciwnicy i ataki bossów (przebudowa 2026-12, sekcja 12)

## Rodziny przeciwników

Każdy przeciwnik to model `legendy/foe<10 × kraina + rola>`. Zwykle jest to stworzenie krainy (goblin, mumia, yeti...)
z wyposażeniem roli (tarcza, łuk, laska...). Część ról ma teraz własne stworzenie, z własną sylwetką i własnym atakiem.
Nazwa nad głową i w bestiariuszu to nazwa rodziny; pozostali dalej nazywają się jak rola.

| Model | Kraina • rola | Rodzina | Atak (zamach → cios) |
|---|---|---|---|
| foe0 | Zielona Dolina • Tarczownik | Gobliński wojownik (okrągła tarcza z V, tasak) | uderzenie tarczą |
| foe1 | Zielona Dolina • Łucznik | Leśny łucznik (zielony kaptur, peleryna) | naciąga łuk i strzela |
| foe2 | Zielona Dolina • Szaman | Szaman leśny (druid z porożem i żywą laską) | czar laską, leczenie z uniesioną laską |
| foe3 | Zielona Dolina • Skrytobójca | Gobliński zwiadowca | przyczajenie i pchnięcie sztyletami |
| foe9 | Zielona Dolina • Gwardzista | Kamienny strażnik (omszały golem) | obie pięści nad głową → uderzenie w ziemię |
| foe10 | Złote Wydmy • Tarczownik | Tarczownik faraona (szakal, chopesz, złota tarcza) | uderzenie tarczą |
| foe12, foe17 | Złote Wydmy • Szaman / Zaklinacz | Mag i Kapłan słońca (mumia ze słońcem nad dłonią) | czar |
| foe13 | Złote Wydmy • Skrytobójca | Pustynny skorpion | szczypce w górę, ogon napięty → żądło nad głową |
| foe18 | Złote Wydmy • Tropiciel | Włócznik faraona | odciągnięcie włóczni → pchnięcie |
| foe19 | Złote Wydmy • Gwardzista | Strażnik faraona (glewia) | szerokie cięcie |
| foe28 | Kraina Lodu • Tropiciel | Lodowy wilk | przysiad → skok z łapami do przodu |
| foe39 | Koralowa Rafa • Gwardzista | Koralowy krab (jedna wielka szczypa) | szczypce szeroko → zaciśnięcie |
| foe49 | Grzybowy Las • Gwardzista | Grzybowy olbrzym | uderzenie pięściami w ziemię |
| foe52, foe57 | Kuźnia Magmy • Szaman / Zaklinacz | Ognisty żywiołak / zaklinacz (bez nóg, unosi się) | czar |
| foe55 | Kuźnia Magmy • Berserker | Magmowy brutal | uderzenie pięściami w ziemię |
| foe69 | Bambusowy Gaj • Gwardzista | Bambusowy strażnik (panda z bambusową laską) | szerokie cięcie |
| foe70, foe79 | Kryształowe Groty • Tarczownik / Gwardzista | Kryształowy rycerz / gwardzista | tarcza / glewia |
| foe78 | Kryształowe Groty • Tropiciel | Kryształowy wilk | skok |
| foe88 | Wyspy Burz • Tropiciel | Burzowy gryf | skok |
| foe90, foe99 | Astralne Ruiny • Tarczownik / Gwardzista | Strażnik i Halabardnik otchłani | tarcza / halabarda |
| foe93 | Astralne Ruiny • Skrytobójca | Widmowy wojownik (dwa sierpy) | sierpy szeroko → skrzyżowanie przed sobą |

Wilki i gryf chodzą na czterech łapach (przekątnymi parami, w biegu galopem), skorpion i krab przebierają rzędami nóg.
Każdy przeciwnik ma nadal 6 modeli (tułów, głowa, 2 ręce, 2 nogi): u zwierząt ręce to przednie łapy, u skorpiona głowa
to ogon z żądłem. Żywiołaki i upiory nie mają nóg (5 modeli).

## Animacje i trafienie

- Stany: pojawienie się, spoczynek, chód, bieg, zauważenie (podskok; duzi ryczą, wilki wyją), zamach, cios, powrót,
  trafienie, ogłuszenie, specjalny ruch (szaman leczy z uniesioną laską, skrytobójca i skorpion doskakują), śmierć
  (każda rodzina inaczej: skorpion przewraca się na grzbiet, wilk pada na bok, żywiołak rozbłyska i gaśnie).
- Obrażenia wchodzą w tej samej klatce, w której przeciwnik pokazuje cios. Cios dochodzi do pozy w 2 tiki (0,1 s), a nie
  w całą klatkę, więc trafienie i ruch wypadają razem. Wypad w zwarciu sięga tam, gdzie stał gracz przy zamachu.
- Przeciwnicy i pomocnicy obracają się płynnie (najkrótszą drogą, także przez ±180°). W zamachu przeciwnik obraca się
  ku miejscu ciosu. Pomocnik w walce patrzy na przeciwnika, którego atakuje, a przy strzale obraca się do niego od razu;
  poza walką patrzy tam, gdzie właściciel.

## Ataki bossów: trzy fazy (`Tempo`)

1. Ostrzeżenie: czerwone pola na podłodze, zamach bossa, dźwięk na początku i jasny dzwonek pół sekundy przed ciosem.
   Trwa 1,25–2,5 s (atak popisowy najdłużej). Napisów na środku ekranu nie ma.
2. Cios: w tej samej klatce sprawdzane jest trafienie, wybuchają efekty i dźwięk.
3. Odpoczynek: boss pochyla się, opuszcza głowę i sapie (dźwięk i obłoczki) przez 0,75–1 s. To chwila na kontrę: gdy cała drużyna
   uniknęła ciosu, boss przez 2 s świeci na złoto i obrywa ×1,5.

Obrażenia i odstępy między atakami są takie same jak wcześniej (`Tempo` tylko je nazywa).

## Czerwone pola: gdzie i kiedy uderzy

Jeden język dla wszystkich przeciwników i krain (decyzja Fiqa z 23.12: zamiast napisów „uciekaj”, „zrób unik”):

- Blada czerwień z jasną krawędzią to ziemia, w którą trafi cios. Od bossa rozchodzi się jaskrawa czerwień: kiedy dojdzie
  do końca, zostaje pół sekundy. W ostatniej ćwierci sekundy całe pole błyska na kremowo.
- Zwykły przeciwnik rysuje koło, w którym rośnie czerwony krążek. Pełne koło = cios. Koło ma dokładnie zasięg ciosu.
- W sali ognia tak samo wypełnia się pas, który zaraz zapłonie.
- Kto stoi w czerwonym polu bossa, słyszy tykanie, coraz wyższe.
- Trafiony jest ten, kto przy ciosie stoi na czerwonym polu, i nikt inny: gra sprawdza te same prostokąty, które rysuje
  (`DangerShape.covers`). Pola różnią się od wzoru ataku (`Hazard`) najwyżej o ćwierć bloku na krawędzi, a przy
  najbardziej postrzępionych o pół.

Kod: `DangerShape` (kształt pocięty na prostokąty i fale, najwyżej 300 obiektów), `DangerMarks` (obiekty na podłodze i koła),
`resourcepack/legendy_danger.py` (obrazki).

## Pliki

- Modele: `resourcepack/legendy_creatures.py` (stworzenia krain i wyposażenie ról), `resourcepack/legendy_foes.py`
  (rodziny, tekstury z wzorem `f_*`). Generowanie tylko przeciwników:
  `cd resourcepack && python3 -c "import generator, legendy_creatures; legendy_creatures.foes(generator)"`.
  Generator zapisuje też stawy, budowę i wysokość każdego modelu w `legendy/src/main/resources/moby/rigi.txt`.
- Ruch: `Breed` (rodziny: chód, atak, okrzyk, śmierć), `Puppet` (stany i pozy), `Posture` (pozy → transformacje),
  `Facing` (obracanie), `Tempo` (rytm ataku bossa), `BossModel` (odpoczynek po ciosie).
- Podglądy bez gry: `python3 resourcepack/legendy_foes_preview.py sheet|parts plik.png` (arkusz wszystkich),
  `... film legendy/build/puppet-film.json folder` (klatki wszystkich animacji; plik zapisuje test `PuppetFilmTest`
  przy `./gradlew :legendy:test`, z tej samej matematyki, której używa gra).

## Do sprawdzenia w grze

- Czy przeciwnicy patrzą przodem do gracza (kierunek przyjęty jak dotąd: model obrócony o pół obrotu).
- Czy kończyny trzymają się tułowia przy chodzie i ciosie (na podglądach tak).
- Wielkość wilków, kraba i gryfa obok graczy; czytelność ataku skorpiona i kraba.
- Głośność sapania bossa i dzwonka ostrzeżenia.
