# Paczka zasobów serwera

Jedna paczka dla całego serwera: wygląd menu gier w hubie (ciemne tło, obrazki gier, własne przyciski) i bronie Łowców Okazów (łuki, kusze, pistolety w wersjach ognistych, lodowych, burzowych i innych, z animacją). Bronie są modelami 3D: pierwsze są zwykłe i płaskie jak w Minecrafcie, każda kolejna grubsza, a dalsze świecą, iskrzą i płoną. Trójzęby rysowane są jak miecze (grot w prawo-górę).

- `generator.py` rysuje wszystko od zera (bez grafik z Minecrafta ani innych gier) i zapisuje paczkę do `pack/`. Po zmianie rysunków: `python3 resourcepack/generator.py` i commit `pack/`.
- Workflow „Wgraj na serwer testowy” pakuje `pack/` do zipa i wysyła do panelu (`/api/deploy/resourcepack`). Panel trzyma paczkę prywatnie w plikach serwera i każe graczom ją pobrać przy wejściu.
- Pluginy używają grafik tylko wtedy, gdy serwer wymaga paczki (`require-resource-pack`). Bez niej menu i bronie wyglądają jak zwykłe przedmioty Minecrafta.

Co jest w środku (`assets/mchosting/`):

| Co | Gdzie |
|---|---|
| Menu gier (`/graj`): okno, plakaty gier, zakładki, strzałki, cyfry. Nowa gra: kwadratowa scena `menu/sceny/<klucz>.jpg`, linijka w `GAMES` i `CROPS` oraz klucz w `MenuGlyphs.TILE_KEYS`, potem `python3 resourcepack/game_menu.py`. Bez plakatu gra pokazuje się jako „?” | `game_menu.py`, `font/menu.json`, `textures/font/menu/` (znaki muszą się zgadzać z `hub/.../MenuGlyphs.java`) |
| Przyciski okien (zamknij, wróć, niewidoczny przedmiot) | `items/gui/` |
| Bronie Łowców (`mchosting:lowy/<nazwa z enuma Weapon>`) | `items/lowy/`, `models/item/lowy/`, `textures/item/lowy/` |
| Sklep mcoin (`/kosmetyki`): okna i zdjęcia produktów | `shop3.py`, `products.py`, `font/sklep3.json`, `textures/font/sklep3/` (znaki muszą się zgadzać z `kosmetyki/.../ShopFont.java`) |
| Kosmetyki noszone przez graczy: modele 3D `mchosting:kosmetyki/<nazwa z enuma Cosmetic>`, ich części i warstwy malowane na ciele (opis niżej) | `gear3d*.py`, `wings3d*.py`, `items/kosmetyki/`, `models/item/kosmetyki/`, `textures/item/kosmetyki/`, `equipment/kosmetyki/` |
| Hub: portale w wejściach do gier (`mchosting:hub/portal_<gra>`) | `hub_portals.py`, `items/hub/`, `models/item/hub/`, `textures/item/hub/` |
| Hub: wielka piłka nad wejściem do Smeczu (`mchosting:hub/pilka`) | `hub_ball.py`, `items/hub/`, `models/item/hub/`, `textures/item/hub/` |
| Smecz!: piłka, obrazki sklepu (`mchosting:smecz/sklep/<nazwa>`), rękawice z aurą na dłoniach (`mchosting:smecz/dlon/<klucz>`, `mchosting:smecz/aura/<klucz>`), okno sklepu (`smecz_sklep` w `WINDOWS`) | `smecz_shop.py`, `smecz_art.py`, `smecz_gloves.py`, `smecz_glove_*.py`, `items/smecz/`, `models/item/smecz/`, `textures/item/smecz/` |
| Lista graczy pod Tab: logo MC Hosting (12 klatek błysku), plakietki rang, ikonki gier, puchar i korona (`tab_art.py`, znaki muszą się zgadzać z `tab/.../TabGlyphs.java`) | `font/tab.json`, `textures/font/tab/` |

## Kosmetyki 3D

- `gear3d.py` zbiera wszystkie rysunki (`PIECES`) i pokazuje je na graczu: `python3 resourcepack/gear3d.py podglad.png nazwa…`.
  Rysunki są w osobnych plikach: zestawy (`gear3d_<zestaw>.py`), nakrycia głowy (`gear3d_hats.py`, `gear3d_hoods.py`,
  `gear3d_perched.py`), peleryny (`gear3d_capes.py`, `gear3d_cloaks.py`), złote buty i rękawice (`gear3d_royal.py`), plecaki
  (`gear3d_packs.py`), latające ozdoby (`gear3d_ornaments.py`) i pety (`gear3d_pets.py`, `gear3d_critters.py`,
  `gear3d_flyers.py`, `gear3d_skies.py`).
- Narzędzia do rysowania: `gear3d_kit.py` (klocki, materiały, światło), `gear3d_form.py` (blachy, tkaniny, rury, sznury),
  `gear3d_parts.py` (pióra, liście, kryształy), `gear3d_beasts.py` (futro, oczy, łapy).
- `gear3d_pack.py` zapisuje modele do paczki i listę `kosmetyki/src/main/resources/czesci3d.txt`: która część gdzie wisi i
  wokół czego się obraca. Czyta ją plugin (`GearPart.java`). Same wybrane rzeczy:
  `python3 -c "import generator, gear3d_pack; gear3d_pack.build(generator, ('nazwa',))"`.
- Barki zbroi i rękawice idą dokładnie za ręką, bo inni gracze widzą je na przedmiocie, który gracz trzyma:
  `dressed_hands.py` robi dla rzeczy trzymanych w ręce drugi wygląd z barkiem i rękawicą (`items/kosmetyki/reka/`) i listę
  `kosmetyki/src/main/resources/rece.txt` dla pluginu (`Hands.java`). Po dodaniu lub zmianie broni, wędki, rękawicy albo
  zbroi: `python3 -c "import generator, dressed_hands; dressed_hands.build(generator)"`.
- Gotowe rysunki leżą w `build/gear3d/` i powstają od nowa, gdy zmieni się ich plik albo coś, czego używa.
- `wings3d.py` + `wings3d_kit.py`: skrzydła. `own_hand.py`: rękawice na własnej dłoni gracza w Legendach.
- Po zmianie wyglądu uruchom też `shop3.py` (zdjęcia w sklepie): `python3 -c "import generator, shop3; shop3.build(generator)"`.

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
- `legendy_heart.py`: wielki kryształ do obrony w lochach (kamienie, cokół, krąg, strzałki), po jednym w kolorze każdej krainy.
- `legendy_fx.py`: wspólne białe kształty (reakcje żywiołów, broń bez własnych ataków).
- `legendy_sfx.py`: wspólne dźwięki walki do `audio/legendy/` i zdarzenia w `audio/sounds.json`.
- `legendy_preview.py`: osiem klatek jednego wspólnego efektu: `python3 legendy_preview.py effect <nazwa> plik.png`.
  Ataków broni nie rysuje; ich filmy i narzędzie do nich opisuje `docs/legendy-vfx.md`, „Podglądy”.

Opis: `docs/legendy-walka.md`.
