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
