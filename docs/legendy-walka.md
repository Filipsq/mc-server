# Legendy — bronie, walka, efekty i dźwięki

Opis systemu walki w Legendach: co widzi gracz, gdzie leżą pliki i jak dodać nową broń bez programowania.

## Sterowanie

| Przycisk | Co robi |
|---|---|
| LPM | kolejny cios combo (3–4 ciosy, ostatni najmocniejszy) |
| Shift + LPM | mocny atak |
| PPM | pierwsza umiejętność (zużywa energię, ma odnowienie) |
| Shift + PPM | druga umiejętność |
| F | ultimate, gdy pasek ma 100% (ładuje się trafieniami i unikami) |
| Q albo dwa szybkie A / S / D | unik w tę stronę (Q: w stronę ruchu, bez ruchu do przodu) |
| sloty 2–5 + PPM | moce pomocników (bez zmian) |

Przycisk wciśnięty tuż przed końcem ciosu zostaje zapamiętany i odpala się zaraz po nim, więc combo nie gubi
kliknięć. Unik przerywa tylko końcówkę ataku (powrót do gotowości), nigdy zamach ani samo trafienie.

Każdy atak ma fazy: zamach (windup), wyprowadzenie, trafienie, powrót do gotowości i wygasanie efektu. Obrażenia
wchodzą dokładnie w tiku trafienia. Lekkie bronie mają zamach 2 ticki (0,1 s), ciężkie 5–8 ticków; dźwięk zamachu
startuje z wyprowadzeniem ciosu i jest najgłośniejszy ok. 50 ms później, czyli w chwili trafienia.

## Bronie i rzadkości

20 broni w `legendy/src/main/resources/walka/bronie.yml`. Rzadkości: Zwykła, Niepospolita, Rzadka, Epicka,
Legendarna, Mityczna, Sekretna, Boska (zarezerwowana, na razie bez broni). Rzadsza broń ma większy mnożnik obrażeń
(od ×1,00 do ×1,58).

Skąd się biorą: każdy pokonany boss na końcu lochu losuje jedną broń (im dalszy loch, tym większa szansa na rzadką).
Nowa broń trafia do Zbrojowni, duplikat zamienia się w 150 doświadczenia tej broni. Broń ma poziomy 1–20 (+4%
obrażeń na poziom), doświadczenie rośnie też od trafień w lochach. Nagroda jest zapisywana przed animacją.
Gracze, którzy mieli bronie ze starego arsenału, dostają ich odpowiedniki. Każdy zaczyna z Kazenem.

Ścieżka broni: Siła (+15% obrażeń) albo Skupienie (−20% odnowienia umiejętności); zmiana w Zbrojowni (Shift+klik)
albo ikonami w ekwipunku.

Do testów: `/legendy bron <nazwa>` na placu (uprawnienie `mchosting.legendy.galeria`) daje broń z pełną animacją.

### Tabela balansu (jeden wróg, poziom 1, bez premii)

| Broń | Rzadkość | Obrażenia | Combo na sekundę | Zasięg combo | Mocny atak | PPM (obrażenia / odnowienie) | Shift+PPM | Ultimate |
|---|---|---|---|---|---|---|---|---|
| Kazen | Niepospolita | 9 | 27 | 4.4 | 23 | 23 / 6 s | 27 / 8 s | 126 |
| Ignar | Epicka | 11 | 31 | 4.8 | 34 | 34 / 7 s | 31 / 9 s | 118 |
| Hyora | Rzadka | 9 | 29 | 5.2 | 24 | 20 / 8 s | 33 / 7 s | 91 |
| Raigen | Epicka | 10 | 33 | 4.6 | 33 | 26 / 6.5 s | 31 / 8.5 s | 167 |
| Noctis | Legendarna | 15 | 34 | 5 | 50 | 30 / 7.5 s | 46 / 10 s | 244 |
| Terron | Rzadka | 20 | 31 | 4.2 | 63 | 54 / 7.5 s | 87 / 8.5 s | 246 |
| Umbra | Niepospolita | 6 | 23 | 4 | 13 | 17 / 6 s | 23 / 9 s | 80 |
| Solaris | Rzadka | 11 | 30 | 5.8 | 30 | 34 / 6.5 s | 12 / 11 s | 166 |
| Astra | Epicka | 10 | 36 | 22 | 31 | 48 / 6.5 s | 57 / 9 s | 119 |
| Arcanum | Legendarna | 11 | 34 | 20 | 34 | 63 / 7.5 s | 67 / 10 s | 184 |
| Draven | Legendarna | 19 | 39 | 5.5 | 58 | 84 / 7.5 s | 68 / 9.5 s | 328 |
| Hanami | Epicka | 9 | 29 | 4.4 | 24 | 24 / 6.5 s | 11 / 11 s | 135 |
| Nereus | Niepospolita | 11 | 26 | 5.4 | 28 | 30 / 6.5 s | 21 / 8 s | 105 |
| Feral | Zwykła | 6 | 24 | 3.4 | 13 | 14 / 5.5 s | 6 / 9 s | 80 |
| Grimor | Rzadka | 10 | 25 | 20 | 27 | 13 / 8.5 s | 50 / 7 s | 149 |
| Vortex | Zwykła | 9 | 22 | 24 | 20 | 32 / 6 s | 14 / 8.5 s | 180 |
| Crimson | Legendarna | 11 | 33 | 4.8 | 34 | 34 / 6.5 s | 25 / 10 s | 168 |
| Chronos | Mityczna | 10 | 38 | 4.6 | 30 | 19 / 7.5 s | 38 / 7.5 s | 136 |
| Nebula | Mityczna | 11 | 35 | 4.8 | 36 | 39 / 6.5 s | 63 / 9 s | 194 |
| Eternum | Sekretna | 12 | 42 | 7 | 46 | 53 / 6.5 s | 42 / 9 s | 193 |

„Combo na sekundę” to obrażenia zwykłych ciosów w ciągu sekundy. W lochu wszystko mnoży się jeszcze przez ×0,6
(dopasowanie do życia wrogów, `Fray.TUNING`), poziom lochu, serię trafień (+1% za trafienie, do +30%) i statusy
wroga. Liczby są policzone z pliku, nie z gry: po pierwszych testach trzeba je poprawić w `bronie.yml`.

## Żywioły, statusy i synergie

Umiejętności zostawiają na wrogach statusy: podpalenie, wychłodzenie (trzy razy = zamrożenie), porażenie,
przemoczenie, krwawienie, klątwa, znak, spowolnienie, ogłuszenie, podmuch. Bossowie skracają zamrożenie i
ogłuszenie o 70% i nie da się ich zatrzymać częściej niż raz na 8 s.

Synergie (działają między bronią gracza a pomocnikami, bo pomocnicy co trzeci strzał zostawiają swój żywioł):

- lód + młot / ziemia / mocny atak: **Roztrzaskanie** zamrożonego wroga,
- woda + elektryczność: **Łańcuchowe porażenie**,
- wiatr + ogień: **Ogniste tornado**,
- cień + magia: **Eksplozja otchłani**.

## Jak dodać broń

1. Model: w `resourcepack/legendy_weapons.py` dopisz funkcję rysującą (rysunek pikselowy, który skrypt wypycha w
   3D) i wpis w `WEAPONS`. Podgląd: `python3 legendy_weapons.py sheet podglad.png`, pliki paczki:
   `python3 -c "import generator, legendy_weapons; legendy_weapons.build(generator)"` (z katalogu `resourcepack`).
2. Statystyki i ataki: nowy wpis w `bronie.yml` (opis kluczy jest na górze pliku). Efekt ataku to nazwa z
   `efekty.yml`.
3. Dźwięki: `python3 legendy_sfx.py [folder z nagraniami wzorcowymi]` tworzy zdarzenia
   `legendy.bron.<broń>.<zdarzenie>` (equip, unequip, prep, swing, swing_heavy, hit, hit_heavy, miss, crit, element,
   tail, skill_1, skill_2, ultimate_charge_s / _m / _l, ultimate_release / impact / end). Własne nagranie dla
   jednej broni wystarczy podmienić w `resourcepack/audio/sounds.json`. Pełny opis: `docs/legendy-sfx.md`.
4. `./gradlew build` sprawdza, czy każda broń ma komplet ataków i czy każdy efekt istnieje.

## Efekty (VFX)

Efekt to lista warstw na wspólnym zegarze, opisana w `efekty.yml`: model albo cząsteczki, kolor z palety broni,
punkt zaczepienia, skala od–do, obrót, lot, krzywa, wygaszanie i od jakiej jakości warstwę widać. Kształty
(łuk cięcia, półksiężyc, pierścień, fala uderzeniowa, wir, krąg magiczny, spirala, kryształ, kolec, ostrze energii,
kula, meteor, promień, błyskawica, runy, szczelina, skały, smocza głowa i inne) rysuje `resourcepack/legendy_fx.py`
w czterech stopniach przezroczystości. Podgląd kształtów: `python3 legendy_fx.py sheet podglad.png`.

Podgląd całych ataków klatka po klatce bez wchodzenia do gry: `python3 legendy_preview.py weapon <id> plik.png`
(albo `all <folder>` dla wszystkich broni). Skrypt ustawia warstwy tak samo jak `VfxStage` i nakłada tekstury tak
jak klient, więc pokazuje kierunek, rozmiar i kolejność warstw. Nie pokazuje świecenia, cząsteczek z gry ani
trafień (pociski lecą dalej za wroga).

Terron i Ignar mają ataki narysowane i nagrane tylko dla nich (kształty z `resourcepack/legendy_attacks.py`, dźwięki
z `legendy_attack_sfx.py`, wpisy w `efekty.yml` i `dzwieki.yml`). Opis i przepis na następną broń:
`docs/legendy-vfx.md`, „Bronie z własnymi atakami”. U Terrona uderza ta sama broń, którą gracz trzyma w dłoni (ruchy
w `ruch.yml`, opis w tym samym rozdziale).

Rytm ataku (pięć taktów), motywy broni, limity wydajności i ustawienia jakości opisuje `docs/legendy-vfx.md`.
Obrażenia nigdy nie zależą od jakości.

## Kosmetyki

`WeaponSkin` to kolory efektów broni (złoty, szmaragdowy, różany, błękitny, mroczny). Zmieniają tylko wygląd;
statystyki i zasięgi zostają. Sprzedaż za mcoiny nie jest jeszcze podpięta (czeka na ceny).

## Czego Minecraft nie potrafi i co jest zrobione zamiast

- Brak bloom i shaderów: „świecenie” to jasne modele z pełną jasnością i białym rdzeniem pod kolorową warstwą.
- Brak przezroczystości sterowanej z serwera: każdy kształt ma 4 tekstury o różnej przezroczystości i jest
  podmieniany w trakcie wygaszania.
- Brak animacji szkieletowej gracza: zamach to animacja ręki z gry plus efekt cięcia; ciężar broni oddaje długi
  zamach, chwilowe spowolnienie, zatrzymanie klatki po trafieniu i wstrząs widoku.
- Młot jest jednoręczny (dwuręczny chwyt wymagałby sztuczki z kuszą, której nie da się sprawdzić bez gry).

## Stan sprawdzenia

Sprawdzone: kompilacja bez ostrzeżeń, testy (wczytanie obu plików, komplet ataków i efektów, timing combo,
celowanie, zapis broni, tabela rzadkości), budowa paczki zasobów, kierunek i rozmiar efektów na podglądzie poza grą
(`legendy_preview.py`; wyszły na nim i zostały poprawione kolce i skały skupione przy graczu oraz odwrócony spód
płaskich kształtów). **Nie sprawdzone w grze** (w chmurze nie ma klienta
Minecrafta): ułożenie broni w ręce, kierunek i rozmiar efektów, barwienie i przezroczystość kształtów, brzmienie
dźwięków, balans. To wymaga testu na serwerze testowym.

Nie zrobione: analiza 10 nagrań MP4 (nie dotarły), własne ikony umiejętności w HUD (jest pasek z tekstem),
sklep kosmetyków broni, osobne animacje wyciągania broni i zwycięstwa.
