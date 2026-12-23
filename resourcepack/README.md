# Paczka zasobów serwera

Jedna paczka dla całego serwera: wygląd menu gier w hubie (ciemne tło, obrazki gier, własne przyciski) i bronie Łowców Okazów (łuki, kusze, pistolety w wersjach ognistych, lodowych, burzowych i innych, z animacją). Bronie są modelami 3D: pierwsze są zwykłe i płaskie jak w Minecrafcie, każda kolejna grubsza, a dalsze świecą, iskrzą i płoną. Trójzęby rysowane są jak miecze (grot w prawo-górę).

- `generator.py` rysuje wszystko od zera (bez grafik z Minecrafta ani innych gier) i zapisuje paczkę do `pack/`. Po zmianie rysunków: `python3 resourcepack/generator.py` i commit `pack/`.
- Workflow „Wgraj na serwer testowy” pakuje `pack/` do zipa i wysyła do panelu (`/api/deploy/resourcepack`). Panel trzyma paczkę prywatnie w plikach serwera i każe graczom ją pobrać przy wejściu.
- Pluginy używają grafik tylko wtedy, gdy serwer wymaga paczki (`require-resource-pack`). Bez niej menu i bronie wyglądają jak zwykłe przedmioty Minecrafta.

Co jest w środku (`assets/mchosting/`):

| Co | Gdzie |
|---|---|
| Tło menu, nagłówki zakładek, obrazki gier | `font/menu.json`, `textures/font/menu/` (znaki muszą się zgadzać z `hub/.../MenuGlyphs.java`) |
| Przyciski menu (zakładki, zamknij, niewidoczny kafelek) | `items/gui/` |
| Bronie Łowców (`mchosting:lowy/<nazwa z enuma Weapon>`) | `items/lowy/`, `models/item/lowy/`, `textures/item/lowy/` |
| Sklep mcoin: tło, duże obrazki sekcji (`/kosmetyki`) | `font/sklep.json`, `textures/font/sklep/` (znaki muszą się zgadzać z `kosmetyki/.../ShopGlyphs.java`) |
| Kosmetyki: peleryny (model 3D 10x16 jak w Minecrafcie, plugin buja nimi; ognista ma animację), aureola, smok Kresu (ciało + skrzydła `_skrzydlo_l/_p`) i akwarium z rybką (`_rybka`) jako modele 3D, `mchosting:kosmetyki/<nazwa z enuma Cosmetic>` | `items/kosmetyki/`, `models/item/kosmetyki/`, `textures/item/kosmetyki/` |
| Kosmetyki na głowę (czapki, włosy, uszy, maski): modele 3D pokazywane w miejscu hełmu, `mchosting:kosmetyki/glowa_<nazwa>`; rysuje je `headwear.py` (`python3 resourcepack/headwear.py podglad.png` robi obrazek podglądu) | `items/kosmetyki/`, `models/item/kosmetyki/`, `textures/item/kosmetyki/` |
| Rękawice i buty: warstwy wyposażenia rysowane przez grę na rękach i stopach (`mchosting:kosmetyki/rekawice_<nazwa>`, `buty_<nazwa>`), ikony do sklepu; rysuje je `wearables.py` (`python3 resourcepack/wearables.py podglad.png` robi podgląd) | `equipment/kosmetyki/`, `textures/entity/equipment/humanoid/kosmetyki/`, `items/kosmetyki/` |
| Hub: wielka piłka nad wejściem do Smeczu (`mchosting:hub/pilka`) | `hub_ball.py`, `items/hub/`, `models/item/hub/`, `textures/item/hub/` |
| Smecz!: piłka, obrazki sklepu (`mchosting:smecz/sklep/<nazwa>`), rękawice w ręce (`mchosting:smecz/rekawice/<klucz>`), okno sklepu (`smecz_sklep` w `WINDOWS`) | `smecz_shop.py`, `smecz_art.py`, `items/smecz/`, `models/item/smecz/`, `textures/item/smecz/` |
| Lista graczy pod Tab: logo MC Hosting (12 klatek błysku), plakietki rang, ikonki gier, puchar i korona (`tab_art.py`, znaki muszą się zgadzać z `tab/.../TabGlyphs.java`) | `font/tab.json`, `textures/font/tab/` |

## Łowcy: ataki broni i strzelnica

- `lowy_shots.py` (z `lowy_shots_kit.py` i dalszymi `lowy_shots_*.py`): modele ataków 22 broni (`mchosting:lowy/strzal/<nazwa>`).
- `lowy_sfx.py <folder z warstwami>`: ich dźwięki do `audio/lowy/` i zdarzenia `lowy.bron.*` w `audio/sounds.json`.
- `lowy_trening.py`: 18 tarcz strzelnicy i ruchome złote pole.
- `lowy_extras.py` (obrazki rysuje `lowy_extras_art.py`): dodatki do strzału, czyli iskierki, wstęgi i finały
  (`mchosting:lowy/dodatki/<wygląd>_<kawałek>`). Dopisuje też iskierki do modeli 22 broni w `items/lowy/`, więc
  uruchamia się go po każdej zmianie tych modeli.
- `lowy_extras_gui.py`: okno sklepu z dodatkami (czcionka `mchosting:lowy_dodatki`). Podgląd:
  `python3 lowy_extras_gui.py preview plik.png`.
- `lowy_klasy_gui.py` (portrety rysuje `lowy_klasy_art.py`): okno klas (czcionka `mchosting:lowy_klasy`, liczby muszą się
  zgadzać z `ClassesWindow.java`). Podgląd: `python3 lowy_klasy_gui.py preview plik.png`.
- `audio/lowy/paser_1..3.ogg`: szepty typka w kapturze (zdarzenia `lowy.paser.*`), głos z generatora ElevenLabs
  (gotowy głos „Callum”, model eleven_v3).

Opis: `docs/lowcy-ataki-broni.md`.

## Legendy: bronie, efekty i dźwięki walki

- `legendy_weapons.py` + `weapon_kit.py`: modele 20 broni (`mchosting:legendy/bron/<id>`).
- `legendy_attacks.py` + `legendy_attack_kit.py` + `legendy_attacks_<broń>.py`: kształty ataków każdej broni i model
  `reka_<broń>`, który uderza w dłoni gracza (`mchosting:legendy/fx/<nazwa>`, 4 stopnie wygaszania). Uruchamiane po
  `legendy_weapons`, bo modele w dłoni powstają z modeli broni.
- `legendy_attack_sfx.py` + `legendy_attack_sfx_<broń>.py`: dźwięki tych ataków do `audio/legendy/atak/`.
- `legendy_danger.py`: czerwone pola i koła na podłodze, które pokazują, gdzie i kiedy uderzy przeciwnik.
- `legendy_fx.py`: wspólne białe kształty (reakcje żywiołów, broń bez własnych ataków).
- `legendy_sfx.py`: wspólne dźwięki walki do `audio/legendy/` i zdarzenia w `audio/sounds.json`.
- `legendy_preview.py`: osiem klatek jednego wspólnego efektu: `python3 legendy_preview.py effect <nazwa> plik.png`.
  Ataków broni nie rysuje; ich filmy i narzędzie do nich opisuje `docs/legendy-vfx.md`, „Podglądy”.

Opis: `docs/legendy-walka.md`.
