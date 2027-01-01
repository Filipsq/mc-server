# Jak złowić Lewiatana (Wielkie Łowisko)

Gra nazywa się „Jak złowić Lewiatana” (nazwa od Fiqa z 26.12.2026, wcześniej roboczo „Wielkie Łowisko”). Nazwa jest zapisana w jednym miejscu, w `core-api/.../FishingGame.java`; biorą ją stamtąd gra, hub i obrazki paczki (`resourcepack/game_names.py`). Po zmianie nazwy uruchom `python3 resourcepack/sidebar_art.py`. W kodzie, komendach i plikach zostaje krótkie `lowisko`.

**Otwarta dla wszystkich graczy od 1.01.2027** (budowana od 25.12.2026). Etap 1 (Port i samo łowienie) i etap 2 (otwarte morze z pięcioma wyspami, łódki, 20 wędek, wielkie ryby i mapa) są na serwerze testowym od 26.12.2026. Etap 3 to drzewko postaci (26.12.2026). Etap 4 to powody, żeby wracać na morze: eventy, skarby, klaser, korona i dom z akwarium. Etap 5 to wyprawy po ryby: plecak i ładownia, sprzedaż tylko na wyspie, zanęty i ptaki (27.12.2026). Etap 6 to motorówki, statki, wyścigi, malowanie łódek i wszystkie ryby narysowane od nowa. Etap 7 to nowy hol lepszych ryb z kamerą zza pleców, dziewięć rzadkości, osiem klas wagi i cena liczona na oczach gracza. Etap 8 to trofea na łódce, zwierzaki i wymiana (28.12.2026). Etap 9 to przegląd całej gry zrobiony w nocy na 29.12.2026: wyrównane wędki i zarobki, nowy wygląd wędek i części ryb, zadania i złote wędki, łódki budowane po kawałku, spokojniejszy czat, muzyka z przerwami i prowadzenie nowego gracza za rękę. Etap 10 to załoga: wspólna flaga, Skarbiec, ulepszenia i tabela, kto co może na łódce (29.12.2026). Potem przyszły poprawki z 49 uwag Fiqa po grze z 29.12.2026: łódki i błędy, ekwipunek ze sklepami i podróżami, nowa walka z rybą, a na końcu osada z portalami, turyści i dźwięki łódek (30.12.2026). Wchodzi się komendą `/lowisko`, kafelkiem w menu gier albo bramą w hubie (głowa Lewiatana na końcu alejki). Komendy do prób mają dalej tylko Właściciel i Admin (uprawnienie `mchosting.budowa.wejscie`). Żeby znowu zamknąć grę, dopisz `"lowisko"` do zbioru `GAMES` w `core-api/.../UnderConstruction.java`.

## Na czym polega gra

Łowisz ryby, sprzedajesz je za muszelki, kupujesz lepszą wędkę i łódkę, a łódką dopływasz tam, gdzie ryby są więcej warte. Zabierzesz tylko tyle ryb, ile zmieści plecak i ładownia łódki, a sprzedasz je rybakowi na wyspie. Biletów nie ma: na każdą wyspę płynie się samemu. Co pół godziny na morzu jest event, na wyspach leżą zakopane skarby, a za muszelki rośnie własny dom z akwarium. Muszelki zdobywa się tylko grą. Za mcoiny jest tu jedna rzecz, a można ją mieć też za muszelki: [podróże dzwonem](#powroty-i-podróże) na odkryte wyspy.

Na pasku są: wędka (1), łódka (3), mapa morza (4) i drzwi do huba (9). Z czasem dochodzą zanęta (2), „Powrót do domu” (5), „Dzwon do Portu” (6), róg (7) i Złota Rybka (8) (`Hotbar`). Album, drzewko i cały sprzęt leżą w [ekwipunku](#ekwipunek), pod klawiszem E. Do huba wraca się drzwiami, komendą `/lowisko wyjdz` albo `/spawn`. Postęp zapisuje się sam.

## Ekwipunek

Po otwarciu ekwipunku widać wszystko, co gracz ma i czego używa. Najechanie myszką mówi, co ta rzecz daje, a klik otwiera okno o niej (`Creel`, miejsca w `Locker`, napisy w `Tag`).

| Gdzie | Co tam leży |
|---|---|
| Pierwszy rząd | plecak, a obok osiem najcenniejszych ryb; klik pokazuje wszystkie, z ceną każdej |
| Drugi rząd | sklep mcoin, nad statystykami |
| Ostatni rząd, po lewej | przynęta na haczyku, trofeum i zwierzak z łódki (kto ich nie ma, widzi cień i czyta, skąd się biorą) |
| Ostatni rząd, na środku | drzewko i strój z garderoby |
| Ostatni rząd, po prawej | następna wędka, następna łódka, statystyki i w samym rogu, nad drzwiami, album |

- **Czy już wracać?** Przy następnej wędce i łódce jest cena, a niżej jedno z trzech: „Stać Cię!”, „Wracaj! Sprzedaj ryby i Cię stać.” albo ile muszelek jeszcze brakuje (`Goals`). To samo mówi tablica z boku, a gdy pierwszy raz na coś wystarczy, na środku ekranu pojawia się „Stać Cię!” (`Lookout`). Przy łódce kupowanej po części liczy się następna część.
- **Nic nie leży dwa razy.** Wędka, zanęta, łódka i dzwon są tylko na pasku. Klik w nie przy otwartym ekwipunku otwiera okno, w którym się je zmienia albo wybiera wyspę (`Hotbar.opens`).
- **Porównanie od razu.** Zielone liczby są lepsze niż teraz, czerwone gorsze.
- **Zmieniać można wszędzie, kupować u sprzedawcy.** W oknach otwartych z ekwipunku bierze się inną wędkę, łódkę albo przynętę, a przy nowych rzeczach jest napisane, kto je sprzedaje (`Counter`).
- Drzewko świeci i pokazuje liczbę, gdy są punkty do wydania.
- Gdy otwarte jest okno gry, rzeczy z ekwipunku na ten czas znikają, bo leżałyby na jego obrazku. Z rybą na żyłce nic się nie otwiera.
- Strój i sklep mcoin otwierają komendy `/kosmetyki garderoba` i `/kosmetyki`. Bez pluginu kosmetyków tych dwóch miejsc nie ma.
- Po samouczku każdy dostaje raz napis „Twój ekwipunek!” z klawiszem. Kto zajrzał tam wcześniej sam, już go nie widzi (`Hint`).

## Samouczek nowego gracza

Kto wchodzi pierwszy raz, przechodzi całą grę krok po kroku. Fiq wybrał 29.12.2026 wersję „Złote strzałki”: u góry ekranu jest zawsze jedno krótkie zdanie, złote strzałki na deskach i na wodzie prowadzą na miejsce, a po drodze leżą muszelki do zebrania. Nikt niczego nie wykłada, wszystko robi się samemu i z każdym trzeba porozmawiać. Siedem światełek na tabliczce to siedem rozdziałów, a w nich jest 19 kroków (`Course.Step`).

| Rozdział | Co robi gracz | Co za to ma |
|---|---|---|
| 1. Łowienie | łowi trzy ryby z pomostu i sprzedaje je Rybakowi | zapłatę i muszelki z pierwszych zadań |
| 2. Morze | woła łódkę, wsiada, płynie przez bramki (75 kratek) i wygrywa pierwszą walkę | 50 muszelek; najlepsza ryba dostaje gwiazdkę, żeby trafiła do akwarium |
| 3. Dom | wchodzi w portal „Osada graczy” na pomoście, klika tabliczkę działki i wpuszcza rybę za szybę | pierwszy dom za darmo i „Powrót do domu” |
| 4. Rynek | rozmawia z Rybakiem, Wędkarzem, Szkutnikiem, Kronikarzem i Bosmanem, w dowolnej kolejności | po 30 muszelek |
| 5. Wyprawa | bierze zamówienie Karczmarza, wypływa z osady, rzuca zanętę i łowi pięć różnych ryb | nowe strony w albumie i Wędkę Bambusową |
| 6. Tawerna | wraca do domu przedmiotem i oddaje ryby Karczmarzowi | zapłatę za zupę i pieczątkę |
| 7. Dzwon | przytrzymuje „Dzwon do Portu” i wraca tam, gdzie zaczął | 200 muszelek |

- **Liczy się to, co jest w dzienniku, a nie kliknięcie** (`Course`, czysta klasa z testem). Krok można zrobić inną drogą albo przed czasem, zaliczony nie wraca, a po wyjściu z gry samouczek idzie dalej od tego samego miejsca. Zaczyna się sam u każdego, kto nie ma jeszcze żadnych postępów. Kto grał przed samouczkiem, nie widzi go wcale.
- **Na wszystko jest zdanie.** `Tour` wie, co powiedzieć i dokąd poprowadzić z każdego miejsca, także gdy gracz odpłynie, zgubi łódkę, sprzeda ryby na zupę albo ma inną rzecz w ręce. Pilnuje tego `TourTest`. Kto patrzy w inną stronę, czyta „Obróć się! Strzałki są z tyłu” albo „Obróć się! Rybak jest obok”, a po wejściu do łódki głowa sama obraca się do strzałek.
- **Strzałki same szukają drogi** (`Wayfinder`): po ulicach osady (`Walkway`) i po morzu (`Fairway`), a do osady i z powrotem prowadzą do portalu albo do łódki przy domu. Nic nie jest wpisane na sztywno, więc działają też po przestawieniu postaci.
- **W oknach** strzałka wskazuje właściwy przycisk: u Rybaka, przy domu, przy akwarium i w tawernie. Kto po 5 sekundach dalej ma otwarte okno, w którym nic nie trzeba klikać, czyta „Zamknij okno: klawisz E”.
- **„Teraz kliknij prawym” zawsze działa** (`Lesson.uses`): łódka albo zanęta w ręce ma wtedy pierwszeństwo przed postacią, na którą gracz właśnie patrzy. Bez tego klik łódką tuż po rozmowie z Karczmarzem otwierał jego okno drugi raz.
- **Przez pierwsze minuty** (`Lessons.teaches`) nie ma tablicy z boku ani innych napisów, a holownik nie działa. Potem (`Lessons.guides`) milczą tylko eventy, zwierzaki i drugie zadanie na tablicy.
- **Kto zrobi coś za wcześnie, nie gubi się:** łódka w Porcie czeka na pierwszą sprzedaż (`Lessons.early`), a Gospodarz, `/lowisko dom`, `/lowisko rynek` i wyścigi na koniec pierwszej lekcji (`Lessons.stays`). Pasażer w łódce kolegi czyta „Poczekaj, aż kapitan zacumuje” i nikt nie każe mu sterować. Na czas wyścigu samouczek milknie i wraca po mecie.
- **Próba:** `/lowisko samouczek` zaczyna od nowa z pustym dziennikiem na niby, `/lowisko samouczek <krok>` od wybranego kroku (na przykład `rybak`; kroki z osady zaczynają się przed własnym domem), a `/lowisko samouczek stop` kończy. Prawdziwy dziennik czeka bez zmian. W próbie nie ma wymiany ani zapraszania do załogi, a do Korony Piratów, kroniki, punktów załogi i rekordów wyścigów nic się nie liczy.

Dalej uczy już sama gra (`Schooling`):

- **„Kliknij prawym”** przy braniu to rysunek myszki, której prawy przycisk się wciska, i duży napis przez pierwszych 10 zaciętych ryb (szybkie zacięcie liczy się za dwie). Potem zostaje rysunek z małym napisem na dole, a od 25 znika i jedno, i drugie, zostaje plusk. Kto przegapi dwa brania z rzędu, widzi małą podpowiedź jeszcze przy trzech, po trzech przegapionych wraca duża.
- **Nowy klawisz w walce czeka na gracza** (`Tussle.stands`): dopóki ktoś ani razu nie użył danego klawisza, czas stoi, film pokazuje palec na tym klawiszu albo jadącą myszkę, a obok jest napisane, po co („Wciśnij SPACJĘ, pole popłynie w górę”, „Szarpie! Wciśnij A”, „Szarpie! Rusz szybko MYSZKĄ”). W pierwszej walce najpierw jest sama spacja, a A i D przychodzą dopiero, gdy gracz umie już utrzymać rybę. Po trzech dobrych razach napis znika na stałe, zostaje sam klawisz.
- **Szarpnięcie** (umiejętność z drzewka) jest podpowiadane najwyżej w sześciu holach, a po pierwszym użyciu już nigdy.

### Powroty i podróże

„Powrót do domu” (klawisz 5) jest od pierwszego domu, „Dzwon do Portu” (6) od końca samouczka (`Keepsakes`, `Keepsake`). Przytrzymuje się prawy przycisk: 3 sekundy do domu, 6,5 do Portu. Działają z każdego miejsca, ale nie w walce, w wyścigu ani pod wodą. Na morzu z rybami holownik bierze swoją część, tak jak przy kliknięciu łódką, i dopiero wtedy, gdy gracz naprawdę rusza. Do pierwszego dania dla Karczmarza powrót z najwyżej 12 rybami jest za darmo (`Course.goesFree`).

**Podróże** (`Travel`, okno `TravelWindow`): dzwon można nauczyć drogi na wszystkie wyspy, które gracz już zna. Kupuje się to raz i na zawsze, za 100 000 muszelek albo za 200 mcoinów, i dopiero po odkryciu trzech wysp (Port też się liczy). Okno otwiera klik w dzwon przy otwartym ekwipunku albo lewy przycisk z dzwonem w ręce, a po zakupie także krótki klik prawym. Klik w obrazek wyspy wkłada dzwon do ręki, a potem trzeba go przytrzymać, tak jak zawsze. Gracz staje na pomoście, twarzą do sprzedawców (`Ports.welcome`), a następny raz dzwon znowu prowadzi do Portu. Kto zapłacił mcoinami, ma podróże także po pełnym resecie, bo zapisane są na graczu, a nie w dzienniku (`Keepsakes.PAID`).

## Jak się łowi

1. Zarzuć wędkę prawym przyciskiem, z pomostu, brzegu albo pokładu łódki. Po 3 do 8 sekundach podpływa ryba: widać jej cień i bąbelki. Dopóki spławik jest w wodzie, każdy klik jest dla wędki. Gdy leży na lądzie, klik w sprzedawcę albo w łódkę działa od razu, a żyłka zwija się sama.
2. Gdy spławik zniknie i pojawi się „!”, kliknij prawym. Masz na to 1,6 sekundy. Kliknięcie w pierwszych 0,65 sekundy to szybkie zacięcie: pasek zaczyna od 45% zamiast 30%.
3. Małą rybę, zwykłą i niezwykłą, holuje się na pasku: trzymaj ją w swoim polu. Spacja (albo Shift) przesuwa pole w prawo, puszczenie w lewo. Ryba stoi, mruga i patrzy tam, gdzie zaraz skoczy, a potem skacze. Ryba w polu: pasek rośnie. Poza polem: spada, ale dopiero po 0,2 sekundy. Każdy gatunek ma swój zwyczaj (`Gait`): spokojna długo stoi, wiercipięta skacze często, ale blisko, a sprinterka rzadko, daleko i szybko. Ryby z dalszych wysp są szybsze, od 1,15 raza w Zatoce do 1,6 raza w Mieście, bo gracz też ma coraz lepszy sprzęt. Od rzadkiej wzwyż zaczyna się prawdziwa walka, opisana niżej.
   **Lepsza wędka wyciąga małe ryby szybciej** (`Might.pull`): pasek rośnie szybciej razem z szybkością wędki, a wędka za mocna na dane wody wyrywa rybę prawie od razu. Okno wędek mówi, ile razy szybciej, najlepsza ponad dwa.
   Haczyk wisi przy tym głęboko pod wodą, a ryby nie widać, tylko jej cień.
   Podczas holu można się cofać i ciągnąć rybę do siebie, co trochę pomaga, ale żyłka trzyma (`Leash`): 3 kratki do tyłu, 2 na boki i półtorej do przodu, dalej ciągnie z powrotem.
4. Pierwszej ryby nie da się zgubić, a hol na pasku rusza dopiero po pierwszym naciśnięciu. Kto nie popełni ani jednego błędu, dostaje na karcie „Idealny hol!”.
5. Każdego dnia rybak daje prezent: przy następnych 30 braniach szczęście jest większe o 20%. Prezent czeka do trzech dni, więc dzień przerwy niczego nie zabiera (`Bait`). Dostaje go dopiero ktoś, kto sprzedał już jakąś rybę.
6. O każdej rybie jest krótkie, zabawne zdanie (`Quips`). Gdy gatunek jest nowy, gra pisze je na czacie, a potem zostaje w plecaku i na stronie ryby w albumie.

Nowy dzień w całej grze zaczyna się o 5 rano czasu polskiego, a nie o północy, żeby nikomu nic nie znikało w środku gry (`Races.MORNING`).

### Walka z lepszą rybą

Gdy weźmie ryba rzadka albo jeszcze rzadsza, kamera wylatuje za plecy gracza. Widać własną postać (z własnym skinem) i cień ryby na żyłce, a obok stoi tor walki: ryba pływa w nim góra-dół.

| Co widać | Co zrobić |
|---|---|
| ryba pływa góra-dół po torze | trzymaj ją w zielonym polu: **spacja** unosi pole, puszczona spacja je opuszcza, a S opuszcza szybciej (zamiast spacji działa też Shift) |
| „Szarpie!” i klawisze na środku | wciśnij je po kolei: **A** i **D**, a u dzikszych ryb także **W** (nurkuje) i **S** (chce wyskoczyć) |
| myszka jadąca po strzałce, a pod nią „W lewo!” (albo w prawo, w górę, w dół) | rusz szybko **myszką** w tę stronę |
| „Zmęczona!” | wciśnij **spację** i wyrwij ją z wody |

Prawy przycisk to szarpnięcie z drzewka (`Skill.SZARPNIECIE`). Fiq o starej walce: „no dziwnie to wygląda, nie zrozumiałem od razu, o co chodzi” i „taki zbyt płaski”.

- **Animowane podpowiedzi** (Fiq, 30.12.2026: „myszka […] też idzie jakby w lewo”, „animacja kliknięcia albo animacja przytrzymania”). Za każdym razem, gdy gra czegoś chce, mały film pokazuje, co zrobić, i powtarza się, dopóki gracz tego nie zrobi (`Gestures`, rysunki w `lowisko_gesty.py`):
  - **ruch myszką**: myszka jedzie po złotej strzałce, strzałka rozbłyska, gdy myszka dojedzie, i wszystko od początku. Po idealnym ruchu ramka robi się złota, po dobrym zielona, po złym czerwona;
  - **kliknięcie**: palec wciska klawisz i od razu puszcza, a klawisz robi się złoty i lecą iskry. Tak samo prawy przycisk myszki przy braniu;
  - **przytrzymanie**: palec zostaje na spacji, a drewniana ramka wypełnia się zielonym światłem. Kto trzyma dobrze, widzi zielony klawisz. Kto ma puścić, widzi dłoń odrywającą się od klawisza i strzałki w górę. Zielone zawsze znaczy „dobrze, tak zostaw”.
  Klawisze i ruchy myszką widać zawsze, trzymanie i puszczanie spacji tylko na początku (`Coach`): przy zwykłej rybie przez dwa pierwsze hole, w walce z lepszą rybą przez trzy pierwsze wygrane, a przy wielkiej rybie do pierwszej złowionej. Kto jeszcze niczego nie złowił, widzi też klikającą myszkę, gdy ma zarzucić wędkę. Gdy na środku ekranu stoi coś innego (nagroda, zasłona portalu), rysunek czeka (`Angler.yields`).
- **Myszka albo klawisze.** Cztery szarpnięcia na dziesięć to ruchy myszką (`Tussle.MOUSE`, 0 wyłącza je zupełnie), nigdy jedno i drugie w tym samym szarpnięciu. Ruch liczy `Wrist`: szybki, o co najmniej 9 stopni, i wyraźnie w jedną stronę, a powolne obracanie głową nic nie znaczy. Cofnięcie ręki po ruchu nie jest błędem, dlatego drugi ruch w tym samym szarpnięciu nigdy nie jest w stronę powrotu. Wzrok nigdzie wtedy nie ucieka, bo w walce kamera i tak wisi za plecami. Kto przy myszce wciska klawisz, nie traci nic, tylko czyta, że chodzi o myszkę. Dopóki nowy ruch czeka na gracza, powolne ruszanie myszką też znaczy, że ktoś jest, a za ruch w złą stronę jest tylko napis „Teraz w drugą stronę!” (tak widzi to także ktoś z odwróconą myszką w ustawieniach gry).
- **Pasek obok toru** pokazuje, ile ryby jest już zmęczone. Rośnie, gdy ryba jest w polu, i spada, gdy ucieknie. Szarpnięcie zatrzymuje wszystko inne na chwilę: dobra odpowiedź to 6% paska, idealna 10%, zła albo za późna zabiera 10%.
- **Mnożnik ceny** rośnie za idealne odpowiedzi i za rybę trzymaną bez wpadki: ×1, ×1,1, ×1,2, ×1,35, ×1,5, ×1,75, ×2. Pomyłka i ryba długo poza polem cofają go o stopień. Kto wali we wszystkie klawisze naraz, niczego nie wygra: w pierwszej chwili szarpnięcia żaden klawisz się nie liczy, a zły to błąd.
- **Im rzadsza, tym dziksza.** Szybciej pływa, krócej stoi, ma więcej klawiszy w jednym szarpnięciu (rzadka jeden, sekretna cztery) i mniej czasu na każdy. Zwykły gracz męczy rzadką około 12 sekund, legendarną około 21. Po 8 sekundach holu wszystko liczy się coraz mocniej, więc żadna walka nie ciągnie się bez końca (`Reel.weight`).
- **Pierwsza walka** jest wolniejsza i nie da się jej przegrać. Tak ma każdy, kto jeszcze żadnej nie wygrał, także ktoś, kto gra od dawna. Gdy przez 10 sekund nikt niczego nie naciśnie, walka staje i czeka na spację (`Tussle.sleeps`), a po 35 sekundach ryba odpływa.
- **Charakter.** Każda ryba ma swój (`Temper`): Uciekinier co chwilę szarpie na boki, Skoczek trzyma się góry, Nurek daje nura na dno, Siłacz pływa powoli, ale mocno ciągnie, Wariat skacze bez przerwy. Kto zna rybę, wie, czego się spodziewać.
- **Skrzynia na żyłce.** W 8 walkach na 100 przy jednym szarpnięciu świeci też drugi klawisz, a na nim skrzynia. Kto go wciśnie, ma skrzynię, ale ryba zdąży trochę odpocząć. Kto pójdzie za rybą, walczy dalej jak zwykle.
- **Siła.** Dla kogoś, komu brakuje [Siły](#siła), ryba jest szybsza, a pole węższe. Na początku widać wtedy „Silniejsza od Ciebie!”, a po przegranej na czacie jest rada, co pomoże najbardziej, gdzie to kupić i za ile (`Advice`).
- **Na początku** postać wbiega. Kamera odlatuje trochę dalej niż na swoje miejsce, a chwilę po niej (najwyżej 0,6 sekundy, żeby było widać już pierwsze kroki) rusza postać: biegnie obok kamery z wędką w ręce (do 4 kratek, niecałą sekundę), hamuje piętami, zapiera się i dopiero wtedy przychodzi pierwszy znak (`Runup`: kroki i hamowanie). Na lądzie drogę szuka `Runway`: prosto, z tyłu, od strony, po której nie ma kamery, bez wchodzenia w ściany i do wody, i nie za słupem, który by ją zasłonił. Kamera ma za plecami postaci sześć miejsc i wybiera to, z którego nie zasłania jej słup ani ściana.
- **Po wygranej** ryba pierwszy raz wyskakuje z wody, postać podskakuje z pięścią w górze, a kamera ją obiega. Ryba wpada postaci do ręki: dłoń trzyma ją za koniec ogona, kolana uginają się tym bardziej, im jest cięższa, a wędka opiera się o drugi bok (`Cheer`). Przez cały czas postać oddycha, przestępuje z nogi na nogę i zerka na rybę, a karta liczy cenę linijka po linijce (`FishShow`, `FishCard`). Ruch albo spacja kończy pokaz od razu.
- **Na łódce** postać staje przy burcie w miejscu, z którego nic nie zasłania widoku. Te miejsca i drogę, którą da się do nich dobiec po pokładzie (dookoła masztów i wioseł, a przez ławki skokiem), liczy z modeli `resourcepack/lowisko_boats_stands.py` i zapisuje w `miejsca.json`. Skrypt sprawdza krok po kroku, co widać na ekranie, więc wybiera taką drogę i taką chwilę startu, żeby postaci nie zasłaniał żagiel ani kabina: średnio widać 2,7 z 2,9 kratki biegu.
- **Umiejętności i wędki** działają też tutaj: pewny chwyt i kontrola wędki poszerzają pole, mocna żyłka zmniejsza straty, a moce wędek robią to samo, co na pasku.

Zasady są w czystej klasie `Tussle` (klawisze: `Order`, tor: `Reel`, ten sam co na pasku, tylko postawiony), bez żadnego kodu Minecrafta. Wygrywa się podobnie często przy szybkim i przy wolnym internecie, bo każdy klawisz jest sądzony po tym, co gracz widział. Pilnują tego udawani gracze (`TussleSim`). `TussleShow` łączy zasady z grą, `Keyboard` czyta klawisze, także w łódce, `Lens` zabiera i oddaje kamerę, `Twin`, `Stance`, `Moves`, `Runup` i `Cheer` ruszają postacią, `Quarry` cieniem ryby, `TussleBar`, `TussleWords` i `Praise` piszą na ekranie. Skiny graczy wczytuje w tle `Skins`; kto żadnego nie ma, jest rybakiem w żółtym płaszczu.

### Cień zamiast ryby

Dopóki ryba jest w wodzie, widać tylko jej cień, także na pasku i przy wielkich rybach. Jaka jest naprawdę, gracz widzi dopiero, gdy ją wyciągnie: wyskakuje wtedy z rozpryskiem, a woda jeszcze z niej kapie (`FishShow`).

- **Cień coś mówi.** Ma kształt ryby i rośnie z jej wagą. Im głębiej ryba płynie, tym jest mniejszy i bledszy.
- **Haczyk** wisi 1,2 kratki pod wodą, a gdy ryba nurkuje, schodzi z nią na 3,4 kratki. Żyłka wchodzi w wodę obok cienia.
- **Przy zwykłej rybie** (`Lurker`) cień podpływa do haczyka, bierze go i ciągnie, a gdy się uda uciec, odpływa w głąb. Widzi go tylko ten, kto łowi. Cień ryby z dużej walki (`Quarry`) widzą wszyscy.
- **W ciemnych wodach ryba świeci.** W Porcie i w Zatoce jest jasno, więc cień jest ciemny. Fiord, Wulkan, Miasto i Otchłań mają noc albo prawie noc (`Climate.night`). Ciemny cień by tam zginął, więc woda wokół ryby lekko świeci.
- **Jak to jest zrobione** (`Shade`): cień to model ryby spłaszczony jak kartka, który leży 2 setne kratki nad wodą. Pod wodą być nie może, bo nasze morze jest tak ciemne, że nie widać w nim niczego ciemnego, nawet wieloryba.

### Ryby, rzadkości i wagi

Na każdej wyspie żyją 24 gatunki, razem 120 (`Species.java`), do tego 12 gości z eventów i 6 najrzadszych ryb w grze. Szanse są w `Rarity.java`, wagi w `Weight.java`, mutacje w `Mutation.java`, ceny w `Prices.java`.

**Cena = rzadkość × waga × mutacja × hol**, a to wszystko razy to, ile warte są ryby danej wyspy (tabela w „Wyspy”). Gra liczy cenę z tych samych zaokrąglonych liczb, które stoją na karcie, więc wynik zawsze da się sprawdzić na kalkulatorze.

| Rzadkość | Szansa | Cena w Porcie |
|---|---|---|
| Zwykła | 52% | 9 |
| Niezwykła | 27% | 13 |
| Rzadka | 12% | 19 |
| Bardzo rzadka | 5,5% | 30 |
| Epicka | 2,3% | 50 |
| Legendarna | 0,9% | 100 |
| Mityczna | 0,24% | 350 |
| Pradawna | 1 na 2 000 | 2 000 |
| Sekretna | 1 na 10 000 | 10 000 |

| Waga | Ile takich ryb | Mnożnik ceny | Od jakiej wagi (część największej zwykłej sztuki) |
|---|---|---|---|
| Kruszyna | 20% | ×0,5 | |
| Mała | 28% | ×0,75 | 6% |
| Średnia | 26% | ×1 | 20% |
| Duża | 15% | ×1,5 | 42% |
| Wielka | 7,5% | ×2,25 | 70% |
| Olbrzymia | 2,7% | ×4 | 100% |
| Kolos | 0,7% | ×8 | 150% |
| Potwór | 1 na 1 000 | ×20 | 230%, najcięższy 400% |

- **Większa ryba jest większa.** Model rośnie z wagą, od 0,7 do 2,1 raza. Dokładna waga zmienia cenę jeszcze o 10% w dół albo w górę.
- **Mutacje:** Błyszcząca 1 na 15 (×2), Lodowa 1 na 60 (×5), Złota 1 na 200 (×10), Widmowa 1 na 1 000 (×25).
- **Hol:** do ×2 za dobrą walkę. Zwykłe i niezwykłe ryby z paska go nie mają.
- **Sześć najrzadszych ryb** żyje po jednej w wodach każdej wyspy, a szósta wszędzie: Pancerna Paszcza (Port), Plezjozaur (Zatoka), Lodowy Trylobit (Fiord), Ognisty Ichtiozaur (Wulkan), Król Amonit (Miasto) i sekretna Gumowa Kaczka. Nie mają mutacji. Stoją w albumie na wspólnej stronie z wielkimi rybami.
- **O pradawnej, sekretnej i każdym Potworze** czyta na czacie każdy, kto właśnie gra (`Fame`).
- Ryby od epickiej wzwyż wychodzą z wody ze słupem światła (`Fanfare`), a każda rzadkość ma własną melodyjkę. Koło światła za legendarną i rzadszą rybą widzi tylko ten, kto ją złowił, bo sąsiadowi zasłaniałoby widok.

## Wyprawa po ryby

Tak wygląda jedna wyprawa: wypływasz na otwarte morze, łowisz, aż zapełni się plecak i ładownia, wracasz na dowolną wyspę i sprzedajesz ryby rybakowi. Zwykły gracz robi tak co kwadrans, a droga i sprzedaż to około 10% czasu gry.

### Ile ryb zabierzesz

Miejsce to plecak plus ładownia łódki, na której się pływa (`Journal.room`). Na początku 8 + 4 = 12 ryb, na końcu gry 34 + 52 = 86. Tablica z boku pokazuje „Ryby 7/12”, a gdy zabraknie miejsca, czerwone „Pełno! Do rybaka” i strzałka na łódce prowadzi do najbliższego rybaka.

**Plecak** (`Bag`, okno `BagWindow` u rybaka), kupowany po kolei:

| Plecak | Ryby | Cena | Zwykły gracz ma go po |
|---|---|---|---|
| Torba u Pasa | 8 | na start | |
| Blaszane Wiadro | 12 | 150 | 2 min |
| Kosz Wiklinowy | 16 | 900 | 35 min |
| Długa Siatka | 21 | 5 000 | 1,8 h |
| Skrzynka z Lodem | 27 | 22 000 | 3,4 h |
| Wielka Skrzynia | 34 | 90 000 | 4,8 h |

**Ładownia** rośnie z każdą łódką (tabela w „Łódki”), a ulepszenie „Ładownia z lodem” u szkutnika powiększa ją o 20% na każdym z pięciu poziomów: skrzynki z lodem, ocieplona ładownia, zimna woda z kruszonym lodem, zbiornik na żywe ryby, prawdziwa mroźnia. Za świeższe ryby rybak płaci też trochę więcej.

Gdy jest pełno, dalej można łowić: album, klaser i XP liczą się zawsze, a z ryb odpływa ta najtańsza bez gwiazdki.

### Sprzedaż tylko na wyspie

Ryby kupuje tylko rybak na pomoście albo na rynku osady, nic tego nie omija:

- `/lowisko dom`, `/lowisko rynek` i `/lowisko odwiedz` nie działają na łódce i na morzu, dopóki na pokładzie są ryby (`Homes.carries`).
- Holownik (kliknięcie łódką na wodzie, a po chwili drugie) bierze za kurs połowę ryb bez gwiazdki, te najtańsze. Przed drugim kliknięciem mówi, ile.
- Kto wyjdzie z gry za sterem własnej łódki na morzu, wraca do niej w tym samym miejscu, z rybami i dziobem w tę samą stronę. Kto skończył z rybami na lądzie albo na cudzej łódce, wraca do najbliższego portu, który już zna i z którego odpłynie własną łódką (`Ports`, `Journal.left`). Do nieodkrytego portu gra nikogo nie przeniesie.
- Im rzadsza i cięższa ryba, tym lepsza cena. Okno rybaka pokazuje przy każdej, za co rybak dopłaca.

### Trzy rodzaje wody

Im dalej od wyspy, tym lepsze ryby (`Reach`). Tablica z boku mówi, co tu bierze.

| Woda | Gdzie | Co bierze |
|---|---|---|
| Przy brzegu | do 45 kratek od lądu, pomostów i mostów, po których da się chodzić (`Coast`), i w osadzie | tylko małe, tanie ryby: 80% zwykłych, 20% niezwykłych, najwyżej trzecia część zwykłej wagi, bez mutacji; wędki, umiejętności i zanęta tu nie pomagają |
| Otwarte morze | dalej niż 45 kratek od brzegu, a także do 60 kratek od [przystani na obrzeżach](#przystanie-na-obrzeżach) | wszystko, tak jak mówią wędka i szczęście |
| Głębina | dalej niż 200 kratek, poza przystaniami | jeszcze 20% szczęścia i większa szansa na ciężkie ryby |

Podczas eventu przy brzegu też biorą dobre ryby.

45 kratek to trzy, cztery najdłuższe rzuty wędką (Fiq: „przynajmniej 3-4 dystanse największego zasięgu wędki”). W Porcie, Zatoce i Mieście wystarczy odpłynąć tyle od pomostu. We Fiordzie i przy Wulkanie pomost leży głęboko w zatoce, więc do otwartego morza jest około 140 kratek. Kto rzuci zanętę za blisko, czyta, ile kratek brakuje.

### Zanęty

Zanętę kupuje się u wędkarza (zakładka „Zanęta”) albo u rybaka (`GroundbaitWindow`), po 5 porcji, i rzuca na wodę prawym przyciskiem. Lewy przycisk zmienia rodzaj. Tam, gdzie spadnie, woda świeci od spodu kolorem zanęty, a brzeg znaczy przerywana linia piany: każdy, kto wrzuci w to koło spławik, ma lepsze ryby, także koledzy (`Groundbait`, `Patch`, `Groundbaits`). Jeden gracz może mieć naraz jedno kółko, które woła ryby, i jedno, które je uspokaja. Zanęta działa tylko na otwartym morzu i w głębinie.

| Zanęta | Szczęście | Szybsze branie | Duże ryby | Cena porcji | Najlepsza koło |
|---|---|---|---|---|---|
| Okruszki Babci | +35% | | | 8 | Portu Latarnia |
| Złote Konfetti | +55% | | | 60 | Koralowej Zatoki |
| Krewetkowa Mgiełka | +80% | +15% | | 300 | Zamarzniętego Fiordu |
| Kule Mocarza | +100% | +20% | +40% | 1 800 | Wulkanicznej Groty |
| Tłusty Halibut | +130% | +25% | +60% | 9 000 | Zatopionego Miasta |
| Spokojna Melisa | | | | 2 500 | każdej wielkiej i rzadkiej ryby |

**Spokojna Melisa** nikogo nie woła, tylko uspokaja: każdy, kto łowi w jej zielonym kółku, ma o 15 [Siły](#siła) więcej. Sprzedaje się od Zamarzniętego Fiordu. Liczy się chwila, w której ryba połknie haczyk, potem może sobie płynąć dalej.

Czym się rzuca (`Thrower`), też kupowane po kolei:

| Sprzęt | Doleci na | Szerokość kółka | Działa | Porcje | Cena |
|---|---|---|---|---|---|
| Ręka | 10 kratek | 8 kratek | 2:00 | 1 | na start |
| Proca | 18 | 11 | 2:30 | 1 | 700 |
| Rakieta | 28 | 16 | 3:00 | 1 | 7 000 |
| Łódka Zanętowa | 36 | 28 | 7:00 | 2 | 45 000 |

Łódka Zanętowa (`BaitBoat`, droga w `Dinghy`) sama wypływa, sypie zanętę kołem i wraca do gracza.

Małe ryby, które kręcą się w kółku zanęty, chowają się na czas walki, żeby nikt nie pomylił ich z rybą na swoim haczyku.

Dobra zanęta na swojej wyspie daje na czysto od kilku procent w Porcie do około 25% w Mieście, a za droga na daną wyspę przynosi stratę. Pilnuje tego `GroundbaitTest`, tabela jest w `lowisko/build/rozwoj/zaneta.txt`.

### Ptaki

Przy każdej wyspie krążą dwa stada mew (`Flock`, `Birds`, scena w `FlockAct`). Pod nimi pluskają małe srebrne ryby, a spławik wrzucony w biało-błękitne koło pod nimi ma 50% więcej szczęścia i o 30% szybsze branie. Co 10 minut stado przelatuje w inne miejsce na otwartym morzu. Wszyscy widzą je tam samo, bo wszystko wynika z zegara. Kto zna umiejętność „Mewa zwiadowca”, ma na łódce strzałkę do najbliższego stada. Zanęta i ptaki się sumują.

## Wyspy

| Wyspa | Wody | Ryby warte | Pierwsza łódka, która tam dopłynie | Tytuł za pełną stronę albumu |
|---|---|---|---|---|
| Port Latarnia | spokojne | 1 raz | Tratwa (na start) | Latarnik |
| Koralowa Zatoka | spokojne | 3,5 raza | Tratwa | Poławiacz Pereł |
| Zamarznięty Fiord | lodowe | 8 razy | Kuter | Władca Lodu |
| Wulkaniczna Grota | gorące | 18 razy | Parowiec | Serce Wulkanu |
| Zatopione Miasto | sztormowe | 40 razy | Fregata | Odkrywca Głębin |

Słabsza łódka na trudniejsze wody nie wpłynie, a kto się uprze, ten zatonie ([niżej](#za-trudne-wody)). Pomiędzy wyspami jest 15 małych miejsc: wraki, skały, ruiny, wyspa rozbitka, tratwa piratów i Czarna Otchłań. Każda okolica ma własną porę dnia, pogodę i dźwięki, osobno dla każdego gracza (`Climate`, `Mood`, `Aurora`).

Na każdej wyspie jest też coś, co pokazuje, że żyje (`Breath`, najwyżej raz na sekundę i nigdy w walce): nad Portem obraca się snop światła latarni (`Beam`), w Zatoce spadają liście, we Fiordzie widać parę z ust, wulkan pluje iskrami, a spod wody w Mieście świecą okna. Na ławkach stojących w ładnych miejscach wysp można usiąść prawym przyciskiem (`Sea.BENCHES`).

### Za trudne wody

Fiq: „topi cię coś, atakuje cię coś, zalewa cię i cofa cię do najbliższego portu”.

1. **Ostrzeżenie.** Około 45 kratek przed lodem, wrzącą wodą albo sztormem jest napis „Za gruby lód!” (albo „Woda tu wrze!”, „Za silny sztorm!”) i pod nim, która łódka da radę. Na granicy łódkę spycha prąd (`Edge`).
2. **Kto dalej steruje prosto w to,** ma 3 sekundy: lód pęka, kadłub dymi albo fale biją w łódkę, a obok krąży wielki cień (`Peril`). Zawrócenie zawsze ratuje.
3. **Atak** (`Ambush`, `Sinking`): z wody wyskakuje Orka, Magmowy Rekin albo Megalodon, przelatuje przed dziobem, fala zalewa łódkę i łódka idzie rufą na dno razem z kamerą. Ekran ciemnieje: „Bul, bul, bul...”.
4. **Najbliższy port** (`Drowning`, `Ports.harbour`): gracz budzi się mokry na pomoście wyspy, na którą ta łódka pływa, a łódka już tam stoi. „Rybacy wyłowili Twoją łódkę”.

Łódki nikt nie traci. Pierwszy raz w każdych z tych wód jest za darmo, a potem fale zabierają tyle ryb co holownik: połowę tych bez gwiazdki, najtańsze. Goście i załoga nie tracą nic. Kto trzyma ster cudzej łódki, też jej nikomu nie utopi na koszt kapitana.

## Łódki

Łódek jest piętnaście, w trzech rodzajach (`Boat.Kind`): Łódki, Motorówki i Statki. Cztery z nich otwierają nowe wody i to one są drogą przez grę: Łódź Wiosłowa, Kuter, Parowiec i Fregata. Pozostałe są po to, żeby pływało się inaczej, i każda nowa umie coś, czego nie umie żadna inna (`Trait`).

| Łódka | Rodzaj | Miejsca | Kratek na sekundę | Ryby w ładowni | z najlepszą ładownią | Wody | Co umie | Cena |
|---|---|---|---|---|---|---|---|---|
| Tratwa | Łódki | 1 | 5 | 4 | 8 | spokojne | | na start |
| Łódź Wiosłowa | Łódki | 2 | 7 | 6 | 12 | spokojne | | 700 |
| Ponton | Motorówki | 2 | 8,5 | 5 | 10 | spokojne | Szybki start | 1 900 |
| Żaglówka | Łódki | 2 | 10,5 | 8 | 16 | spokojne | | 3 200 |
| Kuter | Statki | 3 | 8,5 | 12 | 24 | + lodowe | | 5 500 |
| Skuter Wodny | Motorówki | 1 | 12,5 | 3 | 6 | spokojne | Skok przez falę | 9 000 |
| Smocza Łódź | Łódki | 5 | 9, z pełną załogą 13,3 | 14 | 28 | + lodowe | Wioślarze | 14 000 |
| Motorówka | Motorówki | 3 | 12, z turbo 16,2 | 8 | 16 | + lodowe | Turbo | 22 000 |
| Parowiec | Statki | 3 | 10 | 16 | 32 | + lodowe, gorące | | 3 części po 15 000 |
| Trawler | Statki | 3 | 9 | 28 | 56 | + lodowe, gorące | Sieć za burtą | 75 000 |
| Fregata | Statki | 4 | 11,5 | 22 | 44 | wszystkie | | 4 części po 96 000 |
| Łódź Podwodna | Statki | 3 | 10,5 | 18 | 36 | wszystkie | Zanurzenie | 400 000 |
| Ścigacz | Motorówki | 2 | 15, z turbo 20,3 | 3 | 6 | + lodowe, gorące | Turbo | za złoto we wszystkich wyścigach |
| Statek Piracki | Statki | 6 | 12,5 | 34 | 68 | wszystkie | Salwa z armat | za wszystkie 20 skarbów |
| Widmowy Okręt | Statki | 4 | 14 | 26 | 52 | wszystkie | | za wszystkie 27 miejsc na mapie |

- **Łódka wypływa spod wody** (`Rising`, `Slipway`). Kliknij łódką przy wodzie albo pomoście: łódka wynurza się obok Ciebie, dziobem tam, gdzie jest wolna woda. Nikogo nie wsadza sama. Gdzie nie ma na nią miejsca (niski pomost, tłok cudzych łódek), wypływa najbliżej, jak się da, i przez 8 sekund świeci nad nią zielony słup, który widzi tylko jej właściciel. Drugi klik w tym czasie od razu wsadza, nawet gdy łódka stoi daleko.
- **Wsiada się prawym przyciskiem w dowolne miejsce łódki**, z dowolną rzeczą w ręce, także z wędką (`Boats.steps`). Obcego o zgodę pyta się pustą ręką albo klikając w siedzenie, żeby album czy mapa otwierały się też obok cudzej łódki. Przytrzymany przycisk nie wysadza i nie woła holownika. Kliknięcie łódką z paska obok własnej łódki też wsadza. Same z siebie wsadzają tylko wyścig, Szalupa i kapitan, który właśnie kogoś wpuścił.
- W płynie tam, gdzie patrzysz, S cofa, Shift wysadza na brzeg. Drugi gracz wsiada kliknięciem w łódkę: ktoś z załogi i znajomy od razu, obcy najpierw pyta kapitana (rozdział „Załoga”). Kliknięcie łódką na wodzie, a po chwili drugie, woła holownik do Portu (za połowę ryb). Tak samo wraca ktoś, kogo kolega zostawił na wyspie, na którą nie dopłynie żadna jego łódka. Gdy ktoś na pokładzie walczy z rybą, holownik, dzwon i droga do domu czekają, aż skończy. Kto zmienia łódkę, a ma na niej gości, najpierw wysadza ich na brzeg (`Boats`).
- **Kilka osób przy jednym pomoście.** Gdy miejsce przy pomoście jest zajęte, łódka wypływa w najbliższym wolnym, z którego da się odpłynąć, i nigdy w cudzej (`Slipway`). Kiedy ktoś odda swoją łódkę albo wyjdzie z gry, jego miejsce od razu jest wolne.
- **Powrót do gry** (`Ports`). Kto wyszedł z gry na własnej łódce, siedzi w niej tam, gdzie skończył. Pozostali z rybami w plecaku stają w najbliższym porcie, który już znają i z którego ich łódka odpłynie. Nikt nie trafia już na lodową wyspę, do której jeszcze nie dopłynął. Kto nie ma ryb, zaczyna w Porcie.
- **Nowa łódka od szkutnika przypływa sama** (`Delivery`). Gdy gracz zamknie okno, wynurza się przy najbliższym pomoście, na który może wpłynąć, a w osadzie przy jego miejscu. Napis „Wypróbuj ją!” mówi, gdzie czeka, a zielony słup to pokazuje. Tak samo, gdy ktoś wybierze inną ze swoich łódek.
- **Koniec mapy** (`Edge`). Na skraju morza prąd sam odwraca łódkę i wzrok kapitana, a napis „Koniec mapy!” mówi, w którą stronę są wyspy. Dawniej dziób stał w miejscu, dopóki gracz trzymał W, i wyglądało to, jakby gra się zacięła.
- **Klik zawsze należy do wędki.** Od rzutu do wyciągnięcia żyłki ręce nie sięgają niczego innego: ani cudzej łódki, ani zwierzaka, ani skrzyni na pomoście (`Hands`). Kto siedzi w łódce, nie może kliknąć żadnej innej łódki, więc da się rzucić także tuż obok sąsiada (`Boats.sits`).
- Łowi się z pokładu tak samo jak z brzegu. Łódka stoi, dopóki żyłka jest w wodzie.
- Szkutnik sprzedaje pięć ulepszeń: Napęd, Ładownia z lodem, Latarnia, Echosonda i Wyciągarka (`Upgrade.java`). Widać je na łódce i zostają po zmianie łódki na lepszą. Latarnia: mapa odkrywa się szerzej, o połowę na każdym poziomie (`Voyage.sight`). Echosonda: strzałka nad paskiem prowadzi do wielkiej ryby i dzwoni tym szybciej, im bliżej; sięga na 130 kratek za każdy poziom, a od drugiego mówi też, jaka to ryba (`Instruments`).
- **Chorągiewka na spławiku** (`Pennant`): z ośmiu większych łódek burta zasłania spławik, więc stoi na nim wysoka pomarańczowa chorągiewka. Widzi ją tylko ten, kto łowi. Kołysze się, gdy nic nie bierze, i nurkuje przy braniu. Pozostali widzą tam zwykły spławik.
- **Parowiec i Fregatę buduje się po kawałku** (`Keel`): kadłub, kocioł i komin albo kadłub, pokład, maszty i żagle. Każda część kosztuje tyle samo i zostaje na zawsze, a w oknie szkutnika widać, jak łódka rośnie. Z ostatnią częścią można wypływać. Zwykły gracz czeka przez to przed Fregatą na następny zakup najwyżej około pół godziny.

### Co umie tylko jedna łódka

Wszystko robi kapitan, pasażer niczego nie włączy, nawet gdy kapitan pozwala mu trzymać ster. Na skuterze, łodzi podwodnej i statku pirackim spacja należy do łódki, więc umiejętność „Zryw” jest tam pod klawiszem biegu (Ctrl). Linijka nad paskiem zawsze mówi, który klawisz co robi i za ile sekund znowu zadziała. Gdy żyłka jest w wodzie, spacja łódki nie działa.

- **Szybki start (Ponton).** Prawie od razu płynie całą prędkością, staje po jednej kratce i zawraca prawie w miejscu, w nieco ponad sekundę.
- **Skok przez falę (Skuter Wodny, `Leap`).** Spacja: skuter wylatuje trzy i pół kratki nad wodę i leci około 30 kratek do przodu, 1,6 raza szybciej niż zwykle, przez półtorej sekundy. W locie nic go nie hamuje, a po plusku zostaje mu 70% prędkości. Następny skok 5 sekund po poprzednim. Kto skacze bez przerwy, płynie średnio tak szybko jak Ścigacz. W locie skuter dalej zatrzymuje się na pomostach i brzegu, więc nie da się wskoczyć na ląd.
- **Turbo (Motorówka i Ścigacz, `Turbo`).** Trzeba płynąć prosto z pełną prędkością przez 3 sekundy. Nad paskiem zapełnia się wskaźnik, słychać coraz wyższe kliknięcia, a potem łódka płynie 1,35 raza szybciej i z rur lecą płomienie. Kończy je ostry skręt, uderzenie w coś albo puszczenie W. Małe poprawki kursu nie przeszkadzają.
- **Wioślarze (Smocza Łódź, `Rowers`).** Każda osoba oprócz kapitana dodaje 12% prędkości, pełna załoga 48%. Im więcej osób, tym szerzej chodzą wiosła. Rytm wybija bęben.
- **Sieć za burtą (Trawler, `Net`).** Gdy statek płynie szybciej niż jedna trzecia swojej prędkości, co 15–35 sekund wpada do sieci mała, tania ryba z tych wód, taka jak przy brzegu. Tylko gdy jest miejsce. To miły dodatek, a nie sposób na zarabianie: najwyżej około 8% tego, co ten sam gracz zarabia wędką (Wulkan 8%, Miasto 4%). `TraitTest` pilnuje, żeby było poniżej 10%.
- **Zanurzenie (Łódź Podwodna, `Dive`).** Spacja: w dół, spacja: w górę. Schodzi na 5,5 kratki, najdłużej na 25 sekund, potem wypływa sama. Sprawdza dno pod całą łodzią i na sekundę drogi przed nią, więc nad płycizną sama się podnosi, a gdzie jest za płytko, w ogóle nie zejdzie i mówi dlaczego. Pod wodą nikt się nie topi, wszystko dobrze widać, a wielkie ryby w promieniu 56 kratek widać w prawdziwych kolorach zamiast cienia (tylko dla tych, którzy są pod wodą, `Beast.divers`). Pod wodą się nie łowi i nie rzuca zanęty. Shift najpierw każe wypłynąć.
- **Salwa z armat (Statek Piracki, `Salute`).** Spacja: osiem armat strzela po kolei, raz z jednej burty, raz z drugiej, i nad wodą wybuchają fajerwerki. Widać je z daleka (do 240 kratek), nikomu nic nie robią. Następna salwa po 30 sekundach.

Zasady każdej z tych rzeczy są w osobnej, małej klasie bez Bukkit, a `Feats` pyta je co tick i pokazuje, co z tego wyszło: cząsteczki, dźwięki i napisy.

### Jak pływają i jak brzmią

Motorówki przy ruszaniu zadzierają dziób, przy pełnej prędkości lekko wychodzą z wody i mocno kładą się w zakręty, statki prawie wcale (`Trim`). Im szybciej, tym więcej piany i tym wyższy biały ogon za motorówką (`Wake`). Śruba, flaga i radar ruszają się same.

**Każda łódka ma swój głos** (`Engine`, pliki robi `resourcepack/lowisko_engines.py`):

| Głos | Łódki |
|---|---|
| Mały silnik przy rufie | Ponton |
| Wysoki warkot | Skuter Wodny |
| Mocny silnik | Motorówka, Ścigacz |
| Niskie dudnienie | Kuter, Trawler |
| Sapanie pary i chlupot kół | Parowiec |
| Szum śruby | Łódź Podwodna |
| Wiatr w żaglach i skrzypienie desek | Żaglówka, Fregata, Statek Piracki, Widmowy Okręt |

Tratwa, Łódź Wiosłowa i Smocza Łódź nie mają silnika. Pod każdą płynącą łódką słychać też wodę wzdłuż burty. Im szybciej, tym głośniej i wyżej, a w turbo i w skoku jeszcze wyżej (`Engine.pitch`). Załoga słyszy silnik razem ze sobą, inni od strony łódki, do 40 kratek. Gdy łódka stoi albo ktoś z niej łowi, silnik milczy, a na starcie wyścigu cicho warczy na luzie. Kto nie ma paczki, słyszy zamiast tego krótkie dźwięki z samej gry (`Rattle`).

**Licznik prędkości** (`Dial`, rysuje go `resourcepack/lowisko_dial.py`). Gdy łódka płynie, po prawej stronie paska z rzeczami stoi okrągły zegar z czerwoną wskazówką i liczbą węzłów. Widzi go kapitan i każdy na pokładzie, także w wyścigu i przy każdej wielkości okien. Przy zwykłej pełnej prędkości tej łódki wskazówka dochodzi prawie do czerwonego pola, a gdy łódka płynie jeszcze szybciej (turbo, skok, zryw), wchodzi na nie i liczba robi się złota. Zegar jest znakiem w czcionce, który wchodzi do linijki nad paskiem, więc nic nie kosztuje serwera. Bez paczki prędkość pisze sama linijka.

### U szkutnika

Okno szkutnika (`BoatWindow`) ma cztery zakładki: Łódki, Motorówki, Statki (`Boat.Kind`) i Dodatki, czyli ulepszenia. Na półce jest najwyżej dziewięć łódek. Okno samo otwiera się na najlepszej łódce, na którą już stać, a gdy na żadną nie stać, na tej, którą się pływa. Kto ma tylko tratwę, widzi od razu następną, czyli Łódź Wiosłową (`BoatWindow.first`). Przy każdej łódce widać duży obrazek, cenę i cztery liczby obok tych z obecnej łódki (`Specs`): prędkość w węzłach, taką samą jak na pasku podczas pływania, miejsca dla osób, ładownię i na ile wysp dopłynie. Zielone to więcej niż teraz, czerwone mniej, a od dwóch razy szybszej jest „×2,1” zamiast procentów. Pięć obrazków wysp (latarnia, koral, góra lodowa, wulkan, świątynia) mówi, dokąd dopłynie. Na dolnej tabliczce jest to, co umie tylko ona (`Trait`). Przy każdym ulepszeniu jest liczba: ile daje teraz i ile da następny poziom (`BoatWindow.gains`). Guzik „Maluj” jest szary, dopóki łódki nie masz.

Trzech łódek nie da się kupić. Stoją na półce jako cień z kłódką i jest przy nich napisane, jak je zdobyć (`Deed`):

| Łódka | Za co |
|---|---|
| Ścigacz | za złote medale we wszystkich wyścigach |
| Statek Piracki | za wszystkie 20 skarbów |
| Widmowy Okręt | za wszystkie miejsca na mapie |

### Malarz łódek

Guzik „Maluj” u szkutnika albo komenda `/lowisko maluj` otwiera malarza (`PaintWindow`). Zakładki u góry mówią, co się maluje: Kadłub, Paski oraz Żagiel albo Dach, zależnie od łódki. Kto dotknie farby, od razu widzi ją na dużym obrazku swojej łódki. Dopiero zielony guzik „Pomaluj” albo „Kup za…” maluje naprawdę. „Ze stoczni” zmywa farbę z całej łódki.

Farb jest 24 (`Paint`). Kupuje się je raz i działają na każdej łódce:

- za darmo: Śmietanka, Truskawka, Słoneczko, Zielony listek, Letnie niebo, Czekolada,
- za muszelki, od 300 (Marchewka) do 42 000 (Diament), razem 15 farb,
- do zdobycia: Błyskawica za to, co daje Ścigacza, Pirackie złoto za 20 skarbów, Zieleń duchów za to, co daje Widmowy Okręt.

Kolory zapisują się dla każdej łódki osobno (`Paintwork`, w zapisie gracza część `paintwork`). Widzą je wszyscy: na łódce w wodzie, na każdej jej części, na pasku i w sklepie. Zmiana działa od razu, także na łódce, która płynie albo stoi przy pomoście. Widmowego Okrętu nie da się pomalować, świeci własnym kolorem.

Co da się pomalować, mówi model łódki: `coat()` w `resourcepack/lowisko_boats*.py` maluje ściankę na szaro, a gra kładzie na to kolor gracza. Trzecia warstwa nazywa się „Żagiel”, gdy łódka ma część, która rusza się jak żagiel (`SAIL`), a w innym wypadku „Dach”.

### Czemu żadna nie jest najlepsza we wszystkim

Droższa łódka zawsze ma coś, czego nie ma tańsza, ale żadna nie wygrywa jednocześnie prędkością, miejscami i ładownią. Żadna nowa łódka nie otwiera wyspy wcześniej niż dawniej, a kto kupi sobie coś dla zabawy, dojdzie do następnej wyspy kilka minut później, nigdy wcześniej (`GrowthTest.aBoatForFunIsNoShortCut`):

| Kupuje dla zabawy | Następna łódka na drodze | Bez niej | Z nią |
|---|---|---|---|
| Ponton | Kuter | po 86 min | po 88 min |
| Smocza Łódź | Parowiec | po 185 min | po 192 min |
| Motorówka | Parowiec | po 185 min | po 191 min |
| Trawler | Fregata | po 343 min | po 359 min |

## Wyścigi

Przy każdej wyspie stoi na wodzie obok pomostu duża boja startowa z flagą. Kliknięcie w nią albo komenda `/lowisko wyscig` otwiera okno „Wyścigi” (`RaceWindow`). Ściga się samemu, na czas, więc nie trzeba na nikogo czekać. Naraz może płynąć dowolnie wielu graczy: każdy widzi tylko swoje bramki, a łódki się nie zderzają. Koledzy, którzy zaczną w tej samej chwili, stoją na starcie obok siebie (`Track.lane`), każdy tak samo daleko od pierwszej bramki.

Każdy płynie taką samą, pożyczoną Motorówką bez ulepszeń (`Races.BOAT`). Liczy się tylko to, jak się pływa. Własna łódka, ryby i ulepszenia czekają, a po wyścigu gracz wraca dokładnie tam, skąd zaczął, także do własnej łódki.

Trasy otwierają się po kolei (`RaceLock`): trzeba mieć łódkę na wody tej wyspy, znać wyspę i choć raz dopłynąć do mety poprzedniej trasy. Medal nie jest potrzebny. Kto ma już czas na jakiejś trasie, może na niej dalej pływać. Okno mówi, czego jeszcze brakuje.

| Trasa (`Track`) | Wyspa | Złoto | Srebro | Brąz | Muszelki: brąz / srebro / złoto |
|---|---|---|---|---|---|
| Pętla Latarnika | Port | 0:54,56 | 1:03,48 | 1:16,88 | 25 / 75 / 200 |
| Koralowy Slalom | Zatoka | 1:17,66 | 1:30,36 | 1:49,43 | 200 / 600 / 1 600 |
| Lodowa Rynna | Fiord | 1:04,46 | 1:15,00 | 1:30,83 | 600 / 1 800 / 4 800 |
| Ognista Paszcza | Wulkan | 1:20,52 | 1:33,69 | 1:53,46 | 1 750 / 5 250 / 14 000 |
| Taniec Wież | Zatopione Miasto | 0:51,26 | 0:59,64 | 1:12,23 | 4 500 / 13 500 / 36 000 |

Każda trasa ma 14 bramek. Najbliższa świeci mocno i ma wysokie światło, następna słabiej, a strzałka nad paskiem pokazuje, dokąd płynąć. Przy każdej bramce słychać dźwięk i widać, o ile jest się szybciej albo wolniej niż w swoim najlepszym przejeździe. Kto minie bramkę bokiem, od razu to widzi i może zawrócić, bramka liczy się z obu stron. Shift kończy wyścig bez żadnej straty.

Medale (`RaceMedal`) liczą się od czasu wzorcowego trasy (`Track.par`), który jest czasem prostego sternika z testu: złoto to 110 procent tego czasu, srebro 128, brąz 155. Muszelki za medal są tylko raz, więc na wyścigach nie da się zarabiać w kółko. Kto od razu zdobędzie złoto, dostaje nagrody za wszystkie trzy, razem około pięciu minut łowienia przy tej wyspie, i tę sumę pokazuje okno. Do tego raz dziennie jest nagroda za pierwszy ukończony wyścig (`RaceLog.daily`: 150, 1 200, 3 600, 10 500 albo 27 000), mniej więcej tyle, ile daje łowienie przez ten czas. Pięć złotych medali daje Ścigacza.

Duch (`RaceGhost`) to blada łódka, która powtarza najlepszy przejazd gracza. Widzi go tylko on, a wyłącza się go w oknie. Gdy duch wpływa w łódkę gracza, na chwilę znika, żeby nie zasłaniał drogi, a gdy płynie obok, widać go cały czas. W zapisie to około 600–900 liter na trasę.

„Najszybsi” to dziesięć najszybszych osób na każdej trasie (`RaceRecords`, plik `wyscigi.json`, zapis poza głównym wątkiem).

Gdy zmieni się prędkość Motorówki albo trasa, `TrackTest` pokaże nowy czas sternika. Wpisuje się go w `Track.par`, a medale przesuną się same. Ten sam test pilnuje, że na żadnej trasie sternik nie dotyka lądu i trafia we wszystkie bramki.

## Wędki

Okno wędkarza ma trzy zakładki: Wędki, Przynęta i Zanęta (`TackleWindow`). W zakładce „Wędki” leżą zawsze wszystkie 20, od patyka do nagród (`RodShelf`), więc od pierwszego dnia widać, do czego się dąży. Rama karty mówi, co to za wędka: złota jest w ręce, zielona już kupiona, niebieska następna, kłódka czeka na odkrycie wyspy. Wybrana jest duża na górze: szybkość, szczęście, kontrola, udźwig i moc, a zielony i czerwony kawałek paska to różnica do wędki w ręce.

Każda wyspa ma trzy swoje wędki (Port jeszcze Bambusową na start i patyk). Wędkarz na każdej wyspie sprzedaje wszystkie z tych, które gracz już odkrył. Każda oprócz pierwszych trzech ma własną moc (`Power.java`, liczy ją `Knack`). Droższa wędka zarabia u zwykłego gracza zawsze więcej niż tańsza z tej samej wyspy.

| Wędka | Wyspa | Cena | Szybkość / szczęście / kontrola | Siła | Moc |
|---|---|---|---|---|---|
| Portowa | Port | 1 200 | 20 / 10 / 10 | 22 | |
| Latarnika | Port | 2 000 | 15 / 10 / 15 | 22 | ryba dużo wcześniej mruga, zanim skoczy |
| Szczęściarza | Port | 2 600 | 15 / 20 / 5 | 22 | co siódma ryba jest co najmniej rzadka |
| Koralowa | Zatoka | 3 000 | 30 / 20 / 15 | 34 | mutacje dwa razy częściej |
| Podwójna | Zatoka | 3 600 | 30 / 20 / 15 | 34 | co trzecie branie to dwie ryby |
| Perłowa | Zatoka | 4 500 | 35 / 25 / 20 | 36 | idealny hol daje perłę wartą muszelki |
| Lodowa | Fiord | 11 000 | 35 / 30 / 20 | 46 | co 4 sekundy zamraża rybę na pasku, lodowe ryby cztery razy częściej |
| Wielorybnika | Fiord | 14 000 | 35 / 30 / 25 | 54 | wielkie ryby męczą się półtora raza szybciej, ciężkie ryby częściej |
| Magnetyczna | Fiord | 17 000 | 40 / 30 / 20 | 46 | co ósme branie to skrzynia |
| Magmowa | Wulkan | 40 000 | 45 / 35 / 25 | 58 | każda ryba warta 40% więcej |
| Obsydianowa | Wulkan | 48 000 | 40 / 35 / 35 | 58 | raz w holu ratuje rybę, rzadkie i lepsze warte 60% więcej |
| Burzowa | Wulkan | 58 000 | 50 / 40 / 25 | 60 | burza rośnie o 1 z każdą rybą i o 3 z idealnym holem, przy 9 następna ryba jest co najmniej epicka |
| Widmowa | Miasto | 140 000 | 50 / 45 / 30 | 70 | widmowe ryby ponad trzydzieści razy częściej |
| Syreny | Miasto | 165 000 | 60 / 50 / 30 | 70 | po rybie następna bierze dwa razy szybciej, co drugie branie to dwie ryby |
| Trójząb | Miasto | 200 000 | 55 / 50 / 35 | 74 | każda ryba warta połowę więcej, po idealnym holu drugie tyle |

Patyk na start ma 5 Siły, Bambusowa 10. Trzech nie da się kupić (84 i dwa razy 86 Siły):

- **Wędka Tęczowa** za cały album (120 ryb), co trzecia ryba ma mutację,
- **Wędka Tytana** za 10 rodzajów wielkich ryb, biorą same większe ryby,
- **Wędka Lewiatana** za 10 łusek Lewiatana, co trzecia ryba jest co najmniej epicka.

Liczby wędki nigdy nie idą w dół, bo ktoś już za nią zapłacił. Ile która zarabia, sprawdza się na udawanych graczach.

### Zadania i złote wędki

Każda wędka oprócz patyka i Bambusowej ma trzy zadania (`Mastery`): złowić nią 40 ryb, 2 epickie albo lepsze i zrobić to, do czego jest stworzona (na przykład 10 razy dwie ryby naraz Podwójną, 8 mutacji Koralową albo wielką rybę Wędką Wielorybnika). Liczy się morze przy jej wyspie, a wędki z nagród działają wszędzie. Za wszystkie trzy jest napis „Mistrzowska wędka!” i raz połowa nagrody za złoty medal wyścigu przy jej wyspie. Kto zrobi zadania wszystkich 18 wędek, ma tytuł **Mistrz Wędek**.

Mistrzowską wędkę można pozłocić w oknie wędek (`RodWindow`). Kosztuje to dziesięć razy tyle co wędka, a za wędkę z nagrody 3 000 000 muszelek, razem około 16 milionów. Złoto niczego nie ułatwia, widzą je wszyscy i można je zdjąć i założyć z powrotem. To cel na czas, gdy wszystko inne jest już kupione: pierwsza złota wędka wychodzi zwykłemu graczowi po około 6 godzinach, szesnasta po około 17.

### Przynęta

Przynętę kupuje się u wędkarza (zakładka „Przynęta”), za muszelki, po kolei. Nie zużywa się. Widać ją pod spławikiem na wędce, na wodzie i po kolorze plusku przy zarzucaniu (`Lure`).

| Przynęta | Cena | Krótsze czekanie na branie | Szczęście | Szansa na cięższe ryby | Siła |
|---|---|---|---|---|---|
| Kulka chleba | na start | 0% | 0% | 0% | 0 |
| Robak Zbyszek | 350 | +3% | +2% | +10% | +2 |
| Ser Śmierdziuszek | 3 200 | +6% | +4% | +20% | +4 |
| Krewetka Disco | 14 000 | +9% | +6% | +30% | +6 |
| Kiełbasa Kapitana | 52 000 | +12% | +8% | +40% | +8 |
| Pączek Neptuna | 180 000 | +15% | +10% | +50% | +10 |

To coś innego niż prezent od rybaka, który dostaje się codziennie na 30 brań (`Bait`), i niż zanęta, którą rzuca się na wodę. Wszystkie działają razem. Z przynętą droga do Zatopionego Miasta jest krótsza najwyżej o 10%, pilnuje tego `GrowthTest`.

## Siła

Jedna liczba mówi, czy dasz radę lepszej rybie (`Might`). Fiq: „żeby już taką zwykłą wędką się nie dało tak po prostu złapać tego” i „że to jest aż misja niemożliwa złapanie ich”. Widać ją w ekwipunku, przy każdej wędce i przynęcie, w oknie wielkich ryb i zanim ryba weźmie.

| Skąd Siła | Ile |
|---|---|
| wędka | od 5 (patyk) do 86 |
| przynęta | do +10 |
| Wyciągarka na łódce | +2 za poziom, najwyżej +8 |
| Miś Polarny na pokładzie | +6 |
| Łeb Rekina Młota | +2 / 3 / 4 |
| Spokojna Melisa na wodzie | +15 |
| Wielki Wir | +12 |
| koledzy przy tej samej wielkiej rybie | +6 za każdego, najwyżej +18 |

- **Małe ryby z paska** Siły nie potrzebują. Lepsze ryby potrzebują tyle, ile daje wędka z ich wód: legendarna 10 w Porcie, 34 w Zatoce, 46 we Fiordzie, 58 przy Wulkanie i 70 w Mieście, rzadsza trochę więcej, a rzadka trochę mniej.
- **Komu brakuje choć jednego punktu,** temu ryba pływa szybciej, krócej stoi i wolniej się męczy, a pole jest węższe. Im rzadsza ryba, tym mniej da się nadrobić ręką: gdy brakuje 8 punktów, zwykły gracz łapie rzadką prawie zawsze, legendarną co drugi raz, a najrzadszą prawie nigdy.
- **Jest też granica, za którą ręka nie pomoże.** Gdy brakuje 25 punktów (`Tussle.HOPELESS`), lepszej ryby nie wyciągnie nikt, choćby grał idealnie: męczy się wtedy gracz, a nie ona. Przy [wielkich rybach](#wielkie-ryby) wystarczy do tego 9 brakujących punktów (`Giant.HOPELESS`). Pilnują tego `TussleTest` i `GiantTest`, w których gra też ktoś, kto czyta każdy ruch głowy ryby.
- **Kto ma więcej, niż trzeba,** ma szersze pole.
- **Po przegranej** gra mówi jedną rzecz, która pomoże najbardziej: co, gdzie i za ile (`Advice`).

## Drzewko postaci

Gracz ma poziom, widać go na pasku doświadczenia. XP dostaje za ryby (im rzadsza, tym więcej), nowe gatunki, idealne hole, skrzynie, odkryte miejsca, ćwiartki mapy i wielkie ryby (`Practice`). Każdy poziom to jeden punkt do wydania w drzewku. Całe drzewko to 33 punkty, czyli poziom 34, dla zwykłego gracza ok. 9 godzin gry. Za poziomy powyżej są muszelki. Za mcoiny nie ma ani punktów, ani XP.

| Gałąź | Pierwsza | Druga | Trzecia | Szczyt |
|---|---|---|---|---|
| Walka | Pewny chwyt: pole na pasku szersze o 5, 10, 15% | Mocna żyłka: straty mniejsze o 12, 24, 36% | Szarpnięcie: raz w holu prawy przycisk, pasek skacze o 12, 20% | Błyskawiczne zacięcie: klik w 0,35 sekundy od brania i zwykła albo niezwykła ryba wyskakuje bez holu |
| Szczęście | Dobra zanęta: czekanie krótsze o 6, 12, 18% | Szczęśliwy haczyk: 5, 10, 15% szczęścia | Bystre oko: wykrzyknik w kolorze ryby | Ławica: średnio po co szóstym idealnym holu pięć ryb bierze od razu |
| Żegluga | Wiatr w plecy: łódki szybsze o 5, 10, 15% | Luneta: odsłania szerszy kawałek mapy | Zryw: spacja na łódce (na skuterze, łodzi podwodnej i statku pirackim Ctrl), 1,6 raza szybciej przez 3 albo 5 sekund, potem 20 sekund przerwy | Róg mórz: woła wielką rybę z tych wód, raz na 10 minut |
| Handel | Targowanie: rybak płaci więcej o 3, 6, 9% | Skarby z dna: średnio co 80., potem co 50. branie to skrzynia | Mewa zwiadowca: strzałka na łódce pokazuje, gdzie krążą ptaki | Złota Rybka: co setna ryba, jedno z trzech życzeń |

- Następna umiejętność otwiera się po pierwszym stopniu poprzedniej, szczyt po całej reszcie gałęzi, a korona po czterech szczytach. Koroną jest mały Lewiatan, który pływa przy łódce gracza (`Pet`, `Calf`) i nic nie ułatwia.
- W końcu można mieć wszystko, więc nie ma złych wyborów i nic nie trzeba cofać.
- Życzenia Złotej Rybki (`Wish`): muszelki, XP albo ryba, której brakuje w albumie na tych wodach.
- Kto grał przed drzewkiem, dostaje XP za to, co już zrobił (`Practice.before`).
- Drzewko leży w ekwipunku. Gdy są punkty do wydania, świeci i ma na sobie ich liczbę.
- Nazwy, opisy i liczby są w `Skill.java`, zasady w `Skills.java`, okno w `SkillWindow.java`, a jego obrazki robi `resourcepack/lowisko_skills.py`.

## Wielkie ryby

Dwanaście rodzajów (`Giant.java`), od Suma Olbrzyma do Lewiatana. Łowi się je tylko z łódki.

1. Pod wodą pływa duży cień, w ciemnych wodach świecący. Zarzuć spławik blisko niego.
2. Po napisie „WIELKA RYBA!” kliknij prawym.
   Zanim weźmie, gra mówi, ile ryba potrzebuje [Siły](#siła) i ile masz: „Dasz radę!”, „Będzie trudno!” albo „Masz za mało Siły!”. Do tej chwili można spokojnie wyciągnąć żyłkę.
3. Hol ma od 2 do 6 rund, pasek na górze pokazuje, ile zostało. Przez cały czas ryba ciągnie łódkę. Łódka z masztem albo kabiną przed nosem ustawia się przy tym prawą burtą do ryby (`Trim.view`), bo zza masztu i żagla kapitan Fregaty widziałby najwyżej piątą część Lewiatana. Po wygranej rundzie ryba skacze zawsze tam, gdzie jest wolna woda, więc nie wpada w skały (`Beast.around`, `Beast.steer`). Trzecia przegrana runda ją uwalnia. Kolega, który zarzuci wędkę obok i nic nie robi, niczego nie psuje: jego przegrane rundy liczą się dopiero, gdy wygra choć jedną.
4. W holu widać tylko cień i ciemny grzbiet, który tnie wodę. Prawdziwe kolory ryba pokazuje w skokach i na końcu, gdy leży przy łódce (`Beast`). Pod łódką płynie głębiej, a do holu, skoku i zdjęcia trzyma się od niej tak daleko, żeby grzbiet nie przebił dna, przy długich statkach dalej niż przy tratwie (`Clearance`).
5. Wielkiej ryby nikt nie zabiera, i na końcu widać dlaczego (`Finale`). Po ostatnim, najwyższym skoku podpływa do łódki, wystawia głowę przed oczy gracza i coś mówi („Uff, godny z Ciebie przeciwnik! Trzymaj trofeum, a ja płynę się zdrzemnąć w mule.”), każda co innego, a komuś, kto ją już zna, krócej. Potem z jej pyska wylatuje trofeum, błyska aparat, obok ryby zostaje karta (waga, muszelki, XP, ile brakuje do srebrnego trofeum), a ryba odpływa. Kto kliknie, ten przyspiesza, ale pierwsze pół sekundy słów zostaje zawsze. Za kolejne zdjęcie tego samego rodzaju jest 40% nagrody.

Pysk ryby staje zawsze przed oczami tego, kto pierwszy zaczął walkę, trochę na lewo, żeby po prawej zmieściła się karta, a ogon tam, gdzie nie wchodzi w żadną łódkę (`Clearance.before`). Tablica z boku znika na czas walki z lepszą i z wielką rybą, zdjęcia i tonięcia, bo zasłaniałaby napisy (`Panel.Sight`), i wraca sama. Gdy w tym miejscu stoi maszt albo latarnia łódki, pysk wychodzi obok (`Finale.aside`; co każda łódka zasłania z każdego miejsca, liczy `lowisko_boats_stands.py`, wiersze `views` w `miejsca.json`). Na wysokich statkach ryba wychodzi z wody wyżej, żeby było ją widać ponad burtą. Słowa (`Speech`) i karta (`Photo`) wiszą tak, żeby zmieściły się na ekranie także u kogoś, kto patrzy w dół na wodę, i widać je przez części łódki.

Płetwal i Lewiatan pływają po otwartym morzu, więc ich nagroda zależy od najdalszej wyspy, na której był gracz (`Giant.pays`). Lewiatan przypływa do Czarnej Otchłani o każdej pełnej godzinie i wpół do, na 8 minut. Zapowiedź jest 3 minuty wcześniej, raz na jego wizytę. Każdy, kto wygra z nim choć jedną rundę, dostaje łuskę. Ze słabym sprzętem nie da się go utrzymać: z Trójzębem, najlepszą przynętą i Wyciągarką ma się 90 Siły, a on potrzebuje 100.

| Ryba | Wody | Potrzebna Siła |
|---|---|---|
| Sum Olbrzym, Tuńczyk Błękitny | Port | 22, 24 |
| Królewska Manta, Rekin Młot | Zatoka | 36, 40 |
| Narwal, Orka | Fiord | 48, 54 |
| Lawowa Murena, Magmowy Rekin | Wulkan | 64, 68 |
| Wielka Kałamarnica, Megalodon | Miasto | 82, 86 |
| Płetwal Błękitny | otwarte morze | 66 |
| **Lewiatan** | Czarna Otchłań | **100** |

Z dobrą wędką z tych samych wód zwykły gracz wygrywa z nimi 9 do 10 razy na 10. Z wędką o wyspę słabszą i z patykiem nikt, choćby grał idealnie (`Giant.HOPELESS`), i widać to po kilku sekundach. **Lewiatan** jest prawie nie do złapania: ktoś z Trójzębem, Pączkiem i Wyciągarką nie ma szans, dopóki nie rzuci Spokojnej Melisy. Wtedy zwykły gracz sam wygrywa mniej więcej co drugi raz, bardzo dobry prawie zawsze, a w kilka osób jest łatwiej (`GiantTest`, tabela w `lowisko/build/rozwoj/wielkie.txt`).

## Trofea na łódce

Na łódce wiszą trofea, które widzi każdy, kto obok przepływa, i każde coś daje (`Trophy.java`). Jest ich 17: dwanaście z wielkich ryb i pięć czaszek.

- **Z wielkiej ryby** trofeum jest po wygranym holu. Zwykłe jest za pierwszą wygraną, srebrne za piątą, złote za piętnastą (`Grade`).
- **Czaszka** wisi czasem na haczyku zamiast ryby, tylko z dala od brzegu, na każdej wyspie inna. Pierwsza trafia się raz na 150 brań, następne raz na 300, a po 250 (potem 500) braniach bez czaszki jest na pewno (`Trophies`). Zwykła jest za jedną, srebrna za trzy, złota za siedem.

| Trofeum | Skąd | Co daje (zwykłe / srebrne / złote) |
|---|---|---|
| Głowa Suma | Sum Olbrzym | Miejsce w łódce +10 / 20 / 30% |
| Ogon Tuńczyka | Tuńczyk | Prędkość łódki +4 / 7 / 10% |
| Skrzydła Manty | Manta | Skręcanie +10 / 20 / 30% |
| Łeb Rekina Młota | Rekin Młot | Siła +2 / 3 / 4 |
| Róg Narwala | Narwal | Mutacje +15 / 30 / 50% |
| Łeb Orki | Orka | Szczęście na pokładzie +3 / 4 / 5% za każdą osobę |
| Łeb Lawowej Mureny | Murena | Szybsze branie +4 / 7 / 10% |
| Płonąca Płetwa | Rekin Żar | Cena ryb +4 / 7 / 10% |
| Macki Kałamarnicy | Kałamarnica | Dwie ryby naraz +4 / 7 / 10% |
| Szczęka Megalodona | Megalodon | Duże ryby +5 / 10 / 15% |
| Żebra Płetwala | Płetwal | Doświadczenie +8 / 14 / 20% |
| Czaszka Lewiatana | Lewiatan | Prędkość, szczęście, cena i cięższe ryby, każde +3 / 5 / 7% |
| Czaszka Pirata | wody koło Portu | Skrzynie z dna +0,7 / 1 / 1,4% |
| Koralowa Czaszka | wody koło Zatoki | Szybsze branie +3 / 5 / 7% |
| Czaszka Wikinga | wody koło Fiordu | Mocna żyłka +6 / 10 / 15% |
| Płonąca Czaszka | wody koło Wulkanu | Prędkość łódki +3 / 5 / 7% |
| Kryształowa Czaszka | wody koło Miasta | Szczęście +5 / 8 / 12% |

Miejsca na łódce znajduje i zapisuje w `trofea.json` skrypt `resourcepack/lowisko_trophies.py` (`Mount`). Większa łódka ma ich więcej:

| Łódka | Trofea | Zwierzaki |
|---|---|---|
| Tratwa, Łódź Wiosłowa, Ponton, Skuter Wodny | 1 | 1 |
| Żaglówka, Smocza Łódź, Motorówka, Ścigacz | 2 | 1 |
| Kuter | 2 | 2 |
| Parowiec, Trawler, Łódź Podwodna | 3 | 2 |
| Fregata, Widmowy Okręt | 4 | 2 |
| Statek Piracki | 5 | 2 |

Liczy się tylko to, co wisi na łódce, którą teraz masz. Nowe trofeum zajmuje wolne miejsce samo. Kto wygrał z wielkimi rybami, zanim były trofea, dostaje je przy pierwszym wejściu (`Trophies.before`).

### Okno „Moja łódka”

Łódka w ręce i lewy przycisk albo `/lowisko trofea`. Cztery zakładki: Trofea (`TrophyWindow`), Zwierzaki (`AnimalWindow`), Bonusy (`StatWindow`) i Załoga (`CrewWindow`, rozdział „Załoga”). Na górze są miejsca na łódce, na dole wszystko, co można zdobyć, także to, czego jeszcze nie ma, z napisem skąd. Klikasz trofeum, potem miejsce, i już wisi.

### Statystyki

Jest ich 14 (`Stat.java`): prędkość łódki, skręcanie, miejsce w łódce, szybsze branie, szczęście, szczęście na pokładzie, rzadkie odmiany, cięższe ryby, dwie ryby naraz, skrzynie z dna, cena ryb, doświadczenie, siła i mocna żyłka. Zakładka „Bonusy” pokazuje każdą razem z tym, skąd się bierze: wędka, przynęta, drzewko, ulepszenia łódki, trofea, zwierzaki i ulepszenia załogi (`Gains`). To dokładnie te liczby, którymi liczy gra. Procenty z różnych źródeł się dodają, tylko przy szybszym braniu każde następne skraca to, co zostało z poprzednich.

## Załoga

Kilka osób z jedną nazwą i jedną flagą. Wspólnie zbierają punkty i muszelki, a za nie kupują ulepszenia, które działają dla wszystkich. Kto ma załogę, nie zarabia przez nią dużo więcej: dwie osoby razem zwykle o 2 do 6%, pełna łódka o 7 do 16%. Dlatego nie ma rankingu załóg i nikt bez załogi nie zostaje w tyle.

- **Założenie** kosztuje 1 500 muszelek i trzeba mieć własną łódkę dla dwóch osób. Nazwę wpisuje się w okienku (`NameDialog`): 3 do 16 znaków, litery (też polskie), cyfry i pojedyncze spacje. Dwóch załóg o tej samej nazwie nie ma, także gdy różnią się tylko wielkością liter albo ogonkami, a brzydkie słowa nie przechodzą (`CrewName`). Zmienić ją można raz na tydzień.
- **Miejsca:** 4 na początku, z ulepszeniami do 12. Zaproszenie jest ważne 5 minut, dołączenie nic nie kosztuje. Kto sam odchodzi, do innej załogi wejdzie po 24 godzinach, a do tej samej od razu.
- **Role** (`Rank`): Kapitan, Bosman, Marynarz. Kapitan decyduje, komu wolno zapraszać, wyrzucać, kupować ulepszenia i zmieniać flagę (`Duty`). Na początku Bosman może to wszystko, a Marynarz nic z tego. Wpłacać może każdy. Gdy Kapitana nie ma 30 dni, dowodzenie przejmuje Bosman albo Marynarz, który niedawno grał.
- **Ostatnia osoba** może załogę rozwiązać. Skarbiec wtedy przepada, okno mówi to przed kliknięciem. Plik załogi zostaje w `zalogi/rozwiazane/`, więc właściciel serwera może ją oddać.

### Kto co może na łódce

Każdy ma własną tabelę dla swojej łódki (`Rights`, okno „Kto co może”). Kliknięcie zmienia odpowiedź.

| | Załoga | Znajomi | Obcy |
|---|---|---|---|
| Wejść na łódkę | tak | tak | pyta |
| Łowić z pokładu | tak | tak | tak |
| Trzymać ster | nie | nie | nigdy |

- **Pytanie.** Obcy klika łódkę, a kapitan dostaje dzwonek i napis na czacie z przyciskami „Wpuść” i „Nie”. Ma na to minutę. Po „Nie” ta osoba może zapytać znowu dopiero po 2 minutach (`Guests`).
- **Wysadzenie.** W oknie „Kto co może” widać wszystkich na łódce, przy każdym jest „Wysadź na brzeg”. Kto akurat walczy z rybą, ma jeszcze 30 sekund. Ląduje na najbliższym pomoście, ryby zostają z nim, a wrócić sam może po 10 minutach. Kapitan może się rozmyślić: na czacie dostaje „Wpuść znowu”.
- **Ster.** Kapitan zawsze wygrywa. Kolega steruje tylko, gdy kapitan mu pozwolił, siedzi na swoim miejscu i nie trzyma klawiszy, a nikt nie łowi.
- **Zarobki gościa.** Kto płynie cudzą łódką na wody, na które sam nie ma łódki, łowi tam ryby ze swojej najdalszej wyspy, a za wielką rybę dostaje tyle, ile jest warta u niego (`Voyage`, `Giant.pays`). Wcześniej nowa osoba zawieziona do Miasta zarabiała od razu 37 razy więcej niż w Porcie. Kto już odkrył wyspę, nic nie traci.

### Punkty, poziomy i Skarbiec

- **Punkty** daje każda ryba złowiona z dala od brzegu, także w pojedynkę: zwykła i niezwykła 1, rzadka 2, bardzo rzadka 3, epicka 5, legendarna 10, mityczna 25, pradawna 50, sekretna 100. Wyspa się nie liczy, więc nowa osoba pomaga prawie tak samo jak ktoś z Miasta. Pierwsze 100 punktów każdej osoby w ciągu dnia liczy się podwójnie (`Dues`).
- **Poziomów** jest 10: od 250, 700, 1 500, 2 800, 4 800, 7 500, 11 000, 16 000 i 22 000 punktów. Sam poziom nic nie daje, tylko otwiera ulepszenia.
- **Skarbiec:** wpłaca, kto chce i ile chce. Muszelek nie da się wyjąć, więc nie jest to droga, żeby oddać je koledze. Za mcoiny nic tu nie ma.

| Ulepszenie (`Perk`) | Stopnie | Cena w Skarbcu | Od poziomu | Kiedy działa |
|---|---|---|---|---|
| Więcej koi | 6, 8, 10, 12 osób | 3 000 / 25 000 / 150 000 / 400 000 | 2, 4, 6, 8 | zawsze |
| Wspólna ładownia | miejsce w łódce +10 / 20 / 30 / 40% | 2 000 / 30 000 / 250 000 / 700 000 | 1, 4, 7, 10 | zawsze |
| Szalupa | skok na łódkę kogoś z załogi co 20 / 12 / 6 minut | 40 000 / 250 000 / 700 000 | 4, 7, 10 | zawsze |
| Bandera | 12 / 18 / 24 znaki, na końcu złoty brzeg flagi | 3 000 / 50 000 / 400 000 | 2, 5, 9 | zawsze |
| Szanty | szczęście +3 / 5 / 7% za każdą osobę z załogi | 5 000 / 80 000 / 600 000 | 2, 5, 9 | razem |
| Zgrane wiosła | prędkość łódki +6 / 12 / 20% | 10 000 / 150 000 / 400 000 | 3, 6, 8 | razem |
| Nauka od starszych | doświadczenie +8 / 16 / 25% | 10 000 / 80 000 / 400 000 | 3, 5, 8 | razem |
| Wszyscy za linę | siła przy wielkich rybach +10 / 20 / 30% | 25 000 / 250 000 / 500 000 | 4, 7, 9 | razem |

- „Razem” znaczy: na łódce kogoś z załogi siedzą co najmniej dwie osoby z tej załogi. Kto przez 5 minut nic nie robi, przestaje się liczyć, więc drugie konto postawione na pokładzie nic nie daje.
- Na wszystko dwie osoby zbierają około 23 godzin, trzy około 16, a pierwsze ulepszenie jest po niecałej godzinie.
- **Szalupa** (`Skiff`) nie zastępuje drogi do rybaka: z rybami na morzu nie działa, a na wody, na które nie dopłynie własna łódka, nie zabiera. Nie skacze się też do pełnej łódki, pod wodę ani do kogoś na wyścigu.

### Flaga

Flaga załogi wisi na maszcie każdej łódki jej osób i widać ją z daleka. Ma kolor tła i pasów (po 16) i jeden z 24 znaków (`Banner`, `Dye`, `Emblem`). Znak sam jest jasny albo ciemny, zależnie od tła, a tło i pasy muszą się od siebie różnić, żeby flagę dało się rozpoznać. Miejsce na każdej łódce, wysokość drzewca i mała flaga, którą ona zastępuje, są w `flagi.json`. Model, znaki i obrazki okien robi `resourcepack/lowisko_crew.py`; nowych obrazków przedmiotów nie dodaje, bo w atlasie prawie nie ma już miejsca.

### Jak to jest zapisane

Każda załoga to jeden plik w `zalogi/` (`CrewStore`), a kto w niej jest, wie tylko ten plik. Wpłata zmienia dwa pliki: gracza i załogi. Dlatego obie strony pamiętają sumę wpłat od początku, zawsze najpierw zapisuje się gracz, a po awarii gra wyrównuje różnicę przy wejściu (`Roster.settle`). `CrewStoreTest` „wyłącza serwer” w ponad 500 najgorszych chwilach i sprawdza, że żadna muszelka nie zginęła ani się nie podwoiła.

Zasady są w czystych klasach `Crew`, `Roster`, `Rights`, `Guests`, `Skiff`, `Perks` i `Dues`, a z grą łączy je `Crews`.

## Zwierzaki

Zwierzak pływa z graczem na łódce, cieszy się ze złowionej ryby, schodzi z drogi, gdy zaczyna się walka, i daje bonus (`Animal.java`). Żeby popłynął, trzeba mu przywieźć rybę, na którą ma ochotę.

| Zwierzak | Gdzie | Co daje |
|---|---|---|
| Kotek | Port Latarnia | Szczęście +3% |
| Papużka | Koralowa Zatoka | Prędkość łódki +2% |
| Mała Foka | Lodowy Fiord | Szybsze branie +2% |
| Ognisty Lisek | Wulkaniczna Grota | Cena ryb +2% |
| Kruk | Zatopione Miasto | Skrzynie z dna +0,4% |
| **Piesek** | morze koło Portu | Szczęście +15%, Prędkość łódki +10% |
| **Wydra** | morze koło Zatoki | Szybsze branie +12%, Dwie ryby naraz +8% |
| **Miś Polarny** | morze koło Fiordu | Siła +6, Duże ryby +25% |
| **Kapibara** | morze koło Wulkanu | Doświadczenie +25%, Szczęście na pokładzie +5% |
| **Szop Pracz** | morze koło Miasta | Cena ryb +10%, Skrzynie z dna +1,2% |
| **Pelikan** | całe morze | Miejsce w łódce +40%, Skręcanie +25% |

1. **Pojawia się.** Na wyspie co 4 do 12 minut, w jednym z ośmiu miejsc, do których da się dojść z pomostu (`Haunt`). Woła dopiero kogoś, kto sprzedał już pierwszą rybę. Na morzu bardzo rzadko: liczy się tylko czas, gdy ktoś płynie po otwartym morzu, najpierw 30 minut spokoju, potem średnio raz na 3 godziny, a po 6 godzinach na pewno (`Stray.comes`). Dryfuje na beczce, skrzyni, tratwie z kłód, krze, kole albo muszli, 90 do 130 kratek przed łódką, i prowadzi do niego strzałka „Coś dryfuje”.
2. **Mówi, co chce zjeść.** Gdy gracz na niego spojrzy, otwiera się dymek z rybą, jej nazwą, wyspą i czasem (`Bubble`). Na wyspie to zwykła albo niezwykła ryba, na morzu rzadka i nigdy taka, która już leży w łódce. Zawsze z wód, które ten gracz zna i z których wróci swoją łódką w 4 minuty (`Stray.choose`).
3. **Czeka.** Na wyspie 10 minut od spojrzenia, na morzu 15, razem najwyżej pół godziny. Czas widać w dymku, na tablicy z boku i przy strzałce, a na mapie jest łapka. Na 2 minuty przed końcem przychodzi ostrzeżenie. Szukana ryba bierze częściej: raz na 6 brań, rzadka raz na 12 i tylko z dala od brzegu (`Companions.lures`). Złowiona dostaje gwiazdkę, więc nie sprzeda się przez pomyłkę.
4. **Je i wskakuje.** Gracz patrzy na niego i klika prawym. Ryba leci do zwierzaka, on ją zjada, cieszy się i skacze na swoje miejsce na łódce (`Treat`). Ryb, którym gracz sam dał gwiazdkę, zwierzak nie rusza.

Zwierzaka z wyspy może mieć każdy, kto przywiezie swoją rybę. Zwierzak z morza jest jeden: czeka na tego, kto pierwszy na niego spojrzał, i na wszystkich z jego łódki, a popłynie z tym, kto da mu rybę. Drugi taki sam zwierzak nic nie daje na łódce, jest na wymianę. Zwierzaki, które się minęły, nie zabierają niczego: wędka, ryby i czas zostają.

Na łódce zwierzak ma własny zwyczaj (`Habit`): kotek liże łapkę, papużka tańczy, foka kołysze się na brzuchu, szop myje monetę, piesek merda, kapibara drzemie. Lewy przycisk z wędką w ręce, gdy patrzy się na niego z bliska, go głaszcze: serduszka i jego głos (`Boats.pat`).

Modele robi `resourcepack/lowisko_animals.py` (plik `zwierzaki.json` mówi, jak się ruszają), dymek `resourcepack/lowisko_bubble.py`. Ruch i pozy są w `Poise` i `AnimalBody`.

## Wymiana

Gracze mogą wymieniać się zwierzakami, rybami i muszelkami. Mcoiny ani trofea nie biorą w tym udziału.

- **Zaproszenie:** `/lowisko wymiana` albo guzik „Wymiana” w zakładce ze zwierzakami otwiera listę graczy (`PartnerWindow`). Na lądzie wystarczy Shift i prawy przycisk na gracza. Druga osoba klika napis na czacie i ma na to minutę (`Barters`). Tę samą osobę można zaprosić dopiero, gdy poprzednie zaproszenie minie.
- **Okno:** po lewej jest to, co daję, po prawej to, co daje druga osoba, na dole wszystko, co mogę dać (`BarterWindow`). Najwyżej 8 rzeczy i dowolna liczba muszelek z każdej strony. Lewy przycisk na złotym guziku dodaje muszelki, prawy odejmuje.
- **Zgoda:** rzeczy zmieniają właściciela dopiero, gdy zgodzą się obie osoby, i to 3 sekundy później. Każda zmiana cofa obie zgody, a na zmienioną ofertę można się zgodzić dopiero po 2 sekundach, żeby nikt nie podmienił rzeczy w ostatniej chwili. Zamknięcie okna albo wyjście z gry kończy wymianę i nic się nie zmienia.
- **Zapis:** obie osoby są zapisywane razem (`JournalStore.save` dla dwóch), więc nic się nie podwoi ani nie zginie. W konsoli zostaje linijka „Wymiana: … daje …”.
- **Dzienny limit:** od innych można dostać jednego dnia najwyżej tyle muszelek (w rybach albo w muszelkach, ponad to, co się samemu dało), ile zarabia się przez mniej więcej pół godziny na najdalszej wyspie, którą się zna: Port 5 000, Zatoka 17 500, Fiord 40 000, Wulkan 90 000, Miasto 200 000 (`Allowance`). Limit na dany dzień ustala się przy pierwszym prezencie, więc łódka kupiona za prezent nie otwiera drogi do większego. Bez tego bogaty kolega mógłby przeskoczyć komuś pół gry. Zwierzaki się do limitu nie liczą, więc można je dawać w prezencie.

Zasady są w `Barter` bez niczego z Bukkit. `BarterTest` robi 400 losowych wymian i sprawdza, że po każdej jest dokładnie tyle samo zwierzaków, ryb i muszelek co przed nią.

## Kradzież ryb

Na głębinie, czyli ponad 200 kratek od wysp, można zaczepić wędką kogoś w innej łódce i wyrwać mu jedną rybę. Wybrał to Fiq 29.12: „Każdy na głębinie”.

1. **Zarzuć na kogoś.** Spławik, który trafi w gracza w innej łódce, zaczepia się o niego. Obie osoby to widzą i słyszą. Prawy przycisk szarpie, lewy puszcza, a po 5 sekundach żyłka puszcza sama. Żyłka leci najwyżej 12 kratek, więc trzeba podpłynąć blisko.
2. **Wypada ryba.** Jedna, losowa z plecaka i ładowni. Spada do wody tam, gdzie wędką dorzuci i złodziej, i właściciel (`Booty.falls`, a `BootyFallsTest` sprawdza to dla każdej pary łódek).
3. **Kto pierwszy?** Ryba pluska się 15 sekund w złotym kręgu i ma ją ten, czyj spławik pierwszy tam wpadnie, także ktoś trzeci. Złodziejowi na 2,5 sekundy plącze się żyłka, więc właściciel ma prawdziwą szansę. Znajomy, ktoś z załogi albo z łódki właściciela wyciąga rybę dla niego. Gdy nikt nie zdąży, ryba odpływa. Dopóki ryba jest w kręgu, żyłka tych dwóch osób nikogo nie zaczepia, więc zbyt długi rzut nie jest nową kradzieżą, a nowiny na środku ekranu (nowy poziom, album, zadania) czekają.
4. **Czarna flaga.** Przez 10 minut wisi na maszcie złodzieja, nad nim jest napis z czasem, a na mapie każdy widzi czaszkę. Wyjście z gry jej nie zdejmuje. Komu wisi, temu też można wyrwać rybę, i to bez własnej czarnej flagi.

Kradziona ryba jest warta połowę ceny. Nie liczy się do albumu, klasera ani rekordów, a jej wartość wchodzi w dzienny limit z „Wymiany”.

Bezpieczne są:

- ryby z gwiazdką i te odłożone dla zwierzaka albo na zamówienie w tawernie,
- wszyscy przy wyspach, w portach i w osadzie, do 60 kratek od przystani na obrzeżach, na wyścigach, do 50 kratek od eventu i przy Otchłani, gdy przypływa Lewiatan,
- znajomi, załoga (jeszcze 24 godziny po odejściu) i wszyscy w tej samej łódce,
- nowi gracze: kto nie dopłynął jeszcze do Zamarzniętego Fiordu, tego nikt nie zaczepi, ale on też nikogo,
- kto właśnie walczy z rybą, wymienia się z kimś albo jest pod wodą,
- kto przed chwilą stracił rybę: 15 minut spokoju, a z czarną flagą 2 minuty. Tę samą osobę można zaczepić raz na godzinę.

Gdy serwer się zatrzymuje, ryba z wody wraca do właściciela. W konsoli zostaje linijka „Kradzież: … wyrywa graczowi … rybę …”.

Zasady są w `Theft` i `Outlaws`, ryba w wodzie w `Booty` i `BootyAct`, napis nad złodziejem w `FlagSign`, a z grą łączy to `Thieves`. Krąg robi `resourcepack/lowisko_events.py`, czaszkę na fladze `lowisko_crew.py`, a znak na mapie `lowisko_map.py`.

## Eventy na morzu

Co pół godziny, kwadrans po pełnej i kwadrans przed pełną, na morzu dzieje się coś, na co warto popłynąć. Event trwa 8 minut i zawsze wypada z dala od godziny Lewiatana. Miejsc jest dziesięć, po dwa przy każdej wyspie, i na każde da się dopłynąć nawet tratwą z najbliższej przystani (najdłużej około 2 minut).

| Event | Co się dzieje | Goście (ryby tylko stąd) |
|---|---|---|
| Złota Ławica | ryby biorą po około pół sekundy, co ósma jest złota, co trzecie branie daje dwie ryby naraz | co czwarte branie |
| Tonący Galeon | co czwarte branie wyciąga dużą skrzynię z muszelkami (150–340 razy wartość wyspy) | co czwarte branie |
| Deszcz Gwiazd | spławik w kręgu światła gwiazdy: branie po niecałej sekundzie, ryba co najmniej epicka, a co trzecia legendarna, w dodatku cięższa | co czwarte branie |
| Wielki Wir | trzy wielkie ryby (łatwa, średnia i trudna) krążą 14–20 kratek od środka i wracają, dopóki wir trwa; kręci im się w głowach, więc każdy ma na nie o 12 [Siły](#siła) więcej; zwykłe ryby są cięższe | co czwarte branie |

- **Zapowiedź.** Dwie minuty wcześniej gracz dostaje jedną wiadomość: co, za ile, w którą stronę płynąć i jak daleko („Płyń na zachód, 110 kratek stąd, koło Portu Latarnia”), i słyszy róg. Wiadomość ma najwyżej dwie linijki, a co się na evencie robi, mówi podpowiedź przy pierwszym rzucie. Kto wejdzie do gry w trakcie, też się dowie. Wiadomość na końcu, z godziną następnego eventu, dostaje tylko ten, kto coś na nim złowił. W walce i na wyścigu nic nie przychodzi: wiadomość czeka na koniec i mówi wtedy, ile czasu zostało naprawdę (`Calls`, `Cheers.news`).
- **Kogo woła.** Tylko graczy, którzy znają już Koralową Zatokę i zdążą dopłynąć swoją łódką, zanim event się skończy (`Almanac.Entry.inTime`). Kto jest na miejscu, widzi i dostaje wszystko, także całkiem nowy. Wszystko wynika z zegara (`Almanac`, `Herald`), więc nic nie przychodzi dwa razy, także po restarcie serwera.
- **Jak trafić.** Gwiazdka na mapie morza, strzałka z odległością nad paskiem przedmiotów w łódce, a od 150 kratek pasek u góry: nazwa, ile zostało i „do mapy 9/15”.
- **Kto bierze udział.** Liczy się spławik, który wpadnie do wody najdalej 26 kratek od środka (`Almanac.REACH`), gdy event trwa.
- **Zapłata.** Ryby są z wód dookoła, ale ich cena jest jak na najdalszej wyspie, którą gracz zna. Dzięki temu event przy Porcie opłaca się też komuś z Miasta. Skrzynie i ryby przy wirze liczą się tak samo.
- **Butelka z mapą.** Po 15 punktach na jednym evencie gracz dostaje butelkę z mapą skarbu, raz na event. Ryba to 1 punkt, skrzynia 2, wielka ryba 4. Licznik jest zapisany: wyjście z gry i restart go nie zerują.

Event daje średnio od 2,3 raza (Miasto) do 2,8 raza (Fiord) tyle, co zwykłe łowienie przez te same 8 minut. Liczy to symulacja (`FeastSim`, wynik w `lowisko/build/rozwoj/eventy.txt`). Dla pojedynczej wędki bywa od 1,9 do 3,6 raza. Zwykłe 8 minut to około 700 muszelek w Porcie, 3 500 w Zatoce, 11 000 w Fiordzie, 35 000 przy Wulkanie i 100 000 w Mieście.

Zasady są w czystych klasach: `Feast` (brania, punkty, nagrody), `Herald` (komu co powiedzieć), `Notices` (teksty). `Occasions` łączy je z grą, `Whirl` prowadzi trzy ryby przy wirze.

### Ryby z eventów

Dwanaście gości, po trzech na każdy event: rzadki, epicki i legendarny. Biorą tylko podczas swojego eventu i mają własną stronę albumu. Rzeźby są w `resourcepack/lowisko_fish_goscie.py`.

| Event | Ryby |
| --- | --- |
| Złota Ławica | Rybka Sztabka, Rybka Skarbonka, Złoty Midas |
| Tonący Galeon | Rybka Pirat, Krab Armata, Rekin Korsarz |
| Deszcz Gwiazd | Rybka Kosmonauta, Meduza UFO, Księżycowy Wieloryb |
| Wielki Wir | Rybka Bączek, Konik Cyklon, Mała Charybda |

UFO, Bączek, Cyklon i Charybda zamiast machać ogonem kręcą się wokół własnej osi (`Species.spins`).

### Jak wyglądają eventy na morzu

Każdy event ma swoją scenę na wodzie. Zaczyna się dwie minuty wcześniej, kiedy morze dopiero się budzi, przez pierwsze pół minuty rośnie, a w ostatniej minucie ładnie się kończy i nic po niej nie zostaje. Wszyscy widzą to samo, także ktoś, kto dopłynie w połowie.

| Event | Z daleka | Przy łódce | Koniec |
|---|---|---|---|
| Złota Ławica | złoty słup światła, mewy, wielkie wyskoki | około 300 złotych rybek krążących spokojnie głęboko pod wodą, ryby skaczące długim łukiem, co 64 sekundy skacze ogromna Matka Ławicy | ryby schodzą w głąb, mewy odlatują |
| Tonący Galeon | płonące żagle, słup dymu, błyski wybuchów | piracki statek na 22 kratki tonie rufą w dół, z ładowni wypadają skrzynie, beczki i kufry, dzwoni dzwon, w połowie łamie się główny maszt | dziób staje pionowo i znika pod wodą w wirze piany |
| Deszcz Gwiazd | noc, świecąca galaktyka nad wodą, spadające gwiazdy | gwiazda wpada do wody co 6 sekund i zostawia świecący krąg; krąg na wodzie to dokładnie miejsce, w którym liczy się zarzut | galaktyka się zwija, wraca zwykła pora dnia |
| Wielki Wir | wysoki słup wody i mgły | prawdziwy lej w wodzie: 16 kratek szerokości i 6 głębokości, w nim kręcą się deski, beczki i skrzynie | lej się zamyka, woda się wyrównuje |

- **Dokąd trzeba dorzucić.** Dookoła ławicy, galeonu i wiru leży krąg boi (`Act.rim`). Liczy się spławik, który wpadnie do środka, a kto rzuci tuż za boje, czyta, ilu kratek zabrakło (`Notices.cast`). Deszcz Gwiazd boi nie ma, bo tam każda gwiazda zostawia własny krąg.
- **Skąd widać.** Całą scenę widać do 128 kratek (tyle pozwala serwer) i tylko tak daleko, jak gracz ma ustawioną odległość widzenia. Dalej, do 240 kratek, co chwilę błyska światło w kolorze eventu (`Beacon`).
- **Wir niesie łódki.** Z 19 kratek zaczyna lekko ciągnąć i obraca wokół leja, ale do dziury nie wpuszcza: łódka krąży około 9 kratek od środka. Tratwa zawsze może odpłynąć. Kto stoi i łowi, tego wir nie rusza, a spławik w leju płynie z wodą.
- **Lej jest tylko na ekranie.** Serwer wysyła wodę z lejem graczom bliżej niż 100 kratek, a w świecie nic się nie zmienia (`WhirlShow`, `Funnel`). Nie trzeba więc po nim niczego naprawiać, nawet po nagłym wyłączeniu serwera.
- **Noc jest osobno dla każdego gracza.** Zapada łagodnie w kilkanaście sekund przy zbliżaniu się do Deszczu Gwiazd i tak samo znika (`Climate.GWIAZDY`, `Mood`).

Ruch jest policzony w czystych klasach bez Bukkit (`Act` i `ShoalAct`, `WreckAct`, `StarsAct`, `WhirlAct`): z numeru eventu i sekundy wychodzi miejsce każdej rzeczy. `Cast` pokazuje je jako modele, `Crowd` rozdaje cząsteczki i dźwięki, a klasy `…Show` dokładają wybuchy, pluski i dzwon. Żaden event nie ma więcej niż 70 modeli. Dźwięki są z samego Minecrafta, więc paczka nie urosła o nowe nagrania.

Testy (`ActTest`, `FunnelTest`) pilnują, że: każdy model jest w paczce, scena nigdy nie ma ponad 70 rzeczy, nic nie przeskakuje, na końcu nie zostaje nic, świecący krąg leży tam, gdzie naprawdę liczy się gwiazda, a prąd wiru jest słabszy od tratwy.

## Mapa morza

Morze ma 1344 na 1344 kratki. Czerwone chorągiewki, które wychodzą spod chmur, to [przystanie na obrzeżach](#przystanie-na-obrzeżach).

Na początku całe morze jest pod chmurami. Chmury odsuwają się tam, gdzie gracz przepłynie, a z Latarnią na łódce szerzej. Znak „?” pokazuje, że w pobliżu coś jest. Za każde z 27 miejsc są muszelki, tak samo za 25, 50, 75 i 100% mapy (`Voyage`). Obrazek mapy powstaje z tego samego kodu co wyspy (`ChartArt`), więc po zmianie wyspy sam się zgadza.

Mapa wzięta do ręki jest duża, a z wędką w ręce mała kopia leży w drugiej dłoni. Widać na niej innych graczy, a z Echosondą także wielkie ryby. Komu mała mapa zasłania ekran, klika mapę w ekwipunku i mała znika, a następny klik ją przywraca (`Chart.small`). Gra pamięta to po wyjściu, a wskazówka jest w opisie mapy.

### Przystanie na obrzeżach

Wokół pięciu wysp jest 15 miejsc do zwiedzania, każde inne. Każde ma pomost z dwiema latarniami, przy którym można wysiąść i przywołać łódkę. Kto podpłynie na 40 kratek, widzi na ekranie nazwę i wskazówkę, raz na wejście do gry (`Chart.look`). Leżą na otwartym morzu, więc dopłynie tam każda łódka. Nie ma tam sprzedawców ani nagród, a do 27 miejsc z mapy i albumu się nie liczą. Do 60 kratek od przystani jest spokojnie (`Archipelago.calm`): nikt nikomu nie wyrwie ryby, a biorą takie ryby jak na otwartym morzu, bez dodatku z głębiny.

| Przystań | Gdzie (x, z) | Co tam jest |
|---|---|---|
| Brama Jaskółek | 183, 22 | skalny łuk ze ścieżką na górze, wejście po drabinie |
| Osada Żaglomistrzów | 210, 198 | trzy domki na palach z kolorowymi dachami |
| Laguna Pereł | 115, 365 | świecąca perła na dnie i punkt widokowy |
| Srebrna Kurtyna | −68, 463 | przejście za wodospadem |
| Schody Pływów | −259, 409 | świątynia, do ołtarza skacze się po pięciu filarach |
| Ostatni Rejs | −478, 478 | statek na skałach z bocianim gniazdem |
| Wąwóz Popiołu | −695, 452 | most linowy nad wąwozem |
| Kuźnia Kotwic | −852, 270 | dźwig, dymiący piec i wulkan z lawą |
| Bastion Przypływu | −874, 40 | fort z wieżami i blankami |
| Grota Przemytników | −881, −159 | jaskinia ze świecącymi pnączami i skarbczykiem |
| Zatopiona Dzwonnica | −791, −421 | wieża z dzwonem pośród kolumn |
| Kły Zimy | −557, −510 | lodowy łuk |
| Oko Północy | −315, −534 | wieża z miedzianym pierścieniem |
| Latarnia Mgielna | −110, −413 | latarnia morska i domek latarnika |
| Wiatrak na Klifie | 82, −191 | wiatrak z galerią |

Między przystaniami stoi 30 małych znaków: tratwy, rafy, światła, kości wieloryba, iglice i bramy. Prowadzą dookoła mapy albo z powrotem do wysp.

Dla kodu: `Archipelago` trzyma listę miejsc i ich skały, `Outpost` budynki, `SeaMarks` małe znaki. Każda przystań ma własny układ: `u` w poprzek toru wodnego (pomost po stronie ujemnej), `v` wzdłuż niego, `turn` obraca całość. Tor o szerokości 19 kratek jest zawsze głęboki i do masztów wolny, pilnuje tego `ArchipelagoTest`, razem z drogą od pomostu do każdej drabiny. Stada, wielkie ryby i zagubione zwierzaki omijają te miejsca (`Archipelago.busy`).

## Album i klaser

Album (`AlbumWindow`) leży w ekwipunku, a u kronikarza można go obejrzeć na wyspie. Ma dziewięć zakładek: pięć wysp, „Ryby z eventów”, „Wielkie i pradawne ryby” (`GiantsWindow`, na dole stoi sześć najrzadszych), odkryte miejsca (`PlacesWindow`) i skarby. Strony z rybami rysuje `PageWindow`.

**Klaser** to zbieranie każdej ryby w pięciu wersjach (`Version`): zwykłej, błyszczącej, lodowej, złotej i widmowej. Razem 132 ryby razy 5, czyli 660.

- **Karta ryby** ma na dole pięć małych klejnotów w kolorach wersji. Ciemny klejnot to wersja, której brakuje.
- **Kliknięcie w rybę** otwiera jej stronę (`SpeciesWindow`): pięć dużych obrazków (brakujące jako cienie), ile razy droższa jest wersja, rekord i gdzie ryba żyje albo podczas jakiego eventu bierze.
- **Prawa kolumna** liczy wersje na całej stronie. Gdy wszystkie ryby strony są w jednej wersji, na zakładce pojawia się klejnot w jej kolorze.
- **Złoty przycisk „Klaser”** pokazuje całość: wersje razy strony i nagrody (`KlaserWindow`).

Za każdą nową wersję są muszelki od razu i jedna linijka na czacie, a przy całkiem nowym gatunku jest w niej też jego zabawne zdanie. W Porcie za zwykłą wersję jest od 1 (zwykła ryba) do 100 (mityczna), razy to, ile razy droższa jest wersja, razy wartość najdalszej wyspy gracza. Do tego siedem progów (`Klaser.Step`), muszelki też razy wartość najdalszej wyspy:

| Wersje | Muszelki | Oprócz tego | Po ilu godzinach gry (połowa graczy) |
| --- | --- | --- | --- |
| 40 | 100 | | 0,4 |
| 100 | 300 | +3% szczęścia, tytuł Zbieracz Ryb | 2,1 |
| 180 | 600 | tytuł Łowca Okazów | 6 |
| 280 | 1 500 | tytuł Kolekcjoner | 12 |
| 400 | 4 000 | +5% szczęścia, tytuł Znawca Głębin | 24 |
| 520 | 8 000 | tytuł Kustosz Morza | 49 |
| 660 | 40 000 | tytuł **Mistrz Klasera** | 178 |

Godziny liczy `KlaserSim` podczas testów i zapisuje w `lowisko/build/rozwoj/klaser.txt`. Żeby ostatnie wersje w ogóle dało się złapać, znana już ryba czasem bierze w najczęstszej wersji, której graczowi brakuje: zwykła raz na 100 brań, mityczna raz na 3 (`Klaser.helps`). Gdy przez tyle samo ryb tego gatunku nie było nic nowego, następna złowiona na morzu jest nową wersją na pewno. Strona ryby mówi, ile najdalej zostało (`Klaser.left`). Przy brzegu to nie działa, bo tam nie ma mutacji.

Na każdej stronie albumu pisze, ile gatunków brakuje do następnej nagrody i jaka ona jest.

Strona gości płaci za 4, 8, 11 i 12 ryb, a pełna daje tytuł Kapitan Przygody. Najrzadsze ryby nie mają wersji, więc nie ma ich w klaserze. Ich strona płaci za 1, 3, 5 i 6 ryb, dwadzieścia razy więcej niż zwykła, a komplet daje tytuł Strażnik Pradawnych.

W zapisie gracza są dwa klucze: `klaser` (jakie wersje ma) i `klaserPaid` (za co już zapłacono). Drugi tylko rośnie, więc po uszkodzeniu pliku nic nie wypłaci się dwa razy. W zapisie sprzed klasera każda złowiona ryba liczy się jako zwykła wersja, a ryby leżące w siatce dodają swoje.

## Skarby

Na każdej wyspie zakopanych jest 12 skrzyń (`Spot.java`, razem 60 miejsc). Znajdzie je tylko ten, kto ma mapę skarbu.

- **Skąd mapa:** z butelki wyłowionej na evencie (`Treasures.bottle`) albo od Pirata. Naraz można mieć trzy; czwarta od razu zamienia się w muszelki. Mapa prowadzi na wyspę, którą gracz już zna, najpierw tam, gdzie brakuje mu skarbów.
- **Jak wygląda:** stary pergamin, kawałek wyspy 64 × 64 kratki, brzeg, drzewa, domy, czerwony krzyżyk i kropki od czegoś, co łatwo rozpoznać (sprzedawca, przystań, ciekawe miejsce). Obrazek rysuje się raz po starcie, poza głównym wątkiem (`Survey`, `Trail`, `TreasureArt`). Miejsca pod dachem i w grocie mapa pokazuje bez dachu.
- **Jak się jej używa:** leży w tym samym miejscu paska co mapa morza (3). Prawy przycisk przekłada kartki. Niebieska strzałka to gracz, a gdy jest poza kartką, czerwona strzałka przy brzegu pokazuje kierunek. Nad paskiem widać „Zimno”, „Ciepło” (do 32 kratek), „Gorąco!” (do 12), a na miejscu „Kop!”.
- **Kopanie:** do 2,5 kratki od krzyżyka sześć kliknięć mapą. Dziura, ziemia i skrzynia to modele, bloków świata nikt nie rusza (`DigShow`). Widzą to wszyscy obok, a zawartość dostaje tylko kopiący, od razu przy ostatnim uderzeniu, więc wyjście z gry niczego nie zabiera.
- **W skrzyni** (`Loot.java`, liczby dla Portu, dalej razy wartość najdalszej wyspy gracza): 900 muszelek ± 15% (około 7 minut łowienia), 150 XP i w 60% jeden z brakujących skarbów wyspy (jeszcze 100 XP). Po dwóch skrzyniach bez skarbu trzecia ma go na pewno. Gdy wyspa jest już wybrana, muszelek jest o 60% więcej.

Skarbów jest 20, po cztery na wyspę (`Relic.java`). Kolekcję otwiera `/lowisko skarby`, przycisk u Pirata i ostatnia zakładka albumu. Cztery z jednej wyspy dają 1 500, a wszystkie 8 000 muszelek (też razy wartość wyspy), Statek Piracki i tytuł **Łowca Skarbów**, który tablica pokazuje na otwartym morzu. Kto miał wszystkie, zanim był statek, dostaje go przy następnym wejściu na łowisko (`Loot.ship`).

**Pirat** (postać `lowisko/pirat`, `resourcepack/npc/lowisko.py`) stoi na Tratwie Piratów za Koralową Zatoką. Mapa kosztuje u niego 3 000 razy wartość najdalszej wyspy, dużo więcej, niż przeciętnie jest w skrzyni, więc na samym kupowaniu nie da się zarobić. Za mcoiny nic tu nie ma.

## Korona Piratów

Nosi ją ten, kto ma teraz najwięcej muszelek, także spośród graczy, których nie ma na serwerze (`Fortune.java`). Jeśli najbogatszy jest na serwerze, złota korona z czaszką kręci się nad jego nickiem w grze i w hubie; w innych grach jej nie ma (`Crown.java`). On sam jej nie widzi, bo zasłaniałaby mu obraz.

- Żeby ją przejąć, trzeba mieć o 2% więcej niż obecny właściciel. Poniżej 500 muszelek korony nie ma nikt.
- O zmianie dowiadują się wszyscy w hubie i w grze, najwyżej raz na 10 minut. Dopóki gra jest w budowie, piszemy tylko do tych, którzy mogą do niej wejść.
- Kto ją nosi i ile brakuje, pisze u Pirata.
- Lista (najwyżej 100 osób) jest w `plugins/MchostingLowisko/korona.json`. Ktoś, kto grał przed tą zmianą, trafia na nią przy pierwszym wejściu do gry.

## Osada i dom z akwarium

Każdy gracz ma własny dom na morzu, a w nim akwarium. Ryby wpuszczone za szybę pływają naprawdę, a turyści płacą za oglądanie ich, trochę też wtedy, gdy gracza nie ma. Inni mogą przyjść i wszystko obejrzeć.

**Jak się tam dostać**

- **Portal „Osada graczy” na pomoście w Porcie** (`Portals`, `Doorway`). Wchodzi się w niego i stoi się przed własnym domem. Kto nie ma jeszcze domu, staje przed działką, na której może go postawić.
- „Powrót do domu” na pasku (klawisz 5): przytrzymany prawy przycisk zabiera do domu z każdego miejsca na morzu. Przed własnym domem ten sam klik otwiera okno „Mój dom”.
- Gospodarz osady stoi przy pomoście na każdej wyspie i na rynku osady (`Market.HOSTS`). Jego okno „Mój dom” ma po prawej przycisk z domkiem.
- Komenda `/lowisko dom`, a w osadzie portal „Mój dom” na rynku.
- `/lowisko odwiedz` albo przycisk „Odwiedź”: lista domów, znajomi na początku w złotych ramkach. Jedno kliknięcie i stoisz przed domem tego gracza. Gość tylko ogląda: po kliknięciu w cudze akwarium widzi, jakie ryby w nim pływają i ile zarabiają (`GuestWindow`).
- `/lowisko rynek`: prosto na rynek osady, tam gdzie wszyscy się spotykają.

**Jak stamtąd wyjść**

- Portal „Do portu” na rynku, zaraz obok miejsca, w którym się staje.
- Łódką spod domu: kto przepłynie za tablicę „MORZE”, jest na otwartym morzu koło Portu.
- `/lowisko port` albo przycisk z drzwiami „Wróć do portu” w oknie „Mój dom”. Działa z każdego miejsca osady, a przy pierwszej wizycie gra sama to podpowiada na czacie (`Homes.wayOut`).

**Osada** (`Lagoon`, `Plot`)

- Miasteczko na ciepłej lagunie daleko na wschód od starego morza: 50 działek w dwóch rzędach, a w środku port i rynek. 16 domów stoi przy samym porcie, 34 przy drugiej, zewnętrznej ulicy na palach. Pierwsza osada ma środek w x=4096, z=0, każda następna jest 640 kratek dalej. Gdy zabraknie miejsca, otwiera się sama, więc zmieści się każdy.
- Rynek (`Square`, `Serpent`): fontanna z kamiennym Lewiatanem, stragany wszystkich sprzedawców, tawerna, ognisko, dwie tablice (`Boards`: na lewej na zmianę pięć najlepszych akwariów osady, wspólny połów tygodnia i wielkie chwile, na prawej następny event). Pośrodku stoi drogowskaz z pięcioma strzałkami (`Signs.ARROWS`). Na każdej ławce, stołku i pniu można usiąść prawym przyciskiem (`Benches`), jest ponad 100 miejsc. Po osadzie chodzi się o 30% szybciej, bo jest duża.
- Na rogach (`Corners`) są cztery miejsca na spacer: latarnia, ogród, wrak i plaża.
- Na wolnej działce stoi jedna z pięciu małych scenek (`Vacant`), żeby osada z kilkoma domami nie była pusta. W osadzie, w której nikogo nie ma, nic nie działa i nic nie obciąża serwera.
- Kto wpadnie do wody, z której nie da się wyjść, staje na najbliższym suchym miejscu, za domami na pomoście najbliższego domu (`Edge`, `Homes.jetty`).
- Łowi się tam ryby z Portu. Stare morze się nie zmieniło.

**Działki** (`PlotPool`, `PlotBook`, okna `PlotsWindow` i `PlotWindow`)

- **Kto ma dom, ma swoją działkę na stałe**, także gdy nie gra. Jego dom stoi, świeci i zarabia u niego dalej. Zwalnia się dopiero po 30 dniach bez wejścia do gry (`PlotPool.LAPSE`), a sam dom, ryby i skarby zostają wtedy zapisane i stają na nowej działce, gdy gracz wróci.
- **Zamieszkać można na każdej wolnej działce.** „Odwiedź”, a potem „Działki” pokazuje mapkę osady i numery wolnych. Kliknięty numer stawia gracza przed tą działką, a tam wystarczy kliknąć tabliczkę. Można też po prostu przejść się ulicą i kliknąć tabliczkę tam, gdzie się podoba.
- Przeprowadzka jest za darmo, raz na 10 minut (`Homes.REST`). Dom razem z rybami i skarbami buduje się od nowa na oczach właściciela, a stara działka jest od razu wolna.
- Kto nie ma jeszcze domu, dostaje działkę tylko na próbę: obok znajomego, a jak go tam nie ma, to blisko rynku i łódki. Trzy minuty po wyjściu z gry (`Homes.STAY`) wraca ona do puli.
- Kto gdzie mieszka, leży w `plugins/MchostingLowisko/dzialki.json`. Pełny reset kasuje ten plik (`ResetPlan`).

**Łódki w osadzie** (`Marina`, `Berth`, `Moorings`, `Pilot`)

- Każdy z 34 domów w drugim rzędzie ma z tyłu własny pomost, a przy nim swoją łódkę. 16 domów przy porcie ma swoje miejsca w basenie, te z najkrótszą drogą do domu. W basenie jest jeszcze 38 miejsc dla gości.
- **Wsiadasz i trzymasz W.** Kilka długości łódki dalej wisi tablica „MORZE” (`Lanes`, 17,3 kratki od pomostu, `Berth.LINE`), a za nią łódka jest już na otwartym morzu koło Portu, dziobem w stronę wysp. Płynie dalej z tą samą prędkością. Obok wiszą dwie mniejsze tablice, bo żagiel zasłania środkową.
- Kto się rozmyśli, naciska Shift: cała załoga stoi pod domem, a łódka sama wraca na swoje miejsce (`Pilot.back`). Tak samo wraca łódka, z której wyszedł kapitan.
- Kliknięcie łódki na pasku z dowolnego miejsca w osadzie przenosi na brzeg przy własnym miejscu, a kliknięcie łódki wsadza do niej.

**Dziesięć etapów** (`Stage`, wygląd w `Hut`, `Manor` i `Palace`)

| Etap | Cena | Ryby | Skarby | Zarabia bez gracza | Zwykły gracz ma go po |
|---|---|---|---|---|---|
| 1. Szopa na palach | 900 | 3 | 1 | 1 h | 0,7 h |
| 2. Chata rybaka | 5 000 | 5 | 2 | 1 h 10 min | 1,8 h |
| 3. Domek z werandą | 12 000 | 7 | 3 | 1 h 20 min | 3 h |
| 4. Dom na dwa piętra | 30 000 | 9 | 4 | 1 h 30 min | 3,8 h |
| 5. Dom z wielką szybą | 70 000 | 12 | 6 | 1 h 40 min | 5,7 h |
| 6. Dwór z wieżą | 150 000 | 15 | 8 | 1 h 55 min | 8,2 h |
| 7. Rezydencja z wysokim akwarium | 300 000 | 18 | 10 | 2 h 10 min | 8,5 h |
| 8. Willa nad rafą | 500 000 | 22 | 13 | 2 h 25 min | 9,2 h |
| 9. Zamek na wodzie | 800 000 | 26 | 16 | 2 h 40 min | 10,1 h |
| 10. Pałac na wodzie | 1 200 000 | 30 | 20 | 3 h | 11,4 h |

Dom buduje się na oczach gracza w cztery i pół sekundy, od dołu do góry, z kurzem i stukaniem (`Mason`). **Do każdego da się wejść**, a ryby widać także od środka. Im wyższy etap, tym więcej jest w domu: stół, łóżko, regały, ława przed akwarium, od etapu 4 schody na piętro i balkon (`Winding`, `HouseTest` sprawdza, że da się tam dojść). Czas w ostatniej kolumnie policzyła próba `HomeSim` na zwykłym graczu, który kupuje też wędki i łódki. Wynik zapisuje się w `lowisko/build/rozwoj/dom.txt`.

**Akwarium** (`Aquarium`, `Tank`, `TankShow`, okno `TankWindow`)

- Kliknij szybę własnego domu (także z ulicy, do 14 kratek, `Knock`) albo przycisk „Akwarium”. Z domkiem albo dzwonem w ręce szyba nie reaguje, bo te rzeczy robią to, co mają napisane. Po lewej ryby z plecaka, po prawej woda, kliknięcie przenosi rybę. Przycisk „Najlepsze” sam wybiera te, które razem zarabiają najwięcej.
- Ryba zarabia na sekundę: zwykła 0,10, niezwykła 0,15, rzadka 0,23, epicka 0,35, legendarna 0,52, mityczna 0,80 muszelki. Ryby z dalszych wysp dają do 60% więcej, mutacje od 20% (Błyszcząca) do 80% (Widmowa) więcej. Pełny pałac daje zwykle od 8 do 20 muszelek na sekundę.
- To od 7 do 25% tego, co ten sam gracz zarabia łowieniem. Łowienie ma zostać najważniejsze, pilnuje tego `HomeSimTest`.
- Kto zostawi włączoną grę i odejdzie, zarabia tak samo, jakby wyszedł: najwyżej przez tyle, ile dom zbiera bez niego (`Aquarium.earn`).
- Najcenniejsza ryba pływa zawsze tuż za szybą na wysokości oczu, a rzadkie są większe.
- Po powrocie do gry: „Twoje rybki zarobiły …”.

**Turyści** (`Sightseers`, `Tourists`, `Terrace`, `Walkway`)

- Dwanaście postaci (`Tourist`, skórki i rzeczy w `resourcepack/lowisko_tourists.py`): marynarz, babcia, nurek, chłopiec z balonem… Wychodzą z portalu, spacerują po rynku, stają przed akwariami, komentują ryby po imieniu i wracają do portu.
- **Im więcej zarabiają ryby w domu, tym więcej osób przed nim stoi**: jedna od pierwszej ryby, dwie od 0,7 muszelki na sekundę, trzy od 2, cztery od 5, pięć od 12, sześć od 25, siedem od 50, osiem od 90 (`Sightseers.GUESTS`).
- Zarobek akwarium to ich bilety. Nad głową turysty, który zapłacił, wylatuje „+28 muszelek”, i to są dokładnie te muszelki, które dom i tak by zarobił. Na tabliczce przed domem pisze, ile osób teraz patrzy.
- Kliknięty odwraca się i mówi coś śmiesznego.
- **Żeby nie obciążali gry:** w osadzie jest ich najwyżej 40, niezależnie od liczby domów, a po rynku spaceruje najwyżej 8. Gracz widzi najbliższych szesnastu, do 44 kratek. Gdzie nikogo nie ma, nikt nie chodzi. Drogi po ulicach są policzone raz (`Paths`, `Walkway`).

**Skarby** gracza stoją na postumentach w domu. Na tabliczce przed domem widać, czyj jest, ile ma ryb i ile zarabia.

**Dużo domów naraz.** Całe akwarium (wszystkie ryby, szyba i skarby) widzi tylko ten, kto stoi do 30 kratek od niego. Do 64 kratek widać dziesięć ryb, które ruszają się rzadziej, a dalej sam dom (`TankShow`). Łódka przy pomoście tylko lekko się kołysze i wysyła to raz na sekundę. Co stoi na działce, jest zapisane w kawałkach świata (`Yard`), więc po restarcie gra nie musi sprawdzać osady klocek po klocku. Dlatego po każdej zmianie wyglądu domu albo wolnej działki trzeba podnieść `House.LOOK`; pilnuje tego `HouseTest`.

## Zamówienia w tawernie

Na rynku każdej osady, za ladą tawerny, stoi Karczmarz (postać `lowisko/karczmarz`, `resourcepack/npc/lowisko.py`). Codziennie prosi o ryby na trzy dania. Zasady są w `Tavern.java`, dania w `Dish.java`, okno to `TavernWindow`, a resztę robi `Innkeeper`.

| Danie | Co przynieść | Napiwek | XP |
|---|---|---|---|
| 1. Coś dla wszystkich (Zupa rybna, Gulasz rybaka…) | 5 dowolnych ryb z jednej wyspy | 20% | 40 |
| 2. Jedna wybrana ryba („Leszcz z patelni”) | 2 zwykłe albo 1 niezwykła tego gatunku, z tej samej wyspy | 25% | 50 |
| 3. Trudne, jedno z czterech | 3 ryby od rzadkiej do epickiej, 1 epicka albo bardzo rzadka, 1 ryba o wadze Wielka albo cięższa, albo 1 ryba z mutacją | 35% | 80 |

Napiwek to część nagrody za złoto w wyścigu przy najdalszej wyspie, jaką gracz zna (`Track.prize`). Trzy dania razem dają 400 muszelek komuś, kto zna tylko Port, 9 600 komuś z Fiordu i 72 000 komuś z Zatopionego Miasta. To około 8 minut łowienia ekstra, więc warto, ale łowienia nie zastąpi (`TavernTest`). Za same ryby Karczmarz płaci tyle, co rybak.

- **Zamówienia przychodzą same**, gdy gracz skończy pierwsze zadania, a potem codziennie o 5 rano. Gracze, którzy znają te same wyspy, mają takie same zamówienia, więc mogą sobie pomagać.
- **Dwa pierwsze dania** są zawsze z wyspy, którą gracz już zna, ale nie z najdalszej. Dzięki temu jest po co wracać na stare wody. Ryba z drugiego dania bierze wtedy częściej (co trzecia ryba tej rzadkości jest właśnie nią), ale rzadkości nikt nie zmienia.
- **Ryby na dania czekają na pokładzie.** Ryba, której brakuje do dania, dostaje znaczek garnka i rybak jej nie kupi, także ta, która leżała na pokładzie, zanim przyszły zamówienia. Kliknięcie w oknie rybaka zdejmuje znaczek. Ryb z gwiazdką Karczmarz nie rusza, tylko ryby z mutacją bierze także z gwiazdką, bo każda taka ją ma.
- **Oddaje się je przy ladzie**: guzikiem wszystkie gotowe dania naraz albo klikając jedno. Ryby lecą do garnka, a Karczmarz próbuje zupy (`Potluck`). Okno otwiera też `/lowisko tawerna`, a niebieski guzik prowadzi do lady (z rybami tylko z wyspy albo z osady, tak jak na rynek).
- **Pieczątki:** każde danie to jedna. Dziewięć to mapa skarbu, czyli trzy pełne dni. Kto ma już trzy mapy, dostanie ją, gdy zrobi miejsce. Pieczątki nigdy nie przepadają, przepadają tylko niezrobione dania z wczoraj.
- Tablica z boku pokazuje „Tawerna 1/3”, a gdy na pokładzie jest wszystko na jakieś danie, „Do tawerny!”.

Za mcoiny nic tu nie ma. W zapisie gracza wszystko jest pod kluczem `tavern`, a znaczek garnka to `ordered` przy rybie.

## Razem, choć o różnych godzinach

Znajomi rzadko grają w tej samej chwili, więc dwie rzeczy łączą ich także wtedy, gdy się mijają. Prowadzi je `Gazette`, zapis leży w `kronika.json` i `polow.json`, poza głównym wątkiem.

- **Kronika** (`Chronicle`). Gra zapamiętuje na dwa tygodnie wielkie chwile wszystkich: nową wyspę, dom, wielką rybę, rekord wyścigu, ryby od legendarnej wzwyż i Potwory. Kogo nie było co najmniej 6 godzin, ten po wejściu czyta do trzech najważniejszych, które zrobili inni.
- **Połów tygodnia** (`Together`). Od poniedziałku wszyscy łowią na jeden wspólny cel. Każda ryba liczy się raz, więc nowa osoba pomaga tak samo jak ktoś z najlepszą wędką. Cel zależy od tego, ile osób łowiło w zeszłym tygodniu i ile złowiło, od 150 do 300 ryb na osobę. Kto złowił choć 20 ryb, dostaje po osiągnięciu celu 40% nagrody za złoty medal wyścigu przy swojej najdalszej wyspie, także gdy akurat go nie było.

## Spokojny czat

Zwykła godzina gry to około 4 linijek na czacie (`Calls`, `Cheers`). Napisy czekają, aż gracz przeczyta kartę ryby, i nigdy nie nakładają się na siebie. Rada po przegranej ma najwyżej dwie linijki, bo trzecia weszłaby na podpowiedź nad paskiem (`AdviceTest`). W walce i na wyścigu nic nie trąbi, a wiadomości, o które gracz nie prosił (event, Lewiatan, cudza wielka ryba), czekają do końca, bo czat leży na pasku z rybą (`Cheers.news`). Po sprzedaży muszelki odliczają się na oczach gracza (`Tally`), a na końcu widać najcenniejszą rybę.

## Sprzedawcy i okna

W Porcie Latarnia cała piątka (Rybak, Wędkarz, Kronikarz, a na poszerzonym pomoście Szkutnik i Gospodarz) ma jednakowo zbudowane stoiska w swoich kolorach (`Booth`). Nad stoiskiem wisi emblemat (`Signs`), nad postacią nazwa, a dach wisi na tylnej ścianie, bez słupków z przodu. `PortViewTest` pilnuje, że z pomostu i z placu każdy napis widać w całości. Zmiana wyglądu portu nie potrzebuje nowego świata: `Refit` przy starcie poprawia same kawałki portu, wystarczy podnieść `Refit.LOOK`. Portal do osady stoi prosto na środku końca pomostu (`Portals.PIER`), a nowi gracze zaczynają obok niego, po północnej stronie, gdzie nic nie przeszkadza w pierwszym rzucie. Wielka złota strzałka samouczka wisi nad stoiskiem i emblematem (`Signs.above`). Dzwon i domek ruszają się w ręce, gdy gracz trzyma przycisk: 20 obrazków, po jednym na tick, robi `resourcepack/lowisko_returns.py`.

Każdy sprzedawca ma własną postać, która coś robi: Rybak w czerwonej czapce podrzuca rybę, a ona pluje mu wodą w twarz, Wędkarzowi z wędkami na plecach ryba wygląda z kosza (jak powstają: [postacie.md](postacie.md)). Napis nad głową nigdy nie wchodzi w dach straganu: `Nameplate` sprawdza prawdziwe kształty klocków i gdy nad głową nie ma miejsca, wysuwa go przed daszek. Pilnuje tego `NameplateTest` dla każdego stoiska na morzu i w osadzie.

**Duże okrągłe szyldy** (`Signs`, rysuje je `resourcepack/lowisko_signs.py`) wiszą nad każdym sprzedawcą: ryba, wędka, łódka, domek, książka, kotwica, a pod obrazkiem jedno lub dwa słowa. Widać je z ponad stu kratek, więc nikogo nie trzeba szukać. Szyld wisi tak wysoko, żeby nie wchodził w dach ani w drzewo (`SignsTest`).

Okna z cenami same liczą muszelki na nowo (`Refresh`). Guzik kupowania (`Window.buys`) jest zielony z ceną, gdy muszelek starcza. Gdy brakuje, jest szary, a po najechaniu pisze, ile jeszcze („Brakuje jeszcze 1 300 muszelek”). Gdy w tym czasie zacznie wystarczać na coś z półki, słychać cichy dzwonek i guzik zmienia się bez klikania.

Rybak skupuje ryby (`NetWindow`), sprzedaje plecaki (`BagWindow`) i zanęty (`GroundbaitWindow`), wędkarz sprzedaje wędki, przynętę i też zanęty (`RodWindow`, `LureWindow`), szkutnik łódki i ulepszenia, a obok maluje się łódkę (`BoatWindow`, `PaintWindow`), kronikarz pokazuje album (`AlbumWindow`), ten sam, co w [ekwipunku](#ekwipunek). Pirat na tratwie sprzedaje mapy skarbów (`PirateWindow`), a Gospodarz osady przy pomoście każdej wyspy prowadzi do własnego domu (`HomeWindow`). Wszyscy oprócz Pirata mają też stragany na rynku każdej osady, w której ktoś jest (`Market`), a w tawernie obok gotuje Karczmarz (`TavernWindow`). Tablica z boku (`Panel`) pokazuje, ile jest ryb i ile się zmieści, co tu bierze, i podpowiada następny cel. Droższej rzeczy, na którą nie stać, sklep nie chowa: pisze na czerwono, ile muszelek jeszcze brakuje. Pierwsze pięć zadań (`Tasks.First`) uczy gry: złów 3 ryby, sprzedaj ryby, wypłyń na morze (za to 3 porcje Okruszków), rzuć zanętę, odkryj 7 gatunków (za to Wędka Bambusowa).

Kto stoi na wyspie i nie wie, co dalej, ma nad paskiem jedną linijkę (`Signpost`): najpierw jak zarzucić wędkę, potem strzałkę „Rybak 52 m”, potem jak wziąć łódkę i kto zabierze do tawerny. Znikają same, gdy przestają być potrzebne. Nowi gracze stają na pomoście obok siebie, a nie w sobie (`LowiskoPlugin.arrival`).

## Ceny i tempo

Ceny są sprawdzone na udawanych graczach (`GrowthSim`, wynik w `lowisko/build/rozwoj/rozwoj.txt`). Zwykły gracz kupuje Łódź Wiosłową po ok. 13 minutach, dopływa na Zatokę po 15 minutach, na Fiord po 1,5 godziny, na Wulkan po 3 godzinach i do Miasta po niecałych 6 godzinach. Pierwszy punkt do drzewka ma po 2 do 3 minutach, poziom 10 po godzinie i kwadransie. Udawani gracze grają naprawdę: liczy się walka z każdą lepszą rybą rozkaz po rozkazie, droga na otwarte morze, powroty z pełnym plecakiem i zakupy zanęt. `GrowthTest` nie przepuści zmiany cen, która to zepsuje. Eventy, klaser, dom, zanęty i wielkie ryby mają własne próby: `FeastSim`, `KlaserSim`, `HomeSim`, `GroundbaitSim` i `GiantSim`.

Ryby z danej wyspy biorą tylko u tych, którzy tę wyspę już odkryli (stanęli na niej). Pozostałym biorą tam ryby z najdalszej wyspy, którą znają (`Voyage.waters`). Bez tego gracz z tratwą mógłby łowić ryby z Miasta zaraz po starcie.

## Świat

Świat `lowisko_morze_v3` powstaje z kodu przy starcie serwera. `Sea` zna wszystkie wyspy, a każda wyspa (`Isle`) podaje swój ląd, budynki, przystań, sprzedawców i miejsca do odkrycia. Po zmianie lądu albo budynków podnieś numer w nazwie świata w `Sea`, bo gotowe kawałki świata nie budują się same od nowa. Postęp graczy i ich domy są zapisane osobno. Numer 2 przyniósł nowy Rozbity Kuter, Skalny Łuk z ławką na górze i Wyspę Rozbitka z żaglem SOS. Numer 3 powiększył morze i dodał [przystanie na obrzeżach](#przystanie-na-obrzeżach). Pod wulkanem i w grotach `Sea.floor` to szczyt skały, więc o głębokość pytaj bloki świata.

Osady graczy leżą w tym samym świecie, daleko na wschód (od x=3776), i powstają dopiero wtedy, gdy ktoś do nich wejdzie. Domy stawia i zmienia gra (`Mason`), więc wygląd domu można zmienić bez nowego świata. Zmiana samej osady (`Lagoon` i wszystko, co ona rysuje) wymaga przesunięcia `Lagoon.FIRST` dalej na wschód albo podniesienia numeru świata. Tak było z pierwszymi, mniejszymi osadami na 12 działek: ich kawałki zostały między x=768 a 3776 i nikt tam już nie trafia.

## Paczka zasobów

Skrypty uruchamiaj w tej kolejności, bo późniejsze korzystają z gotowych modeli:

1. `python3 resourcepack/lowisko.py`: ryby (rzeźby w `lowisko_fish*.py`, dziesięć nowszych w `lowisko_fish_rzadkie.py`, najrzadsze w `lowisko_fish_pradawne.py`), pasek holu i światła wyjścia z wody. Każda strona albumu ma jedną wspólną paletę 16 na 16 kolorów, a mutacja to ta sama ryba z inną paletą. Cień ryby to ten sam model z jedną barwą, a jak jest jasny, mówi mu serwer (`cien_<ryba>_cialo` i `_ogon`, barwa w `custom_model_data`).
2. `python3 resourcepack/lowisko_boats.py`: łódki z ulepszeniami i plik `lodki.json` (miejsca do siedzenia i ruchome części). Same łódki są w `lowisko_boats_first.py`, `lowisko_boats_fast.py` i `lowisko_boats_ships.py`.
3. `python3 resourcepack/lowisko_rods.py`: wędki (kij, kołowrotek i ozdoby z klocków w `lowisko_rods_kit.py`) i ten sam spławik osobno, na wodę (`splawik_<wędka>`). Przynęta pod spławikiem to mały model `haczyk_maly_<przynęta>`, wybiera go napis w `custom_model_data`. Zwykły spławik z gry jest w paczce pusty (`fishing_hook.png`), bo zamiast niego widać własny. Potem `python3 resourcepack/lowisko_gold.py`: złote wersje wędek i spławików, te same modele z inną paletą.
4. `python3 resourcepack/lowisko_giants.py`: wielkie ryby, ich cienie (ciemne w dzień, świecące w nocy, też z barwą w `custom_model_data`) i plik `wielkie.json` (ruch części).
5. `python3 resourcepack/lowisko_events.py`: rzeczy z eventów (galeon, ogień, mewy, złote ryby, gwiazdy, wir, słupy światła), kółka zanęt i ptaków oraz srebrne ryby, wszystkie z jedną paletą. Głębokość i szerokość leja są zapisane i tu, i w `Funnel.java`; muszą być takie same. Kolory słabsze niż 26 z 255 gra pomija, więc nie ma sensu ich rysować.
6. `python3 resourcepack/lowisko_race.py`: bramki, boje, strzałki i medale wyścigów oraz chorągiewka na spławik.
7. `python3 resourcepack/lowisko_map.py`: znaki na mapie, okna i ikony, także drzewko (`lowisko_skills.py`), mewa i Złota Rybka (`lowisko_charms.py`), przynęty (`lowisko_lures.py`), plecaki, zanęty i sprzęt do rzucania (`lowisko_bait.py`) oraz skarby, skrzynia i korona (`lowisko_treasure.py`).
8. `python3 resourcepack/lowisko_home.py`: obrazki domów, portale, tablice „MORZE”, a razem z nim szyldy i drogowskaz (`lowisko_signs.py`), turyści (`lowisko_tourists.py`) i mapka działek (`lowisko_plots.py`). Turkusowe wiry w portalach robi `hub_portals.py`, tak jak w hubie. Ten sam skrypt mierzy modele ryb i to, gdzie dłoń łapie ogon, i zapisuje `lowisko_rozmiary.txt`, więc trzeba go puścić po dodaniu nowych ryb.
9. Walka z lepszą rybą: `python3 resourcepack/lowisko_hol.py` (znaki, klawisze i pasek jako czcionka `lowisko_hol`; liczby takie same jak w `TussleBar.java`; razem z nimi animowane podpowiedzi z `lowisko_gesty.py`, a który obrazek widać w którym ticku, mówi `gesty.json`), `python3 resourcepack/lowisko_twin.py` (części sobowtóra i wędki pocięte na pięć kawałków, żeby się zginały; po `lowisko_rods.py`), `python3 resourcepack/lowisko_skin.py` (rybak w żółtym płaszczu dla graczy bez skina). Tu też `python3 resourcepack/lowisko_dial.py`: licznik prędkości jako czcionka `lowisko_licznik` (liczby takie same jak w `Dial.java`).
10. `python3 resourcepack/lowisko_boats_stands.py`: gdzie na każdej łódce może stanąć postać, którędy tam wbiega, skąd patrzy kamera i co łódka zasłania z każdego siedzenia (`miejsca.json`). Puść po każdej zmianie modelu łódki.
11. `python3 resourcepack/lowisko_trophies.py`: trofea, czaszki i ich miejsca na łódkach, razem z miejscami zwierzaków (`trofea.json`). Miejsce zwierzaka nie może zasłaniać widoku kapitanowi, a trofea nie mogą wchodzić w kadłub. Też puść po zmianie modelu łódki.
12. `python3 resourcepack/lowisko_animals.py`: zwierzaki, to, na czym dryfują, i `zwierzaki.json` (gdzie się zgina szyja i ogon).
13. `python3 resourcepack/lowisko_windows.py`: ramy, przyciski i litery wszystkich okien, także okna „Moja łódka” (`lowisko_stats.py`), wymiany (`lowisko_barter.py`) i podróży (`lowisko_travel.py`). Każda wysokość liter i obrazków musi być wypisana w `TOPS` albo przy obrazku, bo w czcionce wysokość jest częścią znaku. Potem `python3 resourcepack/lowisko_bubble.py`: dymek zwierzaka (korzysta z liter okien).
14. `python3 resourcepack/lowisko_slip.py`: obrazki łódek budowanych po kawałku.
15. `python3 resourcepack/lowisko_maly.py`: lżejszy mały Lewiatan. Zawsze na końcu, bo skrypt drzewka zapisuje cięższego.

Od etapu 6 łódki i ryby nie są z małych kostek, tylko z desek ustawionych pod kątem (`lowisko_smooth.py`). Jedna deska zastępuje całe schodki, więc modele są gładsze i o połowę lżejsze: ryba ma średnio 354 ścianki zamiast 572, wielka ryba 823 zamiast 2 866, a siedem pierwszych łódek razem 4 253 zamiast 8 738. Rysowane są tylko te ścianki, które ktoś może zobaczyć. Deska leżąca dokładnie na środku jest swoim własnym odbiciem, więc stawia się ją raz (`Slat.pair`).

Trzy zasady dla każdego nowego modelu:

- **Nic półprzezroczystego nad wodą.** Gra nie rysuje wody za przezroczystą ścianką, więc w tym miejscu widać dno, jakby ktoś wyciął w morzu dziurę. Świecące koła leżą dlatego trzy kostki pod powierzchnią, a wszystko, co na wodzie, jest pełne. Wysoko na niebie szkło nie przeszkadza.
- **Kapitan musi widzieć, dokąd płynie.** Prosto przed jego oczami nie może stać ani maszt, ani latarnia, ani żagiel, także z najlepszymi ulepszeniami. Dlatego na Żaglówce i Smoczej Łodzi siedzi się z boku masztu, a wyciągarki stoją obok środka dziobu. Pilnuje tego `HelmTest` dla wszystkich piętnastu łódek.
- **Ikonka mieści się w okienku.** `lowisko_rods.py` sam dobiera wielkość tak, żeby żadna z 40 wędek nie wystawała poza swoje miejsce w ekwipunku.

Małe ikony ryb do okien używają tych samych modeli, które pływają w wodzie. Skarb `lowisko/skarb_<id>` stoi na dole swojego bloku i patrzy na południe, więc można go postawić na postumencie.

Modele przedmiotów używają tylko małych palet, bo wspólny obrazek przedmiotów jest prawie pełny (`ItemAtlasTest`). Dźwięki: `resourcepack/lowisko_sfx.py`, silniki i żagle w `resourcepack/lowisko_engines.py`, opis w [lowisko-dzwieki.md](lowisko-dzwieki.md).

## Ile to kosztuje serwer

Próba z 36 botami, które łowią, pływają i handlują: serwer potrzebuje średnio 13,5 z 50 milisekund na krok gry. Na 100 osób wychodzi z tego około 20 milisekund. Na co uważać:

- Mapa w ręce jest zablokowana (`Chart.view`, `setLocked`). Bez tego serwer przy każdym graczu z mapą ciągle ogląda teren dla obrazka, którego nikt nie widzi, i to była ponad jedna trzecia jego pracy.
- Łódka, która stoi, i zwierzak, który tylko oddycha, ruszają się raz na sekundę zamiast dziesięć razy (`Vessel`, `Poise.lively`). Dwanaście pełnych łódek obok siebie wysyła przez to graczowi 53–59 kB na sekundę zamiast 130.
- Piana przy dziobie gaśnie, gdy łódka staje, i do ruszenia nic się o niej nie wysyła ani nie rysuje (`Foam`). Zaczyna się przy trochę większej prędkości, niż się kończy, więc nie miga.
- Mały Lewiatan z korony drzewka ma 1 783 ścianki zamiast 3 567 (`lowisko_maly.py`).

## Próby

Drzewko otwiera też komenda `/lowisko drzewko`. Komendy do prób, tylko dla Właściciela i Admina:

- `/lowisko poziomy <1-60>`: tyle poziomów od razu; 33 wystarczą na całe drzewko,
- `/lowisko rybka`: Złota Rybka z życzeniem,
- `/lowisko ryba <ryba> [zwykla|blyszczaca|lodowa|zlota|widmowa] [kruszyna|mala|srednia|duza|wielka|olbrzymia|kolos|potwor]`: następna złowiona ryba, na przykład `/lowisko ryba samoglow zlota potwor`,
- `/lowisko wielka <ryba>`: cień wielkiej ryby 14 kratek przed graczem, także przy pomoście; `lewiatan` woła Lewiatana,
- `/lowisko wedka <wędka>`: dowolna wędka do ręki, a z dopiskiem `zlota` od razu złota,
- `/lowisko trofeum <trofeum> [ile]`: trofeum albo czaszka od razu, na przykład `/lowisko trofeum lewiatan 15` to złota Czaszka Lewiatana,
- `/lowisko czaszka`: następna na haczyku będzie czaszka z tych wód,
- `/lowisko zwierzak <zwierzak>`: zwierzak pojawia się w pobliżu: ten z wyspy w najbliższym ze swoich miejsc, ten z morza 26 kratek przed łódką (trzeba w niej siedzieć); `/lowisko zwierzak <zwierzak> dodaj` daje go od razu, przydaje się do prób wymiany,
- `/lowisko lodka <łódka>`: dowolna łódka za darmo, także Ścigacz, Statek Piracki i Widmowy Okręt; kto płynie, dostaje ją po wyjściu z tej, w której siedzi,
- `/lowisko poziom latwy|sredni|trudny`: trudność holu,
- `/lowisko event lawica|galeon|gwiazdy|wir [sekundy]`: event w miejscu najbliższym gracza. Zaczyna się po 5 sekundach albo po podanej liczbie sekund (0–120; `120` pokaże też zapowiedź). Przesuwa zegar eventów dla całego serwera do restartu,
- `/lowisko event koniec`: kończy ten, który trwa,
- `/lowisko kradziez ryba`: ryba wpada do wody przed graczem i czeka na pierwszy spławik, żeby obejrzeć to w pojedynkę; `/lowisko kradziez flaga [minuty]` wywiesza czarną flagę, a `0` ją zdejmuje,
- `/lowisko mapa`: butelka z mapą skarbu, a `/lowisko mapa zaprowadz` przenosi na krzyżyk pierwszej mapy,
- `/lowisko etap <0-10>`: etap domu za darmo,
- `/lowisko zaneta`: po 10 porcji każdej zanęty i cały sprzęt do rzucania,
- `/lowisko ptaki`: gdzie krążą trzy najbliższe stada i jak długo jeszcze.

Bez uprawnień działają `/lowisko dom`, `/lowisko odwiedz`, `/lowisko rynek`, `/lowisko port`, `/lowisko skarby`, `/lowisko wyscig`, `/lowisko maluj`, `/lowisko tawerna`, `/lowisko trofea`, `/lowisko zwierzaki`, `/lowisko statystyki` i `/lowisko wymiana [nick]`.

Testy pilnują między innymi, że: przy zwykłym internecie da się złowić każdą rybę (`ReelTest`, `TussleTest`), znaki walki mieszczą się na ekranie, a paczka ma je wszystkie (`TussleBarTest`), każda ryba ma cień, a cięższa większy (`ShadeTest`), postać na łódce stoi na pokładzie i ma którędy tam dobiec (`BoatLookTest`), po wygranej jej dłoń jest dokładnie tam, gdzie ogon ryby (`CheerTest`), do każdego miejsca łowienia, sprzedawcy i odkrycia da się dojść, a statek przepłynie z Portu na każdą wyspę (`HarbourTest`), łódka nie przepływa przez pomosty (`HullTest`), wielka ryba nie wchodzi w żadną z łódek i po walce wystawia pysk prosto przed oczy gracza (`ClearanceTest`, `FinaleTest`), kapitan każdej łódki widzi, dokąd płynie (`HelmTest`), łódka wypływa tam, gdzie da się do niej wsiąść i odpłynąć, także w tłoku (`SlipwayTest`), wokół każdego eventu leżą boje dokładnie tam, dokąd on sięga, a ryby pływają pod wodą i nie znikają w połowie skoku (`AfloatTest`), napis nad sprzedawcą nie wchodzi w dach (`NameplateTest`), umiejętności łódek robią to, co mówią ich opisy, a sieć trawlera nie zarabia za dużo (`TraitTest`), każdą trasę wyścigu da się przepłynąć bez dotknięcia lądu, a czasy medali do niej pasują (`TrackTest`), znaki na mapie się nie zasłaniają (`ChartTest`; obrazki w `lowisko/build/mapa`), umiejętności działają tak, jak mówią ich opisy (`SkillTest`, `ReelTest`, `KnackTest`), do każdego skarbu da się dojść i dokopać (`TreasureTest`), stado ptaków nigdy nie krąży przy brzegu ani nad czymś, co wystaje z wody (`FlockTest`), każda zanęta opłaca się na swojej wyspie (`GroundbaitTest`), zamówienia w tawernie da się zrobić w kilka minut łowienia (`TavernTest`), trofea są coraz lepsze i nie robią z nikogo niepokonanego (`TrophyTest`), okno statystyk pokazuje te same liczby, którymi liczy gra (`GainsTest`), do każdego miejsca, w którym siada zwierzak, da się dojść, a rybę, której chce, da się złowić na czas (`StrayTest`), wszystko, co o nim piszemy, mieści się w dymku i na tablicy (`ErrandTest`), żaden zwierzak nie zasłania widoku na łódce (`AnimalTest`), przy wymianie nic nie ginie i nic się nie podwaja (`BarterTest`), ryba zaczepionej osoby spada tam, gdzie dorzucą obie strony (`BootyFallsTest`), domy nie wchodzą na siebie, do każdego z nich da się dojść pieszo z rynku (`LagoonTest`, `HouseTest`), każda łódka dopływa z bramy na każde z 54 miejsc i niczego nie dotyka (`MarinaTest`), a każda ryba, wędka i łódka ma model w paczce.
