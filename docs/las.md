# Przeklęty Las

**W budowie od 23.12.2026.** Do Lasu wchodzą tylko Właściciel i Admin (uprawnienie `mchosting.budowa.wejscie`). Od 26.12.2026 nie ma go w hubie ani w menu gier: jego miejsce zajęła gra „Jak złowić Lewiatana”. Aby otworzyć Las dla wszystkich, usuń `"las"` ze zbioru `GAMES` w `core-api/.../UnderConstruction.java` i dodaj mu wejście w hubie oraz kafelek w menu (dawne, z sową, są w historii gita, PR 317).

Wpisz `/las`. W leśnym lobby kliknij PPM wełnę, żeby wybrać limit drużyny. Zielona oznacza grę solo, niebieska 2 osoby, żółta 4, czerwona 6. Ponowne kliknięcie opuszcza kolejkę. Start po 15 sekundach, przy komplecie za maksymalnie 5 sekund. Mniejszy skład też wystartuje.

Pierwsza osoba w kolejce może raz wpisać `/las zapros`. Zaproszenie trafia do wszystkich znajomych w hubie i wydłuża odliczanie do 30 sekund. Dołącz przez menu znajomych przed startem. Kolejki są publiczne. W lobby kliknij kupca, postać klasy lub pulpit z rankingiem. Za polami wyboru drużyny zobaczysz modele potworów.

Każda drużyna ma własny obóz, pogodę, czas i zapasy. Po starcie skład jest zamknięty. Komenda `/las wyjdz` przenosi do hubu. Wyjście ostatniej osoby kończy wyprawę.

Przez 45 sekund dnia zbieraj prawym przyciskiem myszy drewno ze świerków i czerwone grzyby. Każde miejsce daje jeden zasób dziennie całej drużynie. Grzyby dodają po 5 żaru o zmierzchu. Kliknij PPM ognisko, aby wymienić drewno na 15 żaru. Kucając, wydasz 4 drewna na ulepszenie obozu. Każdy z trzech poziomów zmniejsza straty od duchów o 2 na punkt ich życia.

Noc trwa 30 sekund. Ogień zużywa 1 żaru na sekundę. Kliknij PPM blok szmaragdu, lazurytu lub złota, aby trafić najbliższego ducha na danej ścieżce. Pan Mgły pojawia się co 10 nocy i w finale. Wymaga pięciu trafień. Utrzymaj żar powyżej zera do końca 99. nocy.

## Klasy i budowa

Za dnia kliknij PPM blok za miejscem startu. Dąb wybiera Drwala (domyślnie, 2 drewna z drzewa), cegły Budowniczego, ametyst Strażnika (2 obrażenia od runy). Klikając za dnia kolorową runę, stawiasz na jej ścieżce jednorazową zaporę za 2 drewna, a jako Budowniczy za 1. Zapora pochłonie jeden punkt życia pierwszego ducha.

## Chatki i krypta

Za stanowiskami klas są dwie chatki. W każdej beczka daje 2 drewna, a magnetyt przenosi do wspólnej krypty. Przejdź prawym, potem lewym przejściem. Kliknij płaczący obsydian po 4 grzyby. Magnetyt przy skarbie lub przy wejściu przenosi do ogniska. O zmierzchu wszyscy w krypcie automatycznie wracają. Skrytki odnawiają się o świcie.

## Rogaty Strażnik

Mapa ma 145 × 145 bloków. Cztery drogi z ogniska prowadzą po około 48 blokach do kopalni, tartaku, cmentarza i wieży. Wyprawa losuje wolną arenę. Układy różnią się kierunkami dróg do lokacji, położeniem chatek i rozmieszczeniem świerków. Mogą się powtarzać. W każdej lokacji znajdziesz beczkę z drewnem. W wieży wejdź po schodach na platformę.

Nocą Rogaty Strażnik krąży wokół ogniska i ściga najbliższego gracza poza strefą ochronną (około 7 bloków od ognia). W drużynie schwytany gracz zostaje powalony na 20 sekund. Kucaj przez 3 sekundy w promieniu 3 bloków od niego, aby go uratować. Współrzędne w komunikacie są liczone od ogniska. Po upływie czasu lub od razu w grze solo gracz wraca do obozu za 10 żaru. Wyceluj w Strażnika z odległości do 18 bloków i naciśnij F (zamiana rąk). Trafienie przerywa polowanie na 5 sekund. Pudło również zużywa błysk.

Każdy zaczyna z 3 błyskami. Za dnia przy stole obok ogniska PPM wytwarza baterię za 2 drewna (+3 błyski, maksymalnie 6). Shift + PPM wzmacnia obóz za 4 drewna.

## Plecak i gotowanie

Ścięte świerki odrastają o świcie. Drewno i grzyby z lasu trafiają do osobistego plecaka. Podejdź na 5 bloków do ogniska, by oddać zbiory drużynie. Skrytki zasilają obóz bezpośrednio. PPM na krośnie wydaje 3 drewna na 6 dodatkowych miejsc (6 → 12 → 18).

Co 5 sekund tracisz 2 punkty sytości. Przy zerowej sytości tracisz też 1 żaru z ogniska co 5 sekund. Kliknij PPM kocioł obok ogniska, aby ugotować i zjeść zupę z jednego wspólnego grzyba (+45 sytości, limit 100). Gotuj przed zmierzchem, bo nadmiar grzybów wtedy zasila ognisko.

## Wydarzenia

Co trzecią noc kolejno występują Krwawy Księżyc (dwa razy więcej duchów), Burza (ogień zużywa dodatkowe 10 żaru na noc), Zaćmienie (ciemność), Zamieć (utrata 5 sytości zamiast 2 poza obozem) i Noc duchów (widma okresowo znikają, aż podejdą na 6 bloków). Cykl powtarza się co 15 nocy. Ostrzeżenie pojawia się 15 sekund przed zmrokiem.

## Sprawdzenie na Paper

Świat tej wersji to `przeklety_las_v6`. Wymuś aktualną paczkę zasobów dla modeli Widma i Pana Mgły. Wgraj MchostingCore, aktualny MchostingHub i MchostingLas. Na istniejącej wyspie odśwież portale. Sprawdź dołączenie znajomego przed startem, ratowanie, izolację zapasów dwóch wypraw, każde z trzech zaklęć i powrót do hubu. Po wyjściu wszystkich wejdź ponownie i sprawdź start od dnia 1 z 60 żaru.

## Dziennik i sklep

Wpisz `/las sklep` podczas gry. Książka pokazuje oba salda, rekord, odznaki i postęp dzienny. Za każdą pełną noc od zmierzchu do świtu dostajesz 10 leśnych monet. Pierwsze osiągnięcie 10, 25, 50 i 99 pełnych nocy w jednej wyprawie daje odznakę i odpowiednio 20, 50, 100 i 198 monet. Wyjście zeruje bieżącą serię. Każdego dnia według czasu polskiego możesz zdobyć dodatkowo po 25 monet za 3 pełne noce i 10 udanych zbiorów drzew lub grzybów.

| Oferta | Koszt jednorazowy | Działanie |
| --- | --- | --- |
| Zielarz | 100 leśnych monet | 2 grzyby ze zbioru |
| Leśniczy | 250 mcoinów | 3 drewna z drzewa |
| Kieszenie | 120 mcoinów | 6 dodatkowych miejsc ponad obecny rozmiar plecaka |
| Szybkie zbiory | 160 mcoinów | 1 dodatkowe drewno z drzewa, również z Leśniczym |
| Błękitny płomień | 60 mcoinów | Niebieski błysk latarki |
| Kwiat wiśni | 90 mcoinów | Płatki w świetle latarki |

Po wybraniu oferty potwierdź zakup zielonym przyciskiem. Czerwony wraca bez zakupu. Posiadane opcje włączasz za dnia w sklepie. Mleko wyłącza efekty i dodatki oraz przywraca klasę Drwala. Leśne monety i odznaki zapisują się w danych gracza Paper, zakupy za mcoiny na koncie sieci.

`/las ranking` pokazuje po 10 najlepszych składów według liczby kolejnych pełnych nocy. Zmiana składu rozpoczyna nową serię. Aktywacja Leśniczego, Kieszeni lub Szybkich zbiorów włącza dla całego obozu osobny ranking Plus do końca wyprawy i zeruje drużynową serię. Efekty latarki nie zmieniają rankingu.

## Sygnał Świtu • drugie zakończenie

Za dnia kliknij PPM Igę w kopalni, Jana w tartaku i Mirę na cmentarzu. Możecie się rozdzielić. Każdy ocalony wraca do obozu i przekazuje drużynie część historii Strażnika oraz element potrzebny do uruchomienia radia.

Na dwóch przeciwnych drogach blisko obozu czekają lis i wilk. Za dnia kliknij zwierzę PPM, aby wydać jeden grzyb ze wspólnych zapasów. Lis przynosi grzyb o świcie, wilk dodaje 5 żaru o zmierzchu. Oba zwierzęta zostają do końca wyprawy. Możesz ukończyć misję bez oswajania zwierząt.

Radio to szafa grająca obok kotła. Po uratowaniu całej trójki kucnij i kliknij radio PPM, aby zużyć 6 drewna na naprawę. Każdy gracz oddaje lub cofa głos przez PPM na radiu za dnia, gdy pozostało co najmniej 10 sekund do nocy. Jednomyślna decyzja rozpoczyna ośmiosekundową ewakuację. O zmierzchu głosy wygasają, a radio pozostaje naprawione. Można też zostać do 99. nocy. Ewakuacja zachowuje wyniki za faktycznie przetrwane noce.
