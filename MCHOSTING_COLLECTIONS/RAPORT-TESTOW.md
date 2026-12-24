# 10 kolekcji premium (60 rzeczy): raport testów (20.12.2026, uzupełniony 24.12.2026)

## Co jest w folderze

- 10 kolekcji (`01_feniks` … `10_drzewo_zycia`), w każdej: `helmet/`, `armour/`, `gloves/`, `boots/`, `cape/`, `wings/` (modele i warstwy wyposażenia), `textures/`, `animations/` (ustawienia ruchu), `previews/` (PNG 512×512 z przezroczystym tłem i WEBP) oraz `outfit.webp` (postać w całym stroju).
- `catalog.json`: wszystkie 60 produktów ze stałymi id (takimi samymi jak w pluginie), cenami i plikami.
- Źródła do edycji: `resourcepack/wings3d.py` (skrzydła) i `gear3d*.py` (hełmy, zbroje, rękawice, buty, peleryny). Folder odtwarza `python3 resourcepack/export_collections.py` (ten raport zostaje).

## Sprawdzone automatycznie (build na GitHubie zielony)

- Kompilacja całego serwera z ostrzeżeniami jako błędami, formatowanie, wszystkie testy.
- Każda kolekcja to hełm, zbroja, rękawice, buty, peleryna i skrzydła, żadna rzecz nie jest w dwóch kolekcjach, części kosztują 250 + 400 + 200 + 150 + 300 + 500, komplet 1299 (`CollectionTest`; ceny hełmu, zbroi i kompletu to propozycja z 24.12).
- Cena „reszty kolekcji”: 1299 minus to, co gracz już zapłacił, nigdy więcej niż brakujące rzeczy osobno; udziały brakujących rzeczy sumują się do tej ceny.
- Pozycje obrazków w oknach sklepu (`ShopFontTest`), zgodność obrazków z listą produktów (`ShelfTest`), brak powtórzonych znaków czcionki sklepu (sprawdzane skryptem po każdym generowaniu).
- Ruch skrzydeł: stanie, chód, sprint (złożone), skok, spadanie, kucanie (`WingPoseTest`).
- Animowane peleryny (Feniks, Zorza, Burza): każda klatka ma ten sam obrys co model (sprawdza generator).

## Sprawdzone na obrazkach (rendery z plików paczki)

- Wszystkie 60 podglądów w `previews/` wyrenderowane z tych samych modeli i tekstur, które dostaje gra.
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

## Dodane 24.12

- Do każdej kolekcji hełm i zbroja, a rękawice, buty i peleryny narysowane od nowa w 3D. Hełm, zbroja, peleryna i skrzydła są na postaci w 3D cały czas, rękawice i buty wtedy, gdy postać stoi (w biegu widać warstwę malowaną z tego samego modelu, bo gra nie mówi serwerowi, w którym kroku są nogi).
- Okno „Kolekcje” w sklepie: lista 10 kolekcji, postać w całym stroju, przymierzenie, zakup i założenie wszystkiego naraz.

## Czego jeszcze brakuje

- Rozdzielenie sklepu Smecza (na sam koniec, na prośbę Fiqa).
