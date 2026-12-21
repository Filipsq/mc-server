# Kolekcja 40 kosmetyków premium: raport testów (20.12.2026)

## Co jest w folderze

- 10 kolekcji (`01_feniks` … `10_drzewo_zycia`), w każdej: `boots/`, `gloves/`, `cape/`, `wings/` (modele i warstwy wyposażenia), `textures/`, `animations/` (ustawienia ruchu), `previews/` (PNG 512×512 z przezroczystym tłem i WEBP).
- `catalog.json`: wszystkie 40 produktów ze stałymi id (takimi samymi jak w pluginie), cenami i plikami.
- Źródła do edycji: `resourcepack/wings3d.py` (skrzydła), `capes2.py` (peleryny), `wearables.py` i `toys.py` (buty, rękawice). Folder odtwarza `python3 resourcepack/export_collections.py` (skrypt kasuje folder, więc ten raport trzeba potem przywrócić z gita).

## Sprawdzone automatycznie (build na GitHubie zielony)

- Kompilacja całego serwera z ostrzeżeniami jako błędami, formatowanie, wszystkie testy.
- Każda kolekcja to buty, rękawice, peleryna i skrzydła, żadna rzecz nie jest w dwóch kolekcjach, części kosztują 150 + 200 + 300 + 500, komplet 899 (`CollectionTest`).
- Cena „reszty kolekcji”: 899 minus to, co gracz już zapłacił, nigdy więcej niż brakujące rzeczy osobno; udziały brakujących rzeczy sumują się do tej ceny.
- Pozycje obrazków w oknach sklepu (`ShopFontTest`), zgodność obrazków z listą produktów (`ShelfTest`), brak powtórzonych znaków czcionki sklepu (sprawdzane skryptem po każdym generowaniu).
- Ruch skrzydeł: stanie, chód, sprint (złożone), skok, spadanie, kucanie (`WingPoseTest`).
- Animowane peleryny (Feniks, Zorza, Burza): każda klatka ma ten sam obrys co model (sprawdza generator).

## Sprawdzone na obrazkach (rendery z plików paczki)

- Wszystkie 40 podglądów w `previews/` wyrenderowane z tych samych modeli i tekstur, które dostaje gra.
- Okna sklepu po poprawkach z 19.12: przyciski, cena, plakietka „Założone”, numer strony i nagłówek leżą równo na podglądzie złożonym tak, jak składa je plugin.

## NIE sprawdzone w grze (do testu na serwerze)

- Skrzydła 3D pozostałych 10 par: wysokość, strona i rozmiar na plecach (Feniks i Lodowiec były na serwerze, reszta jeszcze nie).
- Obrócone plecaki: czy torba leży na plecach, a zwierzak patrzy do tyłu.
- Animowane peleryny w ruchu i nowe peleryny z własnym dołem.
- Przycisk „Cała kolekcja” i zakup kompletu prawdziwymi mcoinami.
- Przymierzanie teleportu i śladu.
- Pusty napis „Inventory” w oknach.
- Wydajność przy wielu graczach (w chmurze nie ma klienta gry ani serwera z graczami).

## Dodane 21.12

- Detale butów i rękawic wszystkich 10 kolekcji według plansz (skrzydła nietoperza i anielskie, pazury, kwiaty, błyskawice, gwiazdy, tęczowe palce, liście). Rękawice i buty Burzy są teraz brązowo-złote z turkusowymi błyskawicami, Drzewa Życia z kory i liści.
- Przełącznik „Efekty innych” w garderobie i komenda `/kosmetyki efekty`: gracz może ukryć cząsteczki kosmetyków innych graczy, swoje widzi zawsze. Ustawienie zostaje po wyjściu z serwera.

## Czego jeszcze brakuje

- Rękawice i buty na postaci to płaskie warstwy przy ciele: serwer bez moda nie przyczepi klockowego modelu do ręki ani nogi. Modele 3D są w sklepie i w ekwipunku.
- Rozdzielenie sklepu Smecza (na sam koniec, na prośbę Fiqa).
