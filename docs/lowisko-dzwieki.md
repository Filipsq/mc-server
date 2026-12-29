# Jak złowić Lewiatana: dźwięki

Własne dźwięki łowienia, szum morza i muzyka portu. Wszystko jest **policzone** w `resourcepack/lowisko_sfx.py`
(numpy, stałe ziarno losowania): bez nagrań, bez pobierania, bez płatnych generatorów. Drugie uruchomienie daje
dokładnie te same pliki. Nikt z nas nie mógł ich odsłuchać w chmurze, więc są sprawdzone pomiarami; ocena „na ucho"
należy do Fiqa. Próbki do odsłuchu leżą w plikach projektu w `lowisko/dzwieki/`:

- `jeden-polow.mp3`: cały połów w tempie gry (morze, rzut, plusk, czekanie skrócone do 3 s, branie, szybkie
  zacięcie, 7 s holu z jedną ucieczką ryby z pola, wyskok, legendarna ryba),
- `wszystkie-ryby.mp3`: złowienia po kolei, od zwykłej ryby do sekretnej (dziewięć; plik w projekcie jest starszy i ma
  pierwsze sześć),
- `muzyka-portu.mp3`: muzyka raz i początek drugiego razu, żeby było słychać miejsce powtórzenia.

## Co gra

Każde zdarzenie nazywa się `lowisko.<nazwa>`. Często powtarzane mają po kilka plików, gra losuje jeden.

| Chwila | Zdarzenie | Plików | Co słychać |
|---|---|---|---|
| Rzut | `rzut` | 3 | świst wędki i żyłka schodząca z kołowrotka; pod spodem gra jeszcze zwykły rzut z Minecrafta |
| Spławik wpada do wody | `plusk` | 3 | „plum" i kilka kropel |
| Ryba podpływa | `podplywa` | 3 | ciche bąbelki; to samo, ciszej i wyżej, gra co 0,7 s w czasie holu |
| Branie | `branie` | 5 | dzwonek na szczytówce: ta sama nuta trzy razy bardzo szybko i spławik idący pod wodę |
| Zacięcie | `zaciecie` | 3 | stuk w wędce i żyłka, która się napina |
| Szybkie zacięcie | `szybkie` | 4 | jasny akcent na wierzchu zacięcia |
| Hol, ryba w polu | `kolowrotek` | 5 | jeden klik kołowrotka co 3 ticki; im bliżej końca, tym wyżej |
| Hol, ryba poza polem | `luz` | 3 | głuche, miękkie „pac" luźnej żyłki |
| Ryba wyszła z pola / wróciła | `ucieka`, `wraca` | 3 + 3 | żyłka zjeżdża w dół i zostaje „w powietrzu" / wraca w górę do domu |
| Ryba zaraz skoczy | `skok` | 3 | ogon trzy razy bije wodę, coraz szybciej |
| Zerwana | `zerwana` | 2 | trzask żyłki i jedna niska, smutna nuta |
| Ryba wyskakuje | `wyskok` | 3 | woda idzie w górę, krople opadają |
| Złowiona | `zlowiona.zwykla` … `zlowiona.sekretna` | 5, 4, 3, dalej po 1 | ta sama melodyjka, od dwóch nut (0,5 s) do pełnej z akordami (3 s); pradawna zaczyna się gongiem z głębi (4,4 s), sekretna piskiem gumowej kaczki (3,7 s) |
| Ryba z mutacją | `mutacja` | 1 | szklane migotanie na wierzchu |
| Pierwsza ryba gatunku | `nowa` | 1 | szeroki, otwarty akord |
| Idealny hol | `idealny` | 4 | dwie jasne nuty na samej górze |
| Część łódki zbudowana, nowa łódka | `budowa` | 2 | trzy stuki młotka i dwie ciepłe nuty |
| Wędka zrobiona na złoto albo mistrzowska | `zloto` | 1 | światło biegnie po wędce od rękojeści do czubka |
| Fiord, co 12 do 35 s | `lod` | 4 | daleki lód, który śpiewa, i cichy wiatr |
| Wulkan, co 12 do 35 s | `lawa` | 4 | ciężkie bąble i pomruk |
| Miasto i Otchłań, co 12 do 35 s | `glebia` | 4 | dzwon pod wodą, głos bez słów, coś wielkiego, co woła |
| Tło | `morze` | 1 | fale o drewniany pomost, wiatr, daleka mewa (2 razy), skrzypienie drewna; bez melodii |
| Port | `muzyka` | 1 | spokojny walc na 3/4: szarpana struna i akordeon |
| Zatoka i osada | `muzyka_dzien` | 1 | lekka melodia na drewnianych płytkach, bez wysokiego A, bo ono oznacza branie |
| Fiord, Wulkan, Miasto | `muzyka_noc` | 1 | bardzo wolne dzwonki nad długimi akordami |

**Jedna tonacja.** Wszystko, co ma wysokość, jest w D-dur, razem z muzyką, więc dźwięki nie gryzą się, gdy grają
naraz. Branie to nuta A, która „pyta"; zacięcie i złowienie odpowiadają nutą D. Melodyjka złowienia (D–E–Fis–A) to
pierwszy takt muzyki portu. Dźwięki z melodią gra zawsze na tej samej wysokości; tylko szumy (woda, kołowrotek)
dostają losowo kilka procent w górę albo w dół, żeby nie brzmiały jak maszyna.

**Hol lepszych ryb** (od rzadkiej w górę) nie ma własnych plików. Gra nasze (`kolowrotek`, `skok`, `zerwana`, złowienia)
i zwykłe dźwięki Minecrafta, dobrane tak, żeby pasowały do D-dur: pytanie przy każdym rozkazie, dzwonek za „Idealnie”,
który z każdym stopniem mnożnika jest o nutę wyżej, stuk za „Dobrze”, niski bas za błąd, trzeszcząca żyłka przy spacji,
kliknięcie przy każdej linijce ceny na karcie i dzwonek przy sumie. Wszystkie są w jednym miejscu, w `Sounds.java`.

**Morze i muzyka w kółko.** Gra sama zaczyna je od nowa: morze co 48 s, muzykę po 2 do 4 minutach ciszy. Pliki są o 3 s dłuższe i
koniec jednego razu cichnie pod początkiem następnego, więc nie słychać miejsca łączenia (zmierzone: poziom wokół
łączenia jest taki sam jak w środku pętli, także gdy serwer spóźni się o tick). Gracz bez paczki zasobów słyszy
dotychczasowe dźwięki Minecrafta, bez morza i muzyki.

## Pomiary

Zmierzone na gotowych plikach OGG (po kompresji). „Głośność" to najgłośniejsze 0,1 s z poprawką na czułość ucha
(krzywa A), w dB poniżej pełnej skali. Wszystkie krótkie dźwięki mają ją równą (−18); kliki kołowrotka i luz celowo
−26, bo w 0,1 s mieści się jeden klik i przerwa; morze −22. Jak głośno gra je gra, ustawia `Sounds.java`.

| zdarzenie | plików | długość s | szczyt dB | głośność dBA | w paśmie 2–5 kHz % | KB razem | głośność w grze |
|---|---|---|---|---|---|---|---|
| `rzut` | 3 | 0,50 | −7,2…−5,9 | −18,3…−18,2 | 18…20 | 23 | 0,5 |
| `plusk` | 3 | 0,50…0,52 | −1,7 | −18,2 | 11…14 | 19 | 0,55 |
| `podplywa` | 3 | 1,00 | −3,5…−2,9 | −18,5…−18,1 | 0 | 34 | 0,4 (w holu 0,22) |
| `branie` | 5 | 0,62…0,64 | −10,9…−7,0 | −18,1…−17,9 | 0…1 | 33 | 0,9 |
| `zaciecie` | 3 | 0,42 | −1,9…−1,4 | −18,0 | 0 | 16 | 0,7 |
| `szybkie` | 4 | 0,50…0,52 | −11,3…−9,9 | −18,1…−18,0 | 3…16 | 24 | 0,5 |
| `kolowrotek` | 5 | 0,05 | −4,9…−3,9 | −26,3…−25,8 | 0…1 | 18 | 0,5 |
| `luz` | 3 | 0,14 | −8,2…−3,8 | −26,2…−26,1 | 0 | 14 | 0,38 |
| `ucieka` | 3 | 0,40 | −8,1…−7,7 | −18,1…−18,0 | 0 | 19 | 0,45 |
| `wraca` | 3 | 0,36 | −9,1…−8,7 | −18,1…−18,0 | 0 | 15 | 0,45 |
| `skok` | 3 | 0,30 | −3,8…−2,7 | −18,3…−18,2 | 14…22 | 18 | 0,55 |
| `zerwana` | 2 | 0,72 | −4,5…−3,0 | −18,2…−18,1 | 1 | 14 | 0,7 |
| `wyskok` | 3 | 0,85 | −3,7…−2,2 | −18,3…−18,2 | 9…11 | 29 | 0,6 |
| `zlowiona.zwykla` | 5 | 0,50 | −9,7…−9,1 | −18,0…−17,9 | 1…2 | 29 | 0,55 |
| `zlowiona.niezwykla` | 4 | 0,80 | −10,2…−8,8 | −18,0 | 1 | 32 | 0,62 |
| `zlowiona.rzadka` | 3 | 1,10 | −9,0…−8,1 | −18,0…−17,9 | 0…1 | 28 | 0,69 |
| `zlowiona.bardzo_rzadka` | 1 | 1,30 | −8,5 | −18,0 | 1 | 11 | 0,76 |
| `zlowiona.epicka` | 1 | 1,60 | −11,2 | −18,0 | 1 | 13 | 0,83 |
| `zlowiona.legendarna` | 1 | 2,40 | −11,9 | −17,9 | 1 | 17 | 0,9 |
| `zlowiona.mityczna` | 1 | 3,00 | −9,2 | −18,0 | 9 | 22 | 0,97 |
| `zlowiona.pradawna` | 1 | 4,40 | −9,4 | −18,1 | 12 | 27 | 1,0 |
| `zlowiona.sekretna` | 1 | 3,70 | −8,4 | −18,0 | 7 | 26 | 1,0 |
| `mutacja` | 1 | 1,35 | −8,8 | −18,1 | 3 | 11 | 0,6 |
| `nowa` | 1 | 1,05 | −8,4 | −18,0 | 4 | 10 | 0,6 |
| `idealny` | 4 | 0,85 | −13,6…−11,9 | −18,1…−17,9 | 0…16 | 32 | 0,6 |
| `budowa` | 2 | 1,85 | −6,0…−3,3 | −18,0 | 0 | 29 | 0,7 |
| `zloto` | 1 | 2,90 | −8,4 | −18,1 | 1 | 19 | 0,7 |
| `lod` | 4 | 6,11…6,34 | −9,4…−5,6 | −20,0…−19,7 | 0 | 85 | 0,28 |
| `lawa` | 4 | 4,51…5,24 | −1,7…−0,8 | −19,9…−19,7 | 1…2 | 75 | 0,28 |
| `glebia` | 4 | 6,80 | −6,9…−2,3 | −20,0 | 0 | 46 | 0,28 |
| `morze` | 1 | 51,00 | −10,3 | −22,0 | 6 | 420 | 0,3 |
| `muzyka` | 1 | 75,00 | −3,3 | −18,0 | 1 | 318 | 0,2 |
| `muzyka_dzien` | 1 | 57,76 | −2,0 | −16,5 | 0 | 213 | 0,2 |
| `muzyka_noc` | 1 | 59,40 | −4,2 | −14,5 | 1 | 201 | 0,2 |

Razem 86 plików, 1939 KB. Mono 44,1 kHz; wody (`lod`, `lawa`, `glebia`) 22 kHz; morze stereo i trzy melodie mono, 32 kHz ze `stream`.
Melodie są wyrównane do tej samej głośności średniej (−18,6 do −19,8 LUFS), a nie do najgłośniejszej nuty.

Pilnowane przy każdym budowaniu skryptu (inaczej skrypt kończy się błędem): szczyt najwyżej −0,3 dB, brak trzasku
na początku i końcu pliku, początek dźwięku w pierwszych 12 ms, razem poniżej 2 MB.

## Jak to zmienić

Z katalogu repozytorium (potrzebny ffmpeg):

    python3 resourcepack/lowisko_sfx.py --measure            # pliki, wpisy w sounds.json i tabela pomiarów
    python3 resourcepack/lowisko_sfx.py --demo <folder>      # do tego trzy pliki mp3 do odsłuchu

- **Za głośno / za cicho w grze:** liczby w `lowisko/.../Sounds.java` (np. `0.9f` przy braniu, `SEA_VOLUME`,
  `MUSIC_VOLUME`). Te same liczby są w słowniku `GAME` w skrypcie, ale tylko po to, żeby próbki mp3 brzmiały jak gra.
- **Inne brzmienie jednego dźwięku:** jego funkcja w skrypcie (`bite` to branie, `click` kołowrotek, `caught`
  złowienia, `sea` morze, `music` muzyka). Każdy dźwięk ma własne losowanie, więc zmiana jednego nie rusza reszty.
- **Inna melodia:** `TUNE` (nuty), `FORM` (akordy), `MOTIF` (melodyjka złowienia).
- **Więcej wariantów:** liczba przy zdarzeniu w `events()`.
- **Inna długość morza albo muzyki:** `SEA`, `MUSIC` w skrypcie i `SEA_SECONDS`, `MUSIC_SECONDS` w `Sounds.java`
  (test `SoundsTest` pilnuje, żeby się zgadzały).

Pliki trafiają do paczki zasobów przy `generator.py --zip-only` (folder `audio/lowisko`).
`SoundsTest` sprawdza: każde zdarzenie z kodu jest w `sounds.json` i odwrotnie, każdy plik istnieje, jest OGG Vorbis,
ma jeden kanał (morze dwa), długie mają `stream`, całość mieści się w 2 MB.

## Czego nie da się sprawdzić bez słuchania

- Czy brzmienie się podoba i czy po godzinie nie męczy (branie i klik kołowrotka słychać najczęściej).
- Proporcje głośności między dźwiękami, morzem i muzyką: są ustawione z pomiarów, nie z odsłuchu.
- Czy mewa i skrzypienie drewna brzmią jak mewa i drewno, a nie jak syntezator.
- Dźwięki z Minecrafta, których nie da się wyłączyć: jego własny rzut wędką i zwijanie żyłki przy kliknięciu grają
  razem z naszymi.
