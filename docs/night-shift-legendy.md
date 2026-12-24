# Nocna zmiana 20.12 – Legendy

Wątek „Dopracować Legendy w nocnej zmianie (cd.)”, praca od 8:12 do 10:00 (czas polski). Poprzedni wątek Legend
stanął o 3:50 na limicie: zrobił przegląd styku lochów i broni (bez poważnych błędów) i zaczął szkielet modeli
z ruchomymi kończynami (opis niżej, w „Co dalej”).

## Zrobione

### PR 203 – przeciwnicy ożywają (scalony do `claude/ultimate-server-polish`)

- Przeciwnicy nie suną już po ziemi jak figurki. Każdy ruch ma swoją animację: pojawienie się (model wyrasta
  z podłogi), podskok na widok gracza, chód i bieg (kołysanie, podskok kroku, pochylenie zależne od prędkości,
  rytm kroków liczony z przebytej drogi), cofanie się (odchylenie do tyłu), zamach przed atakiem i wypad w chwili
  ciosu (inne dla każdej roli), odskok z czerwonym błyskiem po trafieniu, chwianie się przy zamrożeniu lub
  ogłuszeniu, śmierć inna dla każdej krainy (goblin pada na plecy, yeti na twarz, grzyb się przewraca, upiór
  rozciąga się i znika, zapalnik wybucha).
- Głosy: każda kraina ma okrzyk przy zauważeniu drużyny i przed ciosem oraz własny odgłos śmierci; w miejscu ciosu
  słychać, czym uderzono (ostrze, strzała, czar, wybuch).
- Skrytobójca okrąża gracza bokiem i doskakuje z 3–6 kratek. Zaklinacz rzuca czar na większe, fioletowe koło.
- Gniazda w sali elity obracają się, pulsują i drgają po trafieniu. Elitarna gwardia jest o 15% większa i ma
  gwiazdkę przed nazwą.
- Sprzątanie: przed postawieniem wrogów nowej sali gra usuwa poprzednią grupę razem z modelami, które jeszcze grają
  śmierć.
- Jak to działa: czysta klasa `Puppet` liczy pozę (stany IDLE, WALK, RUN, TARGET_ACQUIRED, ATTACK_WINDUP, ATTACK,
  ATTACK_RECOVERY, HURT, STUNNED, DEATH), `Pack.Unit` zamienia ją na transformację tego samego jednego modelu,
  a gra płynnie przechodzi między pozami. Zero dodatkowych encji.

### PR 207 – czytelniejsza walka

- Szaman nie leczy już gniazd w sali elity (wcześniej mógł je odnawiać o 20% życia co 4,5 s i przerwanie fal przez
  zniszczenie gniazd mogło się dłużyć bez końca). Leczenie widać: zielony promień, czar i dźwięk.
- Skarbnik sypie złotymi iskrami. Boss i mini boss błyskają na czerwono przy każdym trafieniu.
- Bohaterowie przy graczu przy każdym ataku na chwilę rosną i pochylają się w stronę celu.

### PR 211 – czytelniejsze ataki

- Zapalnik syczy jak lont i dymi z głowy aż do wybuchu. Strzałę Łucznika widać w locie, czar Szamana i Zaklinacza
  spada słupem iskier na krąg. Przy wejściu do sali krzyczy jeden przeciwnik, nie cała grupa naraz.

### PR 215 – ostatni cios w sali

- Ostatni pokonany przeciwnik w sali dogrywa śmierć do końca. Wcześniej gra po ostatnim ciosie od razu sprzątała
  salę i jego model znikał w pół animacji. Teraz żywi i rekwizyty znikają od razu jak dotąd, a polegli dogrywają
  śmierć w tle, także w czasie przejścia do następnej sali (koniec wyprawy dalej sprząta wszystko od razu).
- Oczyszczona sala lochu ma krótką fanfarę: dźwięk awansu i wybuch iskier nad środkiem sali, żeby było jasne,
  że droga dalej jest otwarta.

## Sprawdzone

- `./gradlew build` lokalnie zielony przed każdym commitem, build na GitHubie zielony (PR 203, 207, 211).
- 12 nowych testów `PuppetTest`: chód kołysze i podnosi model, bieg pochyla mocniej, cofanie odchyla, zamach rośnie
  aż do ciosu, każda rola ma inny zamach, każda kraina inną śmierć, spowolnienie nie wywołuje chwiania, a żaden
  obrót między klatkami nie sięga pół obrotu (gra obraca najkrótszą drogą).
- Przegląd styku lochów i walki: `Pack`, `Surge`, `Delve.muster`/`enter`, cykl sali w `Expedition`, `Fray.deal`
  i `Fray.push`. Gniazda zawsze istnieją (fale nie wywołają dzielenia przez zero), pokonani przeciwnicy od razu
  wypadają z walki (nie da się ich trafić ani nimi celować), modele śmierci są sprzątane przy każdej zmianie sali.
- Użyte cząsteczki nie wymagają danych (sprawdzone w `Particle.class` paper-api 26.3).
- NIE sprawdzone w grze: nikt jeszcze nie widział animacji, głosów ani lochów i broni z PR 194/196.

## Do sprawdzenia w grze i do decyzji Fiqa

1. Kierunek „do przodu”: przyjęty z tego, jak gra rysuje model (ItemDisplay obraca przedmiot o pół obrotu, tak samo
   liczy cios bossa). Jeśli przeciwnicy pochylają się do tyłu przy biegu albo robią wypad od gracza, to dwa znaki
   w `Pack.Unit.matrix`.
2. Głośność i częstotliwość okrzyków. Głosy przeciwników grają przez świat, więc suwak głośności walki w ustawieniach
   gracza (`Sfx`) ich nie ścisza; do przepięcia na `Sfx`, jeśli będą przeszkadzać.
3. Czy robić ruchome kończyny (niżej). Daje dużo lepszy efekt, ale 6 modeli na przeciwnika zamiast 1.

## Co dalej

- Ruchome kończyny: poprzedni wątek zostawił na gałęzi `claude/project-thread-7pu4oi` (commit 76a15ac) 580 modeli
  części (`foeN_body/head/arm_r/arm_l/leg_r/leg_l`), tabelę stawów `legendy/src/main/resources/moby/rigi.txt`
  i pakiet `rig` (Limb, Motion, Style, Gait, Demise, Pose, Skeleton). Przeniosłem to na aktualną gałąź nocną jako
  szkic PR „SZKIC Legendy: szkielet kończyn przeciwników” (nie scalać): kompiluje się, build zielony, 5 testów
  `SkeletonTest` czyta prawdziwą tabelę stawów (każda kraina ma tułów i głowę, bez nóg jest tylko upiór, stawy
  prawej i lewej strony są lustrzane). Gra dalej rysuje jeden model na przeciwnika. Brakuje: liczenia póz kończyn
  (można wyjść od `Puppet`, który już ma stany i styl każdej roli i krainy), sześciu ItemDisplay na przeciwnika
  w `Pack.Unit` i sprawdzenia w grze.
- Z briefu niezrobione: nowe archetypy (przywoływacz z własnym modelem), pozostałe 49 lochów w nowym układzie mapy.
