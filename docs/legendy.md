# Legendy

Wybierz fioletowy portal w hubie, kafelek Legend w kompasie albo wpisz `/legendy`. Wrócisz kafelkiem „Powrót do lobby” w menu Legend lub komendą `/legendy wyjdz`. Loch, Boss Rush albo inną próbę przerwiesz gwiazdką na slocie 7: PPM pyta, a Shift + PPM potwierdza i wracasz na plac Legend. To, co już zdobyte, zostaje, a nagroda za ukończenie przepada. W duecie muszą się zgodzić oboje.

## Pierwsza wyprawa

- Zaczynasz z Kamiennym Strażnikiem i 150 kryształami. Pierwsze jajko kosztuje 50 kryształów. Kolejne kosztują o 3 więcej. Nowy bohater trafia do drużyny, jeśli jest w niej miejsce. Duplikaty zbierasz do wymiany lub łączenia.
- W Koloseum PPM na slocie 7 otwiera menu Legend, a na slocie 9 kompas. W menu Pomocników lewy przycisk na własnym pomocniku zawsze otwiera jego kartę (ulepszenie, siła, żywioł), a prawy zdejmuje go z drużyny albo do niej dodaje. W drużynie musi być od 1 do 3 postaci.
- Aby zagrać w duecie, otwórz w Koloseum okno Duet (menu Legend → Duet albo `/legendy duet`, zobacz [Duety](#duety)) i kliknij „Zaproś” przy znajomym lub graczu z serwera. Oboje musicie mieć odblokowaną wybraną krainę. Wyjście jednego gracza kończy wspólną wyprawę. Nagrody za ukończone fale zostają.
- Otwórz Mapę lochów (menu Legend, slot 7), wybierz loch i kliknij „Wejdź”. W walce trzymaj broń w pierwszym slocie, a zmieniasz ją na placu w oknie Broń. LPM wykonuje atak (Shift + LPM: ciężki cios), PPM aktywuje moc broni, a Shift + PPM drugą moc. Q albo dwa szybkie wciśnięcia A, S lub D to unik, F aktywuje ultimate przy 100% energii. Rangi broni zdobywasz po 12, 24 i 36 trafieniach.
- Wybierz pomocnika na slocie 2–4 i użyj PPM, aby aktywować jego zdolność. Każdy pomocnik ma osobny czas odnowienia. Po aktywacji gra przywraca broń do ręki. Zdolności lecą po kolei: wywołana w trakcie innej czeka na swoją kolej (cień i liczba na slocie pokazują ile), a jej efekt przychodzi razem z atakiem. Czas czekania wlicza się do odnowienia. Przerwanie ataku bossa (Władca Gromu i Golemy krain) działa od razu, poza kolejką.
- Pomocnicy trzymają się boków gracza, a najwięksi stoją dalej, więc środek ekranu jest dla przeciwnika. Gdy gracz podejdzie do pomocnika bardzo blisko albo w walce pomocnik zasłoni mu przeciwnika, robi się na chwilę półprzezroczysty.
- Duzi pomocnicy są w walce trochę mniejsi (`CompanionScale`, najwięksi o niecałe 30%), a mali zostają bez zmian. Pełną wielkość mają na placu, w galerii, przy wykluwaniu i w menu, a w walce wtedy, gdy atakują daleko od gracza. Pomocnik, w którego modelu znalazłaby się kamera, znika tylko temu graczowi.
- Na placu pomocnicy idą w trójkącie: dwóch po bokach trochę z tyłu, największy ostatni. W wąskim przejściu ustawiają się gęsiego. Samo rozglądanie się nikogo nie rusza. Mali ruszają i skręcają szybko, wielcy powoli (`CompanionBuild`), a kto został w tyle, przyspiesza. Nogi idą tak szybko, jak daleko pomocnik naprawdę przeszedł. Stopy trzymają się podłoża, także na schodach i półblokach (`CompanionGround`). Stojący pomocnik patrzy głową tam, gdzie gracz.
- W walce każdy pomocnik ma swój styl (`CompanionStyle`): obrońca czeka obok bossa, wojownik i zabójca przy boku gracza, strzelec dalej z boku, mag krok za nim, wspierający za ramieniem, latający nad ramionami. Do przeciwnika podbiegają łukiem z flanki (`CompanionFlank`), zabójca aż za jego plecy, i wracają tam, gdzie gracz jest teraz. Strzelcy, magowie i wspierający odsuwają się od wroga, który podejdzie blisko. Trafienia, obrażenia i czasy odnowienia są takie same jak wcześniej.
- Między umiejętnościami widać też zwykłe ciosy (`act/Strikes`): walczący wręcz i latający podbiegają do wroga po kolei, zawsze jeden naraz, uderzają i wracają, a strzelający robią zamach. Obrażenia wchodzą w chwili ciosu. Gdy boss zapowiada cios, nikt nie podbiega. Umiejętność wywołana w trakcie takiego ciosu przyspiesza go i zaczyna się najwyżej pół sekundy później.
- Gdy gracz stoi, pomocnicy zajmują się sobą: wilk siada i merda ogonem, golem uderza pięścią w dłoń, mag robi kulę energii, wojownik sprawdza ostrze, duch się unosi, smok wypuszcza dym. Każdy ma po kilka scenek, zaczyna je w innym momencie (pierwsza po 2,5–12 sekundach, następne co 7,5–21), nigdy dwóch z drużyny naraz, i przerywa płynnie w ćwierć sekundy, gdy gracz ruszy albo zacznie się walka. Scenki są w `pomocnicy/gesty.yml` ([opis](legendy-ataki-kompanow.md#scenki-gdy-pomocnik-stoi)), odliczanie w `CompanionMood`.
- **Ustawienia kompanów**: zębatka w menu Pomocników albo PPM na Pomocnikach w menu Legend. Do wyboru: rozmiar (Małe, Standardowe, Duże), widoczność własnych (dynamiczni, zawsze pełni, tylko przy umiejętnościach, ukryci) i cudzych (widoczni, ukryci), ilość efektów kompanów osobno od efektów broni oraz cztery przełączniki: obrys Shiny, animacje bezczynności, mniej efektów u bossa i ochrona kamery. Zapisują się dla każdego gracza osobno (`CompanionSettings`, klucz `companions`) i niczego nie zmieniają w walce: ukryty pomocnik bije tak samo. Rozmiar i obrys widzą też inni gracze, bo gra ma jedną wielkość pomocnika dla wszystkich.
- W duecie kompani drugiego gracza znikają, gdy są dalej niż 48 bloków, i wracają od 40 bloków. Scenka wysyła co dwa ticki tylko te części, które się ruszają: trzy naraz to najwyżej jedna dziesiąta więcej pakietów niż samo stanie na placu.
- Napis o łączeniu żywiołów i nazwa ultimate broni są małe i pod celownikiem (czcionka `legendy_szept`), a gdy boss zapowiada cios, nie pokazują się wcale. Iskry pomocników znikają przy samej kamerze i słabną, gdy boss zapowiada cios.
- Gdy boss zapowiada cios, pomocnicy cofają się za gracza, a ci na zaznaczonej podłodze robią się półprzezroczyści. Atak z podbiegnięciem czeka prawie do końca ciosu, chyba że daje osłonę, mróz albo inną ochronę.
- Uskocz w bok przed toporem Króla, omiń linie lancy Avara i wyjdź poza krąg Skelda. Poniżej połowy zdrowia Skeld tworzy też drugi pierścień. Bossowie atakują szybciej poniżej połowy zdrowia. Pomocnicy wciąż atakują automatycznie, lecz zadają bossom mniej obrażeń.
- Dungeon składa się z 10 poziomów. Na poziomach 3, 6 i 9 walczysz z minibossami. Za każdego odzyskujesz do 8 punktów zdrowia drużyny i otrzymujesz 4 PD oraz dwukrotną stawkę kryształów. Na poziomie 10 pojawia się główny boss. Każde pierwsze przejście otwiera kolejny dungeon i przypisane do niego dwa jajka, aż do poziomu 50. Zaczynasz z dostępem do jajek 1 i 2.

## Samouczek (23.12.2026)

Kto wchodzi do Legend pierwszy raz, przechodzi najpierw samouczek: siedem kroków, około 5 minut, każdy otwiera się po poprzednim. Decyzja Fiqa: obowiązkowy, bez „Pomiń”. Kto ukończył już loch 1, nie widzi go wcale.

| Krok | Co robi gracz |
|---|---|
| 1 | idzie złotą ścieżką od bramy do Wylęgarni |
| 2 | otwiera pierwsze jajko (za darmo) |
| 3 | w Pomocnikach dodaje wyklutą postać do drużyny |
| 4 | pięć razy trafia manekina i robi unik |
| 5 | wchodzi do krótkiego lochu i wygrywa pierwszą salę |
| 6 | wybiera drogę (skrzynia albo odpoczynek) i pokonuje bossa |
| 7 | przekuwa broń przy kowadle (pierwszy raz za darmo), dostaje drugi poziom i cios Shift + LPM |

- Pasek u góry mówi jednym zdaniem, co teraz zrobić („SAMOUCZEK 3/7”). Złote strzałki na ziemi prowadzą do celu, duża strzałka wisi nad nim, a w oknach złota ramka i strzałka pokazują przycisk. Zdania są w `TutorialCue`, test pilnuje, żeby mieściły się na pasku.
- Reszta menu ma do tego czasu kłódki i odpowiada „Najpierw dokończ samouczek”. Co otwiera się w którym kroku, mówi `TutorialStep.open`.
- Loch samouczka ma wejście, jedną salę z 9 przeciwnikami, dwie drogi do wyboru i bossa bez drugiej formy (`Chart.lesson`, `Surge.lesson`). Obrażenia są trzy razy mniejsze, a kto padnie, wstaje z pełnym zdrowiem, więc nie da się przegrać.
- Postęp zapisuje się po każdym kroku: po wyjściu gracz wraca do tego samego. W samouczku gra się samemu, zaproszenie do duetu czeka na jego koniec.
- Nagroda: 300 kryształów i jedno jajko za darmo, a wygrany loch liczy się jako loch 1.
- `/legendyadmin samouczek` zaczyna go od nowa (tylko obsługa), `/legendyadmin samouczek koniec` kończy bez nagrody.
- Drogę po placu liczy `Trail` z bloków placu (omija fontannę, drzewa i ściany), więc po zmianie mapy nie trzeba niczego poprawiać. Obrazki rysuje `resourcepack/legendy_tutorial.py`.

## Opowieść wędrowca (24.12.2026)

Pomysł Fiqa: gdy ktoś wchodzi do nowej krainy pierwszy raz, zanim zacznie walczyć, ogląda krótką scenkę o jej bossie. Na razie ma ją tylko Zielona Dolina (Król Goblinów), na próbę.

- **Historia:** opowiada ją Wędrowiec, ten sam we wszystkich krainach. Nie ma cienia, bo Cień od niego uciekł i chodzi po krainach z prezentami dla tych, którzy chcą być wielcy. Każdy boss dostał jeden z nich. W ostatniej krainie okazuje się, że Nox to właśnie Cień.
- **Przebieg:** 14,5 sekundy, cztery zdania. Kamera leci od Wędrowca do małego goblina, zapada noc, Cień daje mu koronę i goblin wyrasta na Króla. Potem gracz wraca na swoje miejsce i zaczyna się zwykły loch.
- **Raz:** scenka gra przy pierwszym wejściu do krainy, do dowolnego z jej pięciu lochów, w zwykłym trybie (nie w Próbach Mistrzów ani w samouczku). Shift ją pomija i też liczy się jako obejrzana. Jeszcze raz można ją zobaczyć w Mapie lochów, przyciskiem z książką.
- **Duet:** gra, gdy choć jedno z dwojga jej nie widziało. Kto pominie, pomija tylko dla siebie i czeka, aż partner skończy.
- Kto nie ma paczki zasobów, od razu zaczyna loch.
- `/legendyadmin scenka [kraina 1–10]` pokazuje scenkę od razu, `/legendyadmin scenka zapomnij` sprawia, że przy następnym wejściu do krain zagra znowu.

Nowa scenka dla krainy to:

1. zdania w `legendy/src/main/resources/opowiesci.txt` (`*złote*`, `~fioletowe~`) i `python3 legendy_opowiesc.py` w `resourcepack` (zdania są obrazkami, czcionka `legendy_opowiesc`),
2. postacie w `resourcepack/npc/opowiesc.py` ([jak grają](postacie.md#postacie-które-grają-scenę)),
3. rozpiska w `Tales`: kamera, noc, kto kiedy wchodzi, iskry, dźwięki. Wszystko w tickach scenki i w kratkach od środka polany,
4. muzyka w `resourcepack/legendy_opowiesc_dzwieki.py`.

Kod: `Tale` (co w niej jest), `TaleCamera` (lot kamery), `TaleFace` (napisy i czarne pasy), `TaleStage` (gra scenkę), `Theatre` (komu i kiedy). Plugin i paczkę trzeba wgrać razem.

## Duety

Okno Duet (`DuoScreen`, malowane w `resourcepack/legendy_gui_duo.py`) ma zakładki:

- **Znajomi**: lista z systemu znajomych (plugin Znajomi), najpierw ci, którzy mogą przyjść od razu, na końcu niedostępni.
- **Gracze**: wszyscy na serwerze. Zielony plus wysyła prośbę o dodanie do znajomych.
- **Zaproszenia**: kto zaprasza Ciebie (Dołącz albo ✕) i kogo zapraszasz Ty (klik cofa zaproszenie).
- **Pomoc**: jak działa duet, w czterech krokach.

Przycisk przy graczu mówi, co można zrobić: Zaproś, Wysłane, Dołącz, Na wyprawie, Ma duet, Nie przyjmuje, Offline. Lupa na dole zaprasza po nicku. Gdy duet powstanie, zamiast list widać okno pary: mapa lochów, wymiana pomocników, dodanie partnera do znajomych i „Zakończ duet” (wychodzący wraca do swojego Koloseum, partner zostaje).

Zasady zaproszeń (`DuoInvites`): zaproszenie czeka 2 minuty, naraz może czekać 5, tego samego gracza można zaprosić ponownie po 30 sekundach, a po odmowie po 2 minutach. Zaproszenie przychodzi na czat w każdym trybie. Kto jest w hubie albo w swoim Koloseum, dołącza od razu. Kto gra w innym trybie, musi potwierdzić, że z niego wychodzi. Gdy zapraszający wejdzie do lochu, jego zaproszenia przestają działać.

Ustawienia (`DuoPrivacy`, zapisane u gracza): zaproszenia od znajomych, zaproszenia od innych graczy, znajomi wchodzą bez pytania (przycisk „Dołącz” w menu znajomych). Na początku wszystko jest włączone.

Komendy: `/legendy duet`, `/legendy zapros NICK`, `/legendy dolacz [NICK]`, `/legendy odrzuc [NICK]`, `/legendy zaproszenia wszyscy|znajomi|nikt`.

## Zbroje

Sześć zestawów po cztery części: głowa, tors z rękawicami, nogi i buty. Każda część daje mały bonus, a cały komplet jeszcze jeden. Części z różnych zestawów można mieszać. Zbroje zastąpiły wybór Siły i Skupienia.

| Zestaw | Skąd | Jedna część | Dodatkowo za komplet |
|---|---|---|---|
| Zbroja Króla Goblinów | cała za darmo po wygraniu lochu 1 | +2% obrażeń, +1 HP | +2% obrażeń |
| Łuski Skelda | Kraina Lodu, lochy 11–15 | +6% mocy umiejętności i ULT | umiejętności wracają 20% szybciej |
| Szata Matki Zarodników | Grzybowy Las, lochy 21–25 | +4 HP | +8 HP po każdej wygranej sali |
| Pancerz Kragora | Kuźnia Magmy, lochy 26–30 | +3% obrażeń | +3% obrażeń (razem +15%) |
| Szaty Veyry | Wyspy Burz, lochy 41–45 | +2,5% szybkości | unik wraca 20% szybciej |
| Całun Noxa | Astralne Ruiny, lochy 46–50 | +4% szansy na krytyk | krytyk bije ×2 zamiast ×1,6 |

- Za każdy wygrany loch krainy dostajesz fragment jej zbroi, a za ostatni w krainie dwa. Cztery fragmenty i kryształy zamieniasz w jedną część.
- Zbroją zajmuje się Zbrojmistrz: stoi po prawej stronie drogi od wejścia na plac, kuje napierśnik, a manekin obok niego pokazuje po kolei wszystkie zestawy. PPM na nim, na pniu albo na manekinie otwiera okno zbroi. To samo okno otwiera „Zbroja” w menu Legend i w kompasie oraz klik w napierśnik w ekwipunku (E).
- Okno pokazuje wszystkie sześć zestawów, obok manekina w tym, co masz na sobie, a pod nimi, co ta zbroja razem daje. LPM na zestawie otwiera jego kartę, PPM zakłada wszystko, co z niego masz. Na karcie każda z czterech części ma swój przycisk (załóż albo wykuj, z ceną), a duży przycisk na dole zakłada resztę albo pokazuje na mapie lochy, w których są brakujące fragmenty.
- Zbroję zmieniasz tylko w Koloseum, nie w trakcie wyprawy. W duecie życie obu graczy to jedna pula, więc bonusy do HP się sumują.
- Kupione kosmetyki są ważniejsze od wyglądu zbroi: czapka, rękawice, buty, peleryna i plecak zostają na wierzchu, a bonusy zbroi działają dalej.
- Przy pustym slocie widzisz z własnych oczu swoją dłoń w rękawicy zbroi albo w kupionych rękawicach. Kompan wybrany na pasku stoi na niej jako mała figurka. Reszta zbroi nigdy nie wchodzi w kadr, także przy najszerszym kącie widzenia. W F5 i u innych graczy widać ją całą.
- Pod zestawami są dwa przyciski, a wybór na obu zapisuje się na stałe. „Zdejmij zbroję” chowa całą zbroję: widać tylko skin i rzeczy ze sklepu, a bonusy zostają. „Zdejmij rzeczy ze sklepu” chowa wszystko, co gracz nosi za mcoiny (czapka, peleryna, rękawice, buty, aura, pety, ślady), i widać samą zbroję. Drugi klik zakłada to z powrotem, a gra za każdym razem pisze o tym na czacie. Zdjęta zbroja wraca też sama, gdy założysz albo wykujesz dowolną część. Póki jest zdjęta, przypomina o tym napis przy wejściu do Legend i ciemny napierśnik w ekwipunku.
- Rzeczy ze sklepu znikają tylko w Legendach, w hubie i innych grach zostają. Gdy gracz założy w sklepie coś nowego, wszystko pokazuje się znowu. Przymierzanie w sklepie widać zawsze.
- Kto wygrał lochy, zanim pojawiły się zbroje, dostaje fragmenty za nie przy pierwszym wejściu.

## Alchemik: mikstury, talizmany i jajka (23.12.2026)

Alchemik stoi po lewej stronie drogi od wejścia na plac, naprzeciwko Zbrojmistrza. Miesza w kociołku, co chwilę wlewa do niego następną miksturę (wywar zmienia wtedy kolor) i patrzy na gracza, który podejdzie. PPM na nim, na kociołku, na straganie albo na statywie alchemicznym otwiera sklep. Ten sam sklep otwiera „Alchemik” w menu Legend i w kompasie.

| Towar | Co daje | Na jak długo |
|---|---|---|
| Mikstura siły | +20% obrażeń broni | 3 wejścia do lochu |
| Mikstura mocy | +20% obrażeń pomocników | 3 wejścia do lochu |
| Mikstura szczęścia | +50% szansy na dwie najrzadsze postacie z jajka | 10 jajek |
| Mikstura bogactwa | +50% kryształów z wyprawy | 3 wejścia do lochu |
| Talizman siły | broń +5 / 8 / 11 / 13 / 15% | na stałe, 5 poziomów |
| Talizman mocy | pomocnicy +5 / 8 / 11 / 13 / 15% | na stałe, 5 poziomów |
| Talizman szczęścia | najrzadsze postacie z jajek i broń epicka lub lepsza +10 / 16 / 22 / 26 / 30% | na stałe, 5 poziomów |
| Talizman zbroi | bonusy każdej zbroi większe o 10 / 18 / 25 / 30 / 35% | na stałe, 5 poziomów |
| 10 jajek | dziesięć dowolnych jajek bez kryształów | do otwarcia |

- Ceny są w `legendy/src/main/resources/alchemik/ceny.yml`. Mikstury i jajka: 20, 60, 180, 540 i 1600 mcoinów za kolejne sztuki tego samego dnia, każdy towar liczy się osobno, o północy od nowa. Talizmany: 100, 300, 900, 2000 i 4000 mcoinów za kolejne poziomy albo 3000, 12 000, 35 000, 65 000 i 99 000 kryształów.
- Wszystko da się zdobyć grą: talizmany za kryształy, a jedna mikstura dziennie jest za darmo w zleceniu dnia (codziennie inna).
- Sklep pokazuje tylko mcoiny i kryształy, nigdy złotówki. Karta towaru pokazuje od razu wszystkie pięć cen, ile gracz ma i ile zostanie. Pierwszy klik pyta, drugi kupuje. Po zakupie na czacie jest potwierdzenie, a „Twoje zakupy” pokazuje 20 ostatnich i sumę. Każdy zakup jest też w konsoli serwera.
- Klik w saldo mcoinów z zielonym plusem (u góry sklepu i na każdej karcie towaru) otwiera okno „Doładuj mcoiny”. Przycisk „Otwórz sklep” prowadzi na mchosting.pl/mcoiny, a Minecraft najpierw pyta, czy otworzyć stronę. „Wróć” cofa do sklepu albo na kartę. To samo okno otwiera się po kliknięciu „Kup”, gdy brakuje mcoinów, i mówi, ilu brakuje. Ten sam link jest też na czacie.
- Mcoiny stoją pod kryształami, bo górny pasek okna nie ma pól do klikania.
- Mikstura zaczyna działać przy wejściu na arenę lochu z mapy i liczy się także przegrana wyprawa. W Próbach Mistrzów mikstury nie działają i nic z nich nie ubywa, a talizmany działają.
- Szczęście nie działa na Tęczowe jajko, a jajko z gwarancji nie zużywa mikstury. Nic u Alchemika nie jest losowane.

Kod: `Ware` (towary), `WarePrices` (ceny), `Satchel` (co ma gracz, zapis w danych gracza), `Alchemy` (kupowanie i napisy), `AlchemistScreen` i `WareScreen` (okna), `TopUp` (droga do sklepu z mcoinami), `Alchemist` i `AlchemistMotion` (postać). Obrazki okien rysuje `resourcepack/legendy_gui_alchemist.py`, postać `resourcepack/legendy_alchemist.py`, więc plugin i paczkę trzeba wgrać razem. Do sprawdzania: `/legendyadmin alchemik <towar|zero>`.

## Odrodzenie za mcoiny (24.12.2026)

Gdy drużyna padnie w zwykłym lochu, walka staje w miejscu i otwiera się okno „Odrodzenie”. Jest 20 sekund na decyzję.

- „Wstań” kosztuje 20 mcoinów, a kolejne odrodzenia tego samego dnia 60, 180, 540 i 1600. O północy liczenie zaczyna się od nowa. Pierwszy klik tylko pyta i pokazuje, ile mcoinów zostanie, dopiero drugi kupuje.
- Po zakupie wstaje cała drużyna z pełnym życiem. Wrogowie mają te same rany co przedtem i przez 3 sekundy stoją zamrożeni.
- W duecie płaci jedna osoba, a wstają obie. Gdy jedna kliknie „Zakończ”, druga może jeszcze zdecydować.
- „Zakończ” albo koniec czasu kończy wyprawę jak dotąd. Esc tylko chowa okno, a PPM otwiera je znowu. Nic nie kupuje się samo.
- Gdy nikt w drużynie nie ma dość mcoinów, okna nie ma: wyprawa się kończy, a czat podaje cenę.
- Za darmo to samo daje pióro feniksa z ogniska albo od kupca: podnosi raz, z 35 ❤.
- Odrodzenia nie ma w samouczku ani w Próbach Mistrzów, bo tam nie działają też mikstury.

Ceny są w `legendy/src/main/resources/alchemik/ceny.yml` pod `odrodzenie`. Kod: `Revival` (zasady i czas), `RevivalScreen` (okno), `Expedition.fall` i dalej (pauza, zakup, koniec). Okno rysuje `resourcepack/legendy_gui_revival.py`, więc plugin i paczkę trzeba wgrać razem. Zakup widać u Alchemika w „Zakupy”.

## Przejścia między mapami (23.12.2026)

- Po każdym piętrze Wieży, każdym bossie Boss Rusha i każdej sali Koszmaru stoją dwa portale: po lewej „Wyjdź”, po prawej „Dalej”. Tablica nad nimi mówi, co wygrałeś i co czeka dalej. Nic nie dzieje się samo.
- W lochach portal „Wyjdź” stoi z boku, na lewo od portali do następnych pokoi.
- W portalu „Wyjdź” trzeba postać 1,5 sekundy. W duecie oboje muszą wejść do tego samego portalu (w lochach do następnego pokoju nadal wystarczy jedna osoba).
- Zdobyte nagrody zostają. Przepada tylko nagroda za ukończenie całości.
- Gdy stoją portale (także w lochach), broń działa: combo, mocny atak, umiejętności i unik. Ultimate czeka na walkę, żeby się nie zmarnował, a umiejętności ochronne nie dają wtedy życia ani osłony.
- Ekran ładowania zasłania mapę, aż wszyscy dostaną jej bloki, najdłużej 6 sekund. Walka zaczyna się dopiero potem. Następna arena Wieży i Boss Rusha ładuje się już w trakcie walki.
- Po ukończeniu 5. lochu na placu raz otwiera się okno „Co dalej w Legendach?”. Później otworzysz je w Próbach Mistrzów, klikając „Warunek prób”.

Kod: `Crossroads` (wybór), `Arrival` (ekran ładowania), `Preload` (ładowanie z wyprzedzeniem), `Endgame` (okno). Obrazek ekranu ładowania tworzy `resourcepack/legendy_loading.py`, więc plugin i paczkę trzeba wgrać razem.

## Loch 1: mapa pokoi (wersja próbna)

Pierwszy loch ma nowy układ, pozostałe 49 działa po staremu (10 sal po kolei).

- Po wejściu stoisz w przedsionku. Nad drzwiami przed Tobą wisi mapa całego lochu: zielone to droga, którą już przeszedłeś, żółte to pokoje do wyboru. Mapa losuje się na nowo przy każdej wyprawie.
- Między pokojami chodzisz pieszo. W galerii wybierasz jedne z otwartych drzwi, a tabliczka nad nimi mówi, co jest w środku: miecz to walka, czaszka to sala elity (trudniej, podwójne kryształy), skrzynia to skarbiec, ognisko to odpoczynek, szmaragd to kupiec, znak zapytania to niewiadoma.
- Droga ma 8 pokoi: trzy do wyboru, mini-boss, dwa do wyboru, ognisko i boss.
- W salach walki wrogowie przychodzą w 2–4 falach. Kolejna fala wychodzi z fioletowych gniazd przy ścianach, gdy w sali zostanie mało wrogów albo minie 15 sekund. Półtorej sekundy wcześniej gniazda zaczynają świecić.
- Sala elity: w dwóch dalszych rogach stoją gniazda z paskiem życia. Kolejne fale wychodzą tylko z nich. Zniszcz oba, a pozostałe fale nie przyjdą. Po ostatniej fali gniazda gasną same.
- Skarbiec: podejdź do skrzyni. Zwykle daje kryształy, raz na cztery razy wyskakuje z niej mimik z obstawą.
- Ognisko: życie samo się nie odnawia, tutaj je odzyskasz. Stań przy jednej z trzech rzeczy (+35 ❤, +25 osłony albo pióro feniksa), żeby ją wybrać. Drużyna wybiera jedną, a dwie pozostałe znikają, także w duecie. Napis nad ogniskiem mówi potem, co zostało wybrane.
- Kupiec: stań przy towarze, żeby kupić go za kryształy (mikstura, tarcza, pióro feniksa). Każdy towar raz.
- Drzwi za Tobą zamykają się na czas walki i otwierają po wyczyszczeniu sali.

## Sale i cele dodatkowe

Po walce przejdź przez świetlistą bramę. Po ośmiu sekundach cała drużyna przechodzi automatycznie. W zwykłych salach walczy od 5 do 15 stworzeń. Celuj w konkretnego wroga. Trzeci cios w zwarciu obejmuje sąsiadów w promieniu 3 bloków, moc broni sięga 5 bloków od celu, a ultimate uderza w całą grupę. Pomocnicy dalej atakują samodzielnie.

- W sali 4 podejdź do skrzyni przed zakończeniem walki. W jednej na cztery próby wyskoczy z niej mimik.
- Sala z kryształem: na środku stoi wielki kryształ w kolorze krainy. Fale wychodzą z czterech stron naraz, a strzałki na podłodze pokazują, skąd idą. Część wrogów biegnie prosto na kryształ i rzuca się na gracza dopiero, gdy ten podejdzie blisko. Trafienie wroga przerywa jego cios w kryształ. Pasek u góry pokazuje, ile życia zostało, a kryształ po drodze pęka i gubi kamienie. Jeśli przetrwa, każdy dostaje dodatkowe kryształy. Rozbicie go nie przerywa wyprawy, przepada tylko ta premia.
  Do sprawdzania: `/legendyadmin krysztal [loch]` zaczyna samą obronę kryształu, bez całej wyprawy i bez nagród.
- W sali 7 omijaj pas między rzędami płomieni. W sali 8 przeciwnicy mają więcej zdrowia.
- Skarbnik biega po całej sali i omija graczy. Co 5 sekund gubi mieszek kryształów (ma cztery, widać je jako ◆ nad jego głową), a z pustym workiem znika w dymie. Mieszek podnosisz, wchodząc na niego. Leży 15 sekund, przez ostatnie 3 mruga. Kto dogoni i pokona skarbnika, dostaje od razu wszystko, czego jeszcze nie zgubił. Mieszki, które leżą na koniec walki, same lecą do graczy. Zasady ruchu są w `Runaway`, mieszki w `Loot`, a ich model robi `resourcepack/legendy_loot.py`.
- Wynik od D do SSS zależy od czasu wyprawy i obrażeń poniesionych po uwzględnieniu tarczy.

## Król Goblinów w swoim obozie (lochy 1–5)

Król Goblinów siedzi na tronie nad placem obozu wojennego. Gdy wejdziesz, zeskakuje na dół i dalej chodzi po tej samej ziemi co Ty. Walczy toporem i byczymi rogami. Topór, który utknie w ziemi, i rogi, które wbiją się w pień, świecą na złoto: wtedy się go bije. Ma trzy popisy. Przed szarżą staje się przed jednym z czterech pni i odskakuje w ostatniej chwili, żeby rozpędzony wbił w niego rogi. Gdy wraca na tron i chowa się za murem tarcz, trzeba przeskakiwać fale i rozbić trzy bębny wojenne, bo dopóki biją, nic go nie rani. Gdy strzelają katapulty, bezpiecznie jest tam, gdzie głazy właśnie spadły, a ostatni głaz trafia prosto w tron. Po udanym popisie król leży ogłuszony. W drugiej fazie rogi i korona płoną, a topór wiruje.

To także pierwszy boss w samouczku. Tam ma mniej życia, bije trzy razy słabiej i z popisów robi tylko szarżę.

Do sprawdzania: `/legendyadmin krol [loch 1–5] [szarza|bebny|katapulty]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu król zaczyna od niego.

## Avar na dziedzińcu świątyni słońca (lochy 6–10)

Na cokole przed świątynią stoi posąg z lancą. Gdy wejdziesz, kamień pęka, a Avar zeskakuje na dziedziniec i wita Cię jak szermierz. Jest szybki: trzy razy rusza z lancą przez całą arenę, prosto tam, gdzie stoisz, kręci nią dookoła, strzela wachlarzem promieni i spada z samego słońca. Lanca, która utknie w kamieniu, świeci na złoto: wtedy się go bije. Za obeliskiem nie dosięgnie Cię ani lanca, ani promień. Avar ma trzy popisy. Gdy wzywa burzę piaskową, stajesz na zielonym pasie, bo tylko tam ściana piasku ma przerwę. Gdy osłania go kula światła, nic go nie rani, dopóki nie obrócisz trzech luster: wystarczy chwilę przy każdym postać, a oślepi go jego własny promień. Gdy promień słońca okrąża arenę jak wskazówka zegara, biegniesz w cieniu obelisków, a obelisk, który Cię osłonił, pęka i pada. Po udanym popisie Avar klęczy ogłuszony. W drugiej fazie rozpala się, unosi nad ziemią i sypie świetlistymi piórami. Na koniec znów jest z kamienia i rozsypuje się w piasek.

Do sprawdzania: `/legendyadmin avar [loch 6–10] [burza|lustra|promien]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu Avar zaczyna od niego.

## Skeld w swoim legowisku (lochy 11–15)

Skeld nie wchodzi do sali. Wisi na skraju przepaści, a walczy łapami, szyją i zionięciem. Bije się go po łapach i po głowie, gdy utkną w lodzie i zaświecą na złoto. Cztery razy w walce robi popis, który trzeba przeżyć inaczej niż samym unikiem: schować się za głazem przed oddechem, rozbić trzy lodowe serca, zanim pancerz wybuchnie, stanąć w przerwie lawiny i trzymać się ognia w zamieci. Po udanym popisie smok leży przez chwilę ogłuszony.

Do sprawdzania: `/legendyadmin smok [loch 11–15] [oddech|lawina|pancerz|zamiec]` zaczyna samą walkę ze Skeldem, bez wyprawy i bez nagród. Z nazwą popisu smok zaczyna od niego.

## Koronowany Krab na plaży laguny (lochy 16–20)

Na plaży widać tylko koronę w piasku. Gdy wejdziesz, wyrasta pod nią krab szeroki na 12 kratek, z ogrodem koralowym na grzbiecie. Chodzi bokiem i bokiem biega: czerwony pas pokazuje, którędy zaraz przebiegnie. Szczypce zamyka za Twoimi plecami, więc wtedy bezpiecznie jest tuż przy nim. Szczypce, które utkną w piasku, świecą na złoto: wtedy się go bije. Czasem zakopuje się i goni Cię pod piaskiem, a gdy wyskoczy, jest zasapany i odsłania głowę. Krab ma trzy popisy. Gdy przychodzi przypływ, wskakujesz na skałę koralową, a że każda wytrzyma tylko jedną falę, przed następną biegniesz na inną. Gdy zamknie się w skorupie, nic go nie rani, dopóki nie zwabisz go nad złoty gejzer, a drugi gejzer przewraca go na plecy. Gdy robi z plaży wir, biegniesz pod prąd i omijasz beczki, wraki i miny. Po udanym popisie krab jest oszołomiony. W drugiej fazie zapada noc, pancerz robi się granatowy, korale świecą, a z pyska lecą bańki. Na koniec zabiera go fala, a na piasku zostaje korona.

Do sprawdzania: `/legendyadmin krab [loch 16–20] [przyplyw|skorupa|wir]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu krab zaczyna od niego.

## Matka Zarodników na polanie (lochy 21–25)

Na środku polany, między muchomorami wielkimi jak wieże, stoi jajo. Gdy podejdziesz, pęka i wyrasta z niego Matka: czerwony muchomor wysoki na 13 kratek, z twarzą i z dwiema pięściami na pnączach. Nie rusza się z miejsca, ale zarasta coraz więcej polany. Z kapelusza skaczą jej córki, zakopują się, a wokół każdej rośnie czerwona grzybnia, która parzy. Rozbij córkę, a grzybnia uschnie. Pięść, która utkwi w ziemi, i głowa, gdy się zakaszle, świecą na złoto: wtedy się ją bije. Matka ma trzy popisy. Gdy pada deszcz zarodników, stajesz pod kapeluszem jednego z sześciu grzybów, a że ten, który Cię osłonił, zaraz się składa, przed następną ulewą biegniesz pod inny. Ostatnią ulewę przeczekasz tylko pod kapeluszem samej Matki. Gdy zamknie się jak pąk, nic jej nie rani, dopóki nie przetniesz czterech korzeni, które ją karmią, zanim odrosną. Gdy ktoś złapie zarazę, musi zanieść zarodnik do źródła, które akurat tryska, zanim pęknie. Po udanym popisie Matka więdnie na chwilę. W drugiej fazie rozkwita na fioletowo i zapada noc. Na koniec usycha, a cała polana zarasta kwiatami.

Do sprawdzania: `/legendyadmin matka [loch 21–25] [deszcz|korzenie|zaraza]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu Matka zaczyna od niego.

## Kragor w swoim kraterze (lochy 26–30)

Kragor stoi po pas w lawie i bije w skałę pięściami większymi od gracza. Pięść, która uderzy, na chwilę więźnie i świeci na złoto: wtedy się ją bije. Uderzenie obiema pięściami wysyła falę ognia, którą trzeba przeskoczyć. Cztery razy w walce robi popis: przed deszczem bomb staje się w zielonym świetle, przed rosnącą lawą skacze się z kolumny na kolumnę, a gdy zastygnie w skorupie, trzeba stanąć na złotym pęknięciu i odskoczyć, żeby uderzył w nie własną pięścią. Trzy pęknięcia rozbijają skorupę. Po udanym popisie Kragor leży ogłuszony i odsłania głowę.

Do sprawdzania: `/legendyadmin kragor [loch 26–30] [bomby|skorupa|lawa]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu Kragor zaczyna od niego.

## Jadeitowa Kitsune w nocnej świątyni (lochy 31–35)

Na belce najwyższej z sześciu czerwonych bram siedzi lisica i patrzy na Ciebie, a za nią wschodzi księżyc. Ma dziewięć ogonów i jadeitową maskę, jest trzy razy wyższa od Ciebie i nigdy nie jest tam, gdzie się jej szuka. Rozsypuje się w liście, a ślady łap na ziemi zdradzają, skąd zaraz wyskoczy: zejdź z czerwonego pasa. Uderza wszystkimi ogonami naraz, więc stań między pasami. Kręci się w kółko, więc odsuń się na kilka kroków. Rzuca wokół Ciebie krąg talizmanów, z którego trzeba wyjść jedyną przerwą, zanim się zamknie. Po każdym takim ciosie na chwilę traci dech i świeci na złoto: wtedy się ją bije.

Kitsune ma trzy popisy. Gdy siada wokół Ciebie dziewięć jednakowych lisic, uderz tę, która rzuca cień; fałszywa wybucha. Za drugim razem księżyc co chwilę zachodzi za chmurę, a za trzecim lisice zamieniają się miejscami i trzeba pilnować prawdziwej wzrokiem. Gdy pilnuje jej dziewięć ogników, nic jej nie rani, dopóki ktoś nie przebiegnie przez każdy z nich, a z każdym gaśnie jeden ogon. Gdy tańczy po lampionach, zapamiętaj kolejność i przebiegnij pod nimi tak samo. Po udanym popisie jest oszołomiona. W drugiej fazie jej futro i ogony stają w płomieniach i lisica wybiega także z bram. Po wygranej księżyc zachodzi, ze świątyni odlatują lampiony, robi się świt, a do lasu ucieka mały lis.

Do sprawdzania: `/legendyadmin kitsune [loch 31–35] [odbicia|plomienie|lampiony]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu Kitsune zaczyna od niego.

## Geodowy Strażnik we wnętrzu geody (lochy 36–40)

W środku ogromnej geody, pod kryształowym sklepieniem, przez które wpada słońce, leży kamienna kula wysoka na sześć kratek. Gdy podchodzisz, pęka i rozkłada się w latającą twierdzę z jednym okiem, dwiema pięściami, czterema skorupami pełnymi kryształów i sześcioma kryształowymi działami. Zamknięty w kuli toczy się po jaskini i odbija od ścian, a nic go wtedy nie rani: zejdź z czerwonej drogi. Otwarty strzela. Jego oko sunie tuż nad ziemią i świeci promieniem, który trzeba przeskoczyć. Działa ustawiają się w rzędzie i strzelają co drugie, a potem te pomiędzy, więc przechodź tam, gdzie właśnie błysnęło. Pięściami wbija w ziemię kryształy, które wybuchają jak gwiazdy. Po każdym takim ciosie stygnie i świeci na złoto: wtedy się go bije.

Strażnik ma trzy popisy. W Labiryncie promieni wisi pod stropem i puszcza promień, który odbija się od kryształów przy ścianach: najpierw widać całą jego drogę, a potem płonie ona naraz, więc stań między pasami. Na koniec spada na środek jaskini. W Geodzie zamyka się w kuli, a z podłogi wyrastają trzy kryształy. Posłuchaj, w jakiej kolejności grają, i rozbij je w tej samej; gdy trafisz w zły, pieśń zaczyna się od nowa. W Zawale uderza w strop, z którego lecą kamienne kolce: uskocz, a gdy ładuje działo, schowaj się za takim kolcem. Każdy wytrzymuje tylko jeden strzał. Po udanym popisie jest pęknięty i leży. W drugiej fazie w jaskini robi się noc, skorupa wybucha, a pod nią jest czarny i świeci na niebiesko. Otwiera się wtedy jak kwiat i kręci krzyżem z czterech promieni. Po wygranej rozpada się na kawałki, z jego serca wyrasta różowe kryształowe drzewo, a każdy kawałek zamienia się w jego kwiat.

Do sprawdzania: `/legendyadmin straznik [loch 36–40] [labirynt|geoda|zawal]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu Strażnik zaczyna od niego.

## Veyra na szczycie latającej wyspy (lochy 41–45)

Veyra siada na krawędzi wyspy i bije dziobem oraz skrzydłami. Dziób, który utknie w posadzce, i skrzydło, które właśnie spadło, świecą na złoto: wtedy się je bije. Co kilka ciosów odlatuje, krąży wokół wyspy i spada po innej stronie, obok gracza. W powietrzu nic jej nie zrani. Cztery razy w walce robi popis: w huraganie biegnie się pod wiatr od skały do skały, przed przelotem schodzi się ze świecącego pasa, a piorun, który goni gracza, trzeba zaprowadzić do trzech masztów. Naładowane maszty strącają ją na ziemię i zaczyna się druga faza. Po udanym popisie Veyra leży ogłuszona i odsłania głowę.

Do sprawdzania: `/legendyadmin veyra [loch 41–45] [huragan|piorun|przelot]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu Veyra zaczyna od niego.

## Nox w ruinach pod zaćmieniem (lochy 46–50)

Ruiny świątyni wiszą wśród gwiazd, a nad nimi świeci słońce. Gdy wchodzisz, nasuwa się na nie księżyc, robi się noc, a Twój cień odrywa się od stóp i płynie na środek. Wstaje z niego Nox: zabójca w kapturze, z maską w połowie jasną, w połowie ciemną, i z dwoma zakrzywionymi sztyletami. Umie wtopić się w posadzkę. Sunie wtedy do Ciebie jako ciemna plama i wyrasta za Twoimi plecami, więc zejdź z czerwonego półkola. Rzuca wachlarz noży, które wbijają się w posadzkę, a po chwili do niego wracają: za każdym razem zejdź im z drogi. Puszcza po ziemi sierpy księżyca, które trzeba przeskoczyć. Znika i pięcioma cięciami rysuje wokół Ciebie gwiazdę: zostań w jej środku, bo tam nic nie tnie, a potem uciekaj, bo właśnie w środek spada. Po każdym takim ciosie sztylety więzną mu w posadzce albo łapie oddech i świeci na złoto: wtedy się go bije.

Nox ma trzy popisy. W Ciemnicy gaśnie wszystko poza jedną gwiazdą, która wędruje nad areną. Trzymaj się jej zielonego kręgu, bo w ciemności coś tnie w plecy. Gdy w mroku błysną oczy, a przez krąg pobiegnie czerwona smuga, zejdź z niej, ale nie wychodź ze światła. W Zniczach jest samym cieniem i nic go nie rani. Weź płomień ze środka areny i zanieś go po kolei do trzech zniczy; cień goni tego, kto niesie, i go gasi. Od płonącego znicza też można wziąć ogień. Trzy znicze oddają Noxowi ciało i zaczyna się druga faza. W Oku nocy z nieba spada pięć filarów, a na księżycu otwiera się oko i strzela promieniem prosto w Ciebie. Schowaj się za filarem, w zielonym polu. Gdy filar się rozżarzy, uciekaj, bo zaraz pęknie i oślepi oko. Tak trzeba zrobić trzy razy. Po udanym popisie Nox klęczy oślepiony.

W drugiej fazie pokazuje dwie pozostałe twarze, śmiejącą się i płaczącą. Latają obok niego i tną razem z nim: ciosów w plecy jest trzy, noży siedem, a gwiazdy dwie. Dochodzi szachownica, w której czerwone pola zapadają się w pustkę. Po wygranej księżyc zsuwa się ze słońca i wraca dzień, a z Noxa zostaje mały cień w kapeluszu i z laską, który idzie do domu.

Do sprawdzania: `/legendyadmin nox [loch 46–50] [ciemnica|znicze|oko]` zaczyna samą walkę, bez wyprawy i bez nagród. Z nazwą popisu Nox zaczyna od niego.

## Koloseum

Wybierz slot 9 i kliknij PPM, aby otworzyć kompas Koloseum (plan z góry). Kliknij stanowisko: Wylęgarnię, Broń, Zbroję, Alchemika, Pomocników, Gildię, Próby Mistrzów, Ranking, plac albo wejście. LPM otwiera okno od razu, PPM przenosi na miejsce. Po przeniesieniu patrzysz na stanowisko, a przy Pomocnikach od razu otwiera się Twoja drużyna. Kliknij opiekuna prawym przyciskiem lub użyj Shift + PPM na slocie 1. Slot 7 otwiera menu Legend, a slot 8 (szmaragd) sklep mcoin. Kompas przenosi tylko osobę, która go używa, działa poza walką i nie częściej niż co 2 sekundy.

- Kuźnia pozwala wybrać jedną z ośmiu broni przed wyprawą.
- Ewolucje otwierają okno Twoja drużyna. Targ duetu i okno Duet otwierają wymianę: każdy daje jedną zapasową kopię, a zamiana rusza, gdy zgodzą się oboje. Wymiana wymaga partnera.
- Mapa lochów ma stronę dla każdej krainy: krajobraz z pięcioma lochami i bossem przed cytadelą. Zielony znaczek to loch ukończony, złoty to następny cel, kłódka to loch zamknięty. Klikasz loch (znaczek, budynek albo nazwę), a zielony przycisk na dole mówi, dokąd wejdziesz.
- Bestiariusz ma stronę dla każdej krainy: duży boss, dziesięciu przeciwników z ich rolami i podpowiedź, jak uniknąć najgroźniejszego ataku. Kliknięcie bossa pokazuje jego loch na mapie.
- Plac treningowy mierzy obrażenia podstawowych ataków bronią przez 10 sekund. Celuj w manekina i klikaj LPM na slocie 1. Trening nie daje nagród ani rang.
- Zlecenie dnia daje 150 kryształów i jedną miksturę Alchemika za pokonanie dowolnego głównego bossa. Wróć do pawilonu i kliknij skrzynię przed północą czasu polskiego. Każdy gracz odbiera własną nagrodę.
- Sala rekordów zapisuje osobisty najlepszy czas każdego lochu od tej aktualizacji. Wynik obejmuje przejścia przez bramy.
- Galeria Eclipse pokazuje wszystkie 165 najwyższych form i aktualne postępy gracza.

Koloseum (przebudowa z grudnia 2026) to okrągły plac w dwupiętrowym murze z arkadami, kolumnami i chorągwiami. Na przekątnych stoją cztery bastiony, a na ich dachach strażnicy krain. Pojawiasz się przy południowej bramie z trzema łukami i patrzysz na północ, prosto na wylęgarnię. Na środku leży róża wiatrów, miejsce spotkań. Środek placu jest pusty, a stanowiska stoją w zadaszonych salach po bokach. Po lewej jest kuźnia z paleniskiem, kowadłem i stojakami na broń, obok plac treningowy z manekinem. Po prawej jest ogród druida z pomocnikami. Lewy dół to biblioteka gildii z kroniką, prawy dół to sala prób mistrzów z podium i pucharami. W każdej sali stoi opiekun, z którym rozmawiasz PPM, a nad wejściem unosi się duży model: miecz, księga (czasem przewraca stronę), herb albo puchar. Wieczorem plac oświetlają latarnie. Portali regionalnych już nie ma: wyprawę zaczyna się z mapy lochów w menu. Po porażce kolejna próba zaczyna się od pierwszej sali.

Wylęgarnia to półokrągły amfiteatr z 8 tarasami. Każdy taras stoi 2 bloki wyżej i 5 bloków dalej niż poprzedni. Na tarasy prowadzą dwie szerokie klatki schodowe z balustradami. Każde ze 100 jajek stoi na własnym postumencie 3×3 ze złotym środkiem, a na jego przedniej ścianie wisi tabliczka z nazwą, krainą, rzadkością i ceną. Najtańsze jajka stoją na dole, najrzadsze na górze. Jajka są rozstawione na zakładkę, więc z miejsca pojawienia się, ze środka róży i z podnóża schodów widać górę każdego jajka.

W światach Legend nie pada deszcz ani śnieg i nie ma burz. Śnieg i lód nie tworzą się same; śnieg ułożony w mapach lochów zostaje.

## Aleje jajek

W menu Legend otwórz Wylęgarnię i strzałkami wybierz jedną z 10 dzielnic. Przycisk „Idź do jajek” przenosi na tarasy. Podejdź do jajka, spójrz na nie i kliknij PPM. Okno jajka pokazuje cenę, pięć możliwych wyników z aktualnymi szansami i pasek gwarancji. Kliknij ×1, ×4 albo ×10, aby wykluć pomocników. Po 29 próbach bez najwyższego wyniku kolejne jajko gwarantuje swoją najrzadszą postać.

Shift + LPM na pomocniku łączy dwie zapasowe kopie i podnosi poziom ulepszenia postaci o 1. Poziomy ulepszenia idą od 1 do 6.

W duecie oboje wybierzcie różne duplikaty przez Shift + PPM. Sprawdźcie obie nazwy na szmaragdzie i potwierdźcie lewym przyciskiem. Prawy przycisk anuluje wymianę. Zmiana oferty kasuje potwierdzenia. Wymiana przenosi kopię, a postęp podstawowej postaci pozostaje u właściciela.

## Tęczowe jajko i postacie Ultimate

Cel na koniec gry (decyzja Fiqa z 23.12.2026). Jajko unosi się nad ołtarzem między placem a Wylęgarnią i otwiera się po ukończeniu lochu 50. Nie kosztuje kryształów, tylko 10 tęczowych skorupek, a te dają Próby Mistrzów:

- Koszmar w lochach 41–50: 3 za bossa,
- Boss Rush: 1 za co drugiego bossa, czyli 5 za całą serię,
- Wieża: 2 za co piąte piętro, od nowa każdego dnia,
- Rajd świata: 5 za pierwsze zwycięstwo dnia.

W jajku jest 5000 kryształów (55%), losowy pomocnik Legendarny (25%), Mityczny (12%), Sekretny (3%) albo postać Ultimate (5%). Trzydzieste jajko z rzędu bez postaci Ultimate daje ją na pewno, a dopóki którejś brakuje, zawsze trafia się nowa. Dokładne szanse następnego jajka pokazuje jego okno.

Tęczowa koniczyna podnosi szansę na postać Ultimate z 5% do 7,5% na 3 jajka (o tyle rzadsze są kryształy). Jedna w tygodniu jest za darmo, za cały Boss Rush. Kolejne można kupić w oknie jajka za 30 mcoinów i to jedyna rzecz w Legendach za mcoiny.

Otwieranie trwa około 14 sekund, a Shift je skraca. Nagroda jest zapisana, zanim się zacznie, więc nie ginie, gdy gracz wyjdzie albo zacznie walkę. Drużyna obok gracza i boczny panel pokazują ją dopiero, gdy jajko się otworzy (`Roster.secret`). W lobby otwiera jeden gracz naraz, drugi patrzy.

Dziesięć postaci opisuje `Ultimate.java`, zasady jajka `UltimateEgg.java`, a źródła skorupek `Shells.java`. Mają 2 albo 3 żywioły, wykluwają się na poziomie 30 z ulepszeniem ▲3 i są o około 11% silniejsze od Sekretnych. Wymienić je można tylko na inną postać Ultimate. Modele i szkielety robi `resourcepack/v2/ultimate.py`, okno jajka `resourcepack/legendy_gui_rainbow.py`.

Do sprawdzania: `/legendyadmin skorupki <ilość>` dodaje skorupki, a `/legendyadmin ultimate` sprawia, że następne tęczowe jajko na pewno da postać Ultimate.

## Wyprawy

Na każdej stronie jest pięć dungeonów. Brama wzmacnia pierwszy cios, Krypta leczy po trzech trafieniach, Labirynt nagradza zmianę broni, Skarbiec daje dodatkowe kryształy, a Cytadela przyspiesza drugą fazę bossa. Każda z 10 dzielnic ma własnego bossa, a każdy z pięciu poziomów dzielnicy ma swój biom. Poziom trudności rośnie wraz z numerem wyprawy.

Plugin tworzy nowy świat `legendy_koloseum_v8` dla przebudowanego Koloseum. Stary świat pozostaje na dysku. Kolekcje są zapisane w danych graczy. Do gry potrzebne są Core, Hub, Legendy i aktualna paczka zasobów. Do zaproszeń potrzebny jest również plugin Znajomi.

## Kolekcja

Pomocnicy w menu Legend otwierają okno **Twoja drużyna**: trzy karty (żywioł w lewym rogu, ulepszenie ▲ w prawym, siła pod imieniem), pod nimi bonus drużyny, a w prawym górnym rogu siła całej drużyny razem z bonusami.

- **Zmień** pod kartą pokazuje, kogo możesz wziąć za tę postać i o ile drużyna będzie wtedy silniejsza albo słabsza. Potem widzisz porównanie i dopiero **Zamień** coś zmienia. **Dodaj** wstawia postać na wolne miejsce od razu.
- LPM na swoim pomocniku otwiera jego kartę, PPM zdejmuje go z drużyny albo do niej wkłada. Tak samo działa klik na własnym pasku (sloty 2–4), gdy okno jest otwarte. Ostatni pomocnik zostaje. Gdy drużyna jest pełna, okno **Za kogo?** pyta, kogo zastąpić.
- **Karta**: po lewej ulepszenie i jego cena (kryształy albo 2 kopie), w środku obracająca się postać i siła, po prawej żywioł i bonus, który do niego należy. Klik w postać zatrzymuje obracanie.
- **Najlepsi** układa najsilniejszą drużynę z tych, których masz, i pokazuje zmianę siły. Nic się nie zmienia, dopóki nie klikniesz **Ustaw ten skład**. Szara korona znaczy, że masz już najlepszą.
- **Kolekcja** pokazuje tylko tych, których masz, po 12 na stronie: najpierw drużyna, potem od najsilniejszych. U góry wybierasz żywioł. **Album** to wszyscy pomocnicy gry, strona na dzielnicę; przy nieodkrytych stoi numer jajka, a klik je otwiera.
- Klik w pasek bonusu pokazuje wszystkie dziewięć bonusów. Klik w bonus układa najsilniejszy skład, który go ma.
- Zębatka otwiera Ustawienia kompanów.

Każdy nowy pomocnik ma zdolność swojej klasy i premię z biomu. Przycisk Pomocnicy w oknie wyklucia otwiera kartę nowej postaci.

| Dzielnica | Boss | Atak |
|---|---|---|
| Zielona Dolina | Król Goblinów | Pas uderzenia toporem |
| Złote Wydmy | Avar, Złota Lanca | Krzyż klątwy |
| Kraina Lodu | Skeld, Smok Szronu | Krąg i pierścień |
| Koralowa Rafa | Koronowany Krab | Zaciskające się szczypce |
| Grzybowy Las | Matka Zarodników | Dwie chmury zarodników |
| Kuźnia Magmy | Kragor, Żywy Wulkan | Pęknięcia lawy po przekątnych |
| Bambusowy Gaj | Jadeitowa Kitsune | Pasy bambusa |
| Kryształowe Groty | Geodowy Strażnik | Rdzeń i romb |
| Wyspy Burz | Veyra, Smok Burzy | Falująca linia pioruna |
| Astralne Ruiny | Nox, Skoczek Cienia | Szachownica pustki |

## Minibossowie i kontry

Strażnik Bramy zaznacza koło wokół gracza, Egzekutor uderza po przekątnej, a Czempion tworzy krzyż. Każdy z nich ma jeden wzór ataku. Na poziomie 10 boss przeplata trzy wzory, a po przemianie dodaje czwarty. Po udanym uniku całej drużyny trafienia bronią gracza przez 2 sekundy otrzymują premię 50%. Zamrożenie opóźnia atak, a przerwanie go zdolnością nie uruchamia kontry.

## Ulepszenia pomocników (dawniej ewolucje)

Każdy z 165 pomocników zaczyna w formie Normal. W grze formy nazywają się teraz poziomami ulepszenia 1–6 ze strzałką ▲. Kolejny poziom kupisz na karcie pomocnika (LPM na nim) za kryształy albo za dwie zapasowe kopie, przyciskiem pod ceną. Dotychczasowy Diament staje się Rainbow, a Pryzmat staje się Awakened. Liczba gwiazdek zostaje bez zmian. Każda gwiazdka zwiększa moc o połowę wartości bazowej. Premie aktywowane przy użyciu umiejętności pomocnika sumują się.

| Forma | Cena w kryształach | Dodatkowa premia |
|---|---:|---|
| Shiny | 100 | +4 energii ultimate |
| Rainbow | 200 | Odnowienie krótsze o sekundę |
| Awakened | 300 | Jeden dodatkowy znak podwójnego trafienia |
| Divine | 400 | +8 osłony, maksymalnie 35 |
| Eclipse | 500 | Dodatkowe obrażenia równe mocy pomocnika |

## Drużyna trzech pomocników

Od 23.12.2026 w walce jest najwyżej 3 pomocników (wcześniej 4), żeby przy ich dużych atakach było widać, co się dzieje. Trzech bije tak mocno jak dawniej czterech: moc, leczenie, osłona, znaki i energia od pomocników są większe o jedną trzecią (`Roster.basePower`, `Battle.prepareCast`, `Affinity.enhance`). Zamrożenie trwa tyle co wcześniej, bo dłuższe zatrzymywałoby bossa na stałe. Kto miał czterech, temu przy wejściu zostaje trójka najsilniejsza razem (liczą się też synergie), a czwarty wraca do kolekcji ze wszystkim, co miał (`Roster.shrink`).

O kolejności dużych ataków decyduje `CastQueue`. Następny rusza po końcu poprzedniego. Długie ataki (od ▲3, a najbardziej ▲5 i ▲6) wpuszczają następny trochę wcześniej, gdy ktoś czeka, żeby drużyna nie traciła przez czekanie siły. Zwykle widać wtedy najwyżej dwa ataki naraz.

## Bonusy drużyny (synergie)

Żywioł znajdziesz na karcie pomocnika. Pasek pod kartami w oknie Twoja drużyna mówi, jaki bonus działa i ile siły jest wart, a po najechaniu widać jego prawdziwy efekt. W jednej sali aktywuj kolejno dwie pasujące zdolności w odstępie do 4 sekund. Kolejność jest dowolna. Po udanej kombinacji zacznij nową parę. Każdy gracz ma własne kombinacje.

- Ogień + Wiatr wywołują Ogniste tornado. Zadaje dodatkowo trzykrotność mocy drugiego pomocnika.
- Woda + Piorun tworzą Łańcuch burzy. Zadaje dodatkowo dwukrotność mocy i nakłada trzy znaki. Oba ataki obszarowe rażą także pobliskich wrogów w promieniu 6 bloków.
- Lód + Cień tworzą Mroźną otchłań. Dodaje 2 sekundy zamrożenia do limitu 5 sekund i 13 osłony.

Gdy w drużynie masz co najmniej trzech pomocników tego samego żywiołu, użycie mocy jednego z nich daje dodatkowy efekt. Ogień podpala, Wiatr dodaje 16 energii, Woda przywraca 9 zdrowia, Piorun dodaje znak, Lód wydłuża zamrożenie o sekundę, a Cień uderza za dwukrotność mocy.

## Przemiany bossów

Pierwsza faza kończy się przy 50% życia, a w Cytadeli przy 70%. Nadmiar obrażeń z ostatniego ciosu nie przechodzi do następnej fazy. Przez dwie sekundy boss zmienia postać i przerywa bieżący atak. Wykorzystaj ten czas na ustawienie się. Po przemianie pasek życia zmienia kolor na fioletowy. Boss rozpoczyna drugą fazę specjalnym atakiem z ostrzeżeniem trwającym 2,5 sekundy. Powtarza go co cztery ataki.

| Boss | Druga forma | Jak uniknąć trafienia |
|---|---|---|
| Król Goblinów | Król Żelaznych Kłów | Zostań w środkowym pasie areny. |
| Avar | Serafin Słońca | Wejdź między promienie, z dala od środka. |
| Skeld | Skrzydła Zamieci | Biegnij do środka areny. |
| Koronowany Krab | Cesarz Głębin | Wejdź między pierścienie, 3–6 bloków od środka. |
| Matka Zarodników | Rozkwit Zarazy | Omiń środek i sześć stref wokół niego. |
| Kragor | Otwarty Rdzeń | Odejdź od środka i przekątnych. |
| Jadeitowa Kitsune | Dziewięć Płomieni | Wejdź w przerwę między falami ognia. |
| Geodowy Strażnik | Pryzmat Pustki | Wyjdź poza romb, unikając krzyża. |
| Veyra | Korona Piorunów | Trzymaj się przerw między zygzakami. |
| Nox | Trzy Oblicza Nocy | Oddal się od trzech widm, bezpieczny jest sam środek. |

## Gildie i punkty gildii

Gildię otwierasz kafelkiem Gildia w menu Legend albo komendą `/legendy gildia`. Gracz bez gildii widzi ekran z przyciskiem „Załóż gildię” (nazwę dopisujesz na czacie: `/legendy gildia stworz NAZWA`, 3–16 znaków: małe litery a–z, cyfry, `_`) i listę zaproszeń z przyciskami Dołącz / Odrzuć. Zaproszenie jest ważne 5 minut; można też kliknąć [Dołącz] w wiadomości na czacie albo wpisać `/legendy gildia dolacz NAZWA`.

Za zwycięstwa w lochach i wyzwaniach każdy dostaje punkty gildii (PG) do własnego portfela: kampania 50–295 PG, Koszmar 200–690 PG, Boss Rush i Wieża 80–227 PG, Rajd 250 PG (+1000 PG premii raz dziennie po wspólnym celu serwera). PG wpłaca się do skarbca gildii; wpłaty są stałe.

- Furia daje 3% obrażeń broni za węzeł. Korona przywraca 10 energii za krytyk.
- Bastion zapewnia na początku sali co najmniej 3 osłony za węzeł. W duecie liczy się wyższy poziom. Korona daje 12 osłony przy perfekcyjnym uniku.
- Więź daje 5% do mocy aktywnej pomocnika za węzeł. Korona odnawia moc broni po połączeniu żywiołów.

Premie wchodzą w życie od następnej wyprawy. Ceny węzłów: 10 000, 25 000, 25 000, 60 000, 90 000, 90 000 i 250 000 PG (cała gałąź 550 000 PG).

## Okna gildii

Okno Gildii pokazuje jej nazwę, twoją rangę i sześć dużych kafelków, a na każdym najważniejszą liczbę: Drzewko (ile ulepszeń kupionych), Skarbiec (ile punktów), Członkowie (ilu online), Ranking (twoje miejsce), Bossowie (ile wygranych) i Kronika (kiedy był ostatni wpis). Pod nimi są Zaproś (lider i zastępcy) albo Mój profil (zwykły członek), Statystyki oraz Zarządzaj albo Opuść. Pasek na dole to trzy bonusy, które gildia ma teraz w walce.

- **Rangi.** Lider może wszystko. Zastępca zaprasza graczy, usuwa zwykłych członków i ustawia wspólny cel. Lider mianuje i degraduje zastępców, przekazuje przywództwo (sam zostaje wtedy zastępcą) i kupuje ulepszenia. Robi się to w profilu gracza (kliknij go na liście członków). Usunięcie, zmiana rangi, przekazanie władzy i opuszczenie gildii mają osobne pytanie „czy na pewno”.
- **Drzewko.** Trzy kolumny (Furia, Bastion, Więź), czytane od dołu; linie pokazują, co jest potrzebne wcześniej, a liczba obok to cena w tysiącach. Jasna płytka z haczykiem = kupione, złota ramka = można kupić, szara ramka = za mało punktów w skarbcu, przygaszona = najpierw to, co pod spodem. Kliknięcie pokazuje ulepszenie z bliska: bonus teraz i po zakupie oraz przycisk „Kup za …”, który pyta jeszcze raz („Na pewno? Kliknij”). Serwer przy zakupie znowu sprawdza rangę lidera i saldo. Lider lub zastępca może ustawić ulepszenie jako wspólny cel (chorągiewka).
- **Skarbiec.** Saldo gildii, wspólny cel z paskiem, przyciski 100, 500, 1 000, 5 000, Wszystko i Inna kwota (`/legendy gildia wplac 2500`, też `2,5k`). Szare są te, na które nie masz punktów. Kliknięcie celu wpłaca tyle, ile brakuje. Przed każdą wpłatą widać, ile zostanie tobie i ile będzie w skarbcu.
- **Ranking wpłat** liczy wpłaty z zapisanym graczem (także osób, które już odeszły). Medale za miejsca 1–3, równe kwoty mają to samo miejsce.
- **Statystyki**: w skarbcu + wydane na drzewko = razem wpłacone, a pod spodem kupione ulepszenia, wygrane walki i liczba osób z wpłatą. Najstarsze wpłaty nie mają zapisanego gracza, dlatego ranking może mieć mniej niż „razem wpłacone”; okno mówi o tym wprost.
- **Kronika** ma cztery zakładki: Wszystko, Skarbiec, Skład i Bossowie. Każdy wpis to ikona, gracz, co zrobił i kiedy (dziś, wczoraj albo data, czas polski). Zapisują się: założenie, wpłata, dołączenie, odejście, usunięcie, zmiana lidera, zmiana rangi, zakup ulepszenia, wygrana walka, ustawienie celu i zebranie kwoty na cel. Stare wpisy (ostatnie 90 sprzed przebudowy) zostają; nowe mieszczą się w 240 ostatnich.
- **Bossowie** pokazuje liczbę wygranych walk, dzisiejszy Rajd świata z paskiem i podium trzech najlepszych łowców.

Serwer przechowuje salda, wpłaty, drzewka, rangi, kronikę i rajd w pliku guilds.properties w katalogu danych pluginu (opis kluczy: `docs/legendy-przebudowa.md`, „Gildie: dane”).

## Ratunek w duecie

Po wykorzystaniu ewentualnego odrodzenia Feniksa pierwszy śmiertelny cios powala trafionego gracza. Drużynie zostaje 35 ❤. Partner ma 15 sekund, by przytrzymać Shift przez 3 sekundy w promieniu 3 bloków. Udany ratunek przywraca 25 ❤. Można go użyć raz na całą wyprawę.

## Wyzwania po kampanii

Każdy uczestnik potrzebuje wyniku 50. lochu w Sali rekordów. Otwórz kafelek Próby Mistrzów w menu Legend i wybierz próbę z listy po lewej. Zasady pokazuje najechanie na duży obrazek, a nagrody najechanie na skrzynię. Potem kliknij „Rozpocznij”.

- Koszmar pozwala wybrać loch z dwukrotnym zdrowiem przeciwników.
- Boss Rush prowadzi przez 10 kolejnych bossów. Pomiędzy walkami wraca 10 ❤.
- Wieża powtarza cykl bossów ze wzrastającym mnożnikiem zdrowia i zapisuje osobisty rekord piętra.
- Rajd świata łączy wyniki osobnych wypraw solo i duetów. Pokonajcie łącznie 30 wcieleń Noxa przed północą czasu polskiego. Każdy uczestnik zwycięskiej walki może po osiągnięciu celu kliknąć rajd ponownie, by odebrać 1000 PG raz dziennie.

## Sterowanie i wylęgarnia

W Koloseum slot 9 otwiera kompas Koloseum, a slot 7 menu Legend z Mapą lochów, Pomocnikami, Wylęgarnią, Bronią, Zbroją, Gildią, Próbami Mistrzów, Statystykami i powrotem do lobby. Otwórz Wylęgarnię w menu albo podejdź do jajka i kliknij PPM z bronią. Po wybraniu jajka zobaczysz pięć możliwych wyników, ich szanse i oznaczenia odkrytych pomocników. Przyciski ×1, ×4 i ×10 wykluwają za kryształy.

LPM z bronią dystansową pokazuje strzał także poza placem treningowym. PPM na broni lub pomocniku pozwala obejrzeć efekt umiejętności w lobby. Próby nie dają kryształów ani doświadczenia.
