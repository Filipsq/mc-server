# MCHOSTING-COSMETICS

Wspólny katalog kosmetyków mchosting.pl: to samo widzi sklep w grze, strona i sklep internetowy.
Folder jest budowany skryptem, nie edytuj go ręcznie:

    python3 resourcepack/export_cosmetics.py

## Co tu jest

| Ścieżka | Zawartość |
| --- | --- |
| `catalog.json` | Lista produktów: stałe `id`, nazwa, kategoria, podkategoria, kolekcja, rzadkość, cena w mcoin, opis, sposób mocowania, ścieżki modeli i obrazków. |
| `previews/` | Rendery 512×512 z przezroczystym tłem (promocje, Discord). |
| `gui/products/` | Te same obrazki 128×128 (ikony w sklepie i panelu). |
| `website/` | Rendery 512×512 w WebP na stronę i do sklepu internetowego. |
| `models/`, `textures/`, `equipment/` | Kopie plików, których paczka zasobów używa dla każdego produktu. |

## Skąd to się bierze

- Lista produktów, ich `id` i ceny pochodzą z `Cosmetic.java` w module `kosmetyki`. `id` w katalogu to dokładnie to `id`, pod którym zakup jest zapisany na koncie gracza, więc nie wolno go zmieniać.
- Podział na półki (podkategorie) jest w `Shelf.java`, a test `ShelfTest` pilnuje, żeby katalog i sklep w grze mówiły to samo.
- Modele źródłowe to generatory w `resourcepack/`: `gear3d.py` (stroje 3D: zbroje, hełmy, rękawice, buty, peleryny, pety), `wings3d.py` (skrzydła), `headwear.py` (głowa), `backwear.py` i `capes2.py` (plecy), `wearables.py` (rękawice i buty), `generator.py` (starsze peleryny, ozdoby, smok, akwarium).
- Obrazki produktów rysuje `resourcepack/products.py`: rzeczy z modelem są renderowane z tego modelu (`render3d.py`), aury i zwierzaki rysowane przez grę mają własny rysunek.
- Okna sklepu (tła, karty, zakładki, przyciski, cyfry salda) rysuje `resourcepack/shop3.py` i zapisuje je jako czcionkę `mchosting:sklep3` w paczce.

## Wdrożenie

1. Po zmianie modeli albo listy kosmetyków uruchom z katalogu `resourcepack/`:
   `python3 -c "import generator, shop3; shop3.build(generator)"`, a potem `python3 export_cosmetics.py`.
2. `./gradlew build` musi przejść (test `ShelfTest` sprawdza, czy paczka ma obrazek dla każdego produktu).
3. Wgranie na serwer testowy: workflow „Wgraj na serwer testowy” w GitHub Actions (pluginy i paczka zasobów razem).

## Stan

Wszystkie pozycje w `catalog.json` to kosmetyki, które już są w pluginie. Nowe kolekcje z planu Cosmetics 3.0 pojawią się tu dopiero wtedy, gdy ich pliki i działanie będą sprawdzone.
