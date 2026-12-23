# Legendy • Pomocnicy V2.1

Rozpakuj całe archiwum i otwórz Galeria.html w przeglądarce. Szukaj po ID lub nazwie i filtruj według synergii. Strzałki przełączają postacie. Kliknięcie renderu otwiera go w pełnej rozdzielczości. Porównanie z wersją 806fcd1c wymaga podczas generowania kopii poprzedniego ZIP-u w build/Legendy-V2-806fcd1c.zip.

Nowe sylwetki korzystają też z obrotów pojedynczych brył. Modele w locie mają dodatkowe 0,52 bloku prześwitu w pozycji spoczynkowej wyprawy. Ułożenie skrzydeł jest stałe, ruch całej postaci pochodzi z istniejącej animacji serwera. Nie zmieniono tras, kolizji ani mechaniki walki. Wzrost w manifeście obejmuje skrzydła, rogi i zawieszone ozdoby.

## Zawartość

Legendy-V2-pack.zip to nakładka na istniejący resourcepack. W kliencie umieść ją nad bazową paczką. Przy integracji w repozytorium korzystaj z różnicy commitu V2. Pliki źródłowe w archiwum przedstawiają stan w chwili eksportu. Nie zastępuj nimi nowszych wersji generatora Claude’a.

Wewnątrz nakładki w assets/mchosting znajdują się modele models/item/legendy, definicje items/legendy i tekstury textures/item/legendy/v2. Każda forma ma własną teksturę 128 × 128 z kaflami materiałów 16 × 16. W previews są przezroczyste rendery 448 × 448, w atlasy po pięć linii ewolucji na planszę. Kadry dopasowano do sylwetek. Liczby pod nimi oznaczają docelową wysokość w blokach.

manifest.json podaje ID, nazwę projektu graficznego, synergię, klasę rozmiaru, formę, klucz pliku, wysokość i liczbę brył. Nazwy koncepcyjne nie zmieniają tekstów Roster ani menu. ID są indeksowane od zera. Synergie zachowują przypisanie Affinity.of(id) według id % 15. Nie zmieniono gwiazdek, danych, umiejętności, cen ani bonusów. Ewentualna relacja cen 1 do 5 jest osobnym zadaniem.

| Forma | Gwiazdki | Geometria | Dziedziczy |
|---|---|---|---|
| I | 0–1 | hN | hN_s1 |
| II | 2–3 | hN_s2 | hN_s3 |
| III | 4–5 | hN_s4 | hN_s5 |

Portrety big zachowują swój transform GUI. Cienie shadow_hN korzystają z brył formy I. Rozmiary 0–5 odpowiadają kolejno małym, zwierzętom, humanoidom, epickim, legendarnym i gigantom. Tabela HEIGHTS w build.py określa wszystkie 18 wysokości.

## Odtworzenie w repozytorium

W katalogu resourcepack z Pythonem 3, Pillow i NumPy wykonaj kolejno

    python -m v2.release
    python -m v2.package

Pierwsze polecenie przebuduje modele, sprawdzi powiązania, geometrię i wysokości, następnie wyrenderuje PNG i zapisze manifest. Drugie złoży plansze i oba ZIP-y w build. Do samych modeli wystarczy python -m v2.build z Pillow. Pełny generator.py wywołuje ten sam moduł. Starszy kod ewolucji dostarcza tylko współdzielone materiały. Nie wywołuj osobno dawnych companions ani evolutions z listą bohaterów.

## Kontrola w grze przed publikacją

Wysokość oznacza rozpiętość całej geometrii w spoczynku na wyprawie, łącznie z rogami i ozdobami. Skala fixed kompensuje mnożnik Expedition 1,3 + 0,18 × gwiazdki. Przesunięcie podnosi duże modele nad grunt. Atak nadal chwilowo powiększa model o 20%. Galeria i wykluwanie stosują własne mnożniki.

Sprawdź w kliencie 0–5 gwiazdek, ikony, portrety, cienie i orientację przy wykluwaniu. Obejrzyj czterech gigantów w ruchu i ciasne przejścia. Przy rozstawie drużyny co 1,45 bloku szerokie skrzydła mogą na siebie zachodzić. Formacja i logika walki pozostają bez zmian. Testy generatora i render programowy nie sprawdzają zachowania klienta ani wydajności serwera.

## Szkielety postaci

Plik v2/skeletons.json zawiera 165 linii. Pole shared wymienia części wspólne trzech form. Każda forma ma własny klucz modelu i drzewo bones. Numery elements są indeksami od zera w tablicy elements odpowiedniego modelu, np. h45_s4. Dla nieparzystych gwiazdek korzystaj z modelu rodzica. Punkt pivot podano w globalnych współrzędnych modelu przed transformacją display. Oś Y biegnie w górę, przód to +Z, .L oznacza dodatnie X z perspektywy postaci, .R ujemne.

Ludzie (people.py) nie mają skrzydeł, bo żaden z nich nie lata (decyzja Fiqa z 23.12.2026). To, co noszą na plecach, rysuje backs.py: peleryny, kołczany, zwój, bęben, kosz i plecaki. Nic z tego nie wystaje na boki. Rodzaj wybiera trzecie słowo kostiumu w people.py, a po dwukropku można podać znak na pelerynie, np. regal:disc.

Root jest korzeniem. Spine niesie tułów i kończyny. Head dziedziczy po neck lub bezpośrednio po spine. Front to przednie łapy albo ręce, hind to tylne łapy lub nogi. Zachowują nazwy również po zmianie postawy. Wing oznacza skrzydło, fin płetwę boczną, fluke płetwę ogonową, tail ogon, shell skorupę. Indeksy rozróżniają kolejne pary odnóży oraz dodatkowe ogony. Weapon podąża za przednią kończyną po stronie +X.

Po zmianach geometrii uruchom w katalogu resourcepack kolejno python -m v2.build, python -m v2.skeleton oraz python -m v2.test_skeleton. Pełny eksport v2.release również aktualizuje szkielet. Grupy ustalają wywołania part w generatorach rodzin. Dla nowych gatunków uzupełnij wymagane części w skeleton.verify. Punkty obrotu są przybliżone na podstawie pierwszej bryły części i jej rodzica.

Funkcja pose(bones, {"tail": (0, 20, 0)}) zwraca przekształcenia punktów przypisane do indeksów brył. Zastosuj je do wierzchołków po własnym obrocie bryły, przed display. Plik jest przeznaczony dla narzędzi projektu. Sam klient nie odczytuje tej hierarchii ze statycznego modelu przedmiotu. Animowanie poszczególnych części w grze wymaga osobnej integracji.
