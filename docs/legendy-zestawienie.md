# Legendy: zestawienie jajek i broni (stan na 20.12.2026)

Tabele poniżej są wypisane prosto z kodu gry (`Atlas`, `Roster`, `walka/bronie.yml`, `walka/efekty.yml`), nie z
pamięci. Ekonomia, szanse losowania i balans broni nie były zmieniane w tej przebudowie.

## Jajka (100 sztuk, 10 regionów po 10)

- **Cena** jest w kryształach (◆).
- **Odblokowanie**: pierwsze dwa jajka są otwarte od początku, każdy ukończony loch odblokowuje kolejną parę.
- **Szanse** to zwykłe losowanie. Dodatkowo działa gwarancja: po 29 otwarciach bez najrzadszego pomocnika
  trzydzieste daje go na pewno (okno jajka pokazuje wtedy 100%).
- W Wylęgarni jajka o numerach nieparzystych w regionie (1, 3, 5, 7, 9) stoją z przodu, parzyste tuż za nimi, wyżej.

| Nr | id | Region | Nr w regionie | Nazwa | Cena ◆ | Odblokowanie | Pomocnicy i szanse |
|---|---|---|---|---|---|---|---|
| 1 | 0 | Zielona Dolina | 1 | Jajo Rosy | 50 | od początku | Wilczek Dzikiej Kniei 56,1%, Śluz Dzikiej Kniei 30%, Żółw Dzikiej Kniei 10%, Golem Dzikiej Kniei 3%, Zaklinaczka Dzikiej Kniei 0,9% |
| 2 | 1 | Zielona Dolina | 2 | Jajo Echa | 53 | od początku | Pszczoła Dzikiej Kniei 56,05%, Śluz Dzikiej Kniei 30%, Nietoperz Dzikiej Kniei 10,03%, Ronin Dzikiej Kniei 3,02%, Mnich Dzikiej Kniei 0,9% |
| 3 | 2 | Zielona Dolina | 3 | Jajo Blasku | 56 | loch 1 • Brama • Zielona Dolina | Aksolotl Dzikiej Kniei 56,8%, Śluz Dzikiej Kniei 30%, Pająk Dzikiej Kniei 10,06%, Golem Dzikiej Kniei 3,04%, Łowczyni Dzikiej Kniei 0,1% |
| 4 | 3 | Zielona Dolina | 4 | Jajo Mgły | 59 | loch 1 • Brama • Zielona Dolina | Wilczek Dzikiej Kniei 56,849%, Sowa Dzikiej Kniei 30%, Pająk Dzikiej Kniei 10,09%, Ronin Dzikiej Kniei 3,06%, Mistrz Dzikiej Kniei 0,001% |
| 5 | 4 | Zielona Dolina | 5 | Jajo Iskier | 62 | loch 2 • Krypta • Zielona Dolina | Pszczoła Dzikiej Kniei 55,9%, Sowa Dzikiej Kniei 30%, Żółw Dzikiej Kniei 10,12%, Golem Dzikiej Kniei 3,08%, Zaklinaczka Dzikiej Kniei 0,9% |
| 6 | 5 | Zielona Dolina | 6 | Jajo Tajemnic | 65 | loch 2 • Krypta • Zielona Dolina | Aksolotl Dzikiej Kniei 55,85%, Sowa Dzikiej Kniei 30%, Nietoperz Dzikiej Kniei 10,15%, Władca Gromu 3,1%, Mnich Dzikiej Kniei 0,9% |
| 7 | 6 | Zielona Dolina | 7 | Jajo Pełni | 68 | loch 3 • Labirynt • Zielona Dolina | Kamienny Strażnik 56,6%, Lis Dzikiej Kniei 30%, Nietoperz Dzikiej Kniei 10,18%, Golem Dzikiej Kniei 3,12%, Łowczyni Dzikiej Kniei 0,1% |
| 8 | 7 | Zielona Dolina | 8 | Jajo Run | 71 | loch 3 • Labirynt • Zielona Dolina | Pszczoła Dzikiej Kniei 56,649%, Iskra 30%, Pająk Dzikiej Kniei 10,21%, Ronin Dzikiej Kniei 3,14%, Mistrz Dzikiej Kniei 0,001% |
| 9 | 8 | Zielona Dolina | 9 | Jajo Świtu | 74 | loch 4 • Skarbiec • Zielona Dolina | Aksolotl Dzikiej Kniei 55,7%, Lis Dzikiej Kniei 30%, Opiekunka Źródeł 10,24%, Golem Dzikiej Kniei 3,16%, Zaklinaczka Dzikiej Kniei 0,9% |
| 10 | 9 | Zielona Dolina | 10 | Jajo Zaćmienia | 77 | loch 4 • Skarbiec • Zielona Dolina | Wilczek Dzikiej Kniei 55,65%, Śluz Dzikiej Kniei 30%, Żółw Dzikiej Kniei 10,27%, Ronin Dzikiej Kniei 3,18%, Smoczy Cesarz 0,9% |
| 11 | 10 | Złote Wydmy | 1 | Jajo Rosy | 80 | loch 5 • Cytadela • Zielona Dolina | Wilczek Słonecznych Wydm 55,6%, Śluz Słonecznych Wydm 30%, Żółw Słonecznych Wydm 10,3%, Golem Słonecznych Wydm 3,2%, Zaklinaczka Słonecznych Wydm 0,9% |
| 12 | 11 | Złote Wydmy | 2 | Jajo Echa | 83 | loch 5 • Cytadela • Zielona Dolina | Pszczoła Słonecznych Wydm 55,55%, Śluz Słonecznych Wydm 30%, Nietoperz Słonecznych Wydm 10,33%, Ronin Słonecznych Wydm 3,22%, Mnich Słonecznych Wydm 0,9% |
| 13 | 12 | Złote Wydmy | 3 | Jajo Blasku | 86 | loch 6 • Brama • Złote Wydmy | Aksolotl Słonecznych Wydm 56,3%, Śluz Słonecznych Wydm 30%, Pająk Słonecznych Wydm 10,36%, Golem Słonecznych Wydm 3,24%, Łowczyni Słonecznych Wydm 0,1% |
| 14 | 13 | Złote Wydmy | 4 | Jajo Mgły | 89 | loch 6 • Brama • Złote Wydmy | Wilczek Słonecznych Wydm 56,349%, Sowa Słonecznych Wydm 30%, Pająk Słonecznych Wydm 10,39%, Ronin Słonecznych Wydm 3,26%, Mistrz Słonecznych Wydm 0,001% |
| 15 | 14 | Złote Wydmy | 5 | Jajo Iskier | 92 | loch 7 • Krypta • Złote Wydmy | Pszczoła Słonecznych Wydm 55,4%, Sowa Słonecznych Wydm 30%, Żółw Słonecznych Wydm 10,42%, Golem Słonecznych Wydm 3,28%, Zaklinaczka Słonecznych Wydm 0,9% |
| 16 | 15 | Złote Wydmy | 6 | Jajo Tajemnic | 95 | loch 7 • Krypta • Złote Wydmy | Aksolotl Słonecznych Wydm 55,35%, Sowa Słonecznych Wydm 30%, Nietoperz Słonecznych Wydm 10,45%, Szafirowy Feniks 3,3%, Mnich Słonecznych Wydm 0,9% |
| 17 | 16 | Złote Wydmy | 7 | Jajo Pełni | 98 | loch 8 • Labirynt • Złote Wydmy | Leśny Druid 56,1%, Lis Słonecznych Wydm 30%, Nietoperz Słonecznych Wydm 10,48%, Golem Słonecznych Wydm 3,32%, Łowczyni Słonecznych Wydm 0,1% |
| 18 | 17 | Złote Wydmy | 8 | Jajo Run | 101 | loch 8 • Labirynt • Złote Wydmy | Pszczoła Słonecznych Wydm 56,149%, Łowca Burz 30%, Pająk Słonecznych Wydm 10,51%, Ronin Słonecznych Wydm 3,34%, Mistrz Słonecznych Wydm 0,001% |
| 19 | 18 | Złote Wydmy | 9 | Jajo Świtu | 104 | loch 9 • Skarbiec • Złote Wydmy | Aksolotl Słonecznych Wydm 55,2%, Lis Słonecznych Wydm 30%, Piaskowy Duch 10,54%, Golem Słonecznych Wydm 3,36%, Zaklinaczka Słonecznych Wydm 0,9% |
| 20 | 19 | Złote Wydmy | 10 | Jajo Zaćmienia | 107 | loch 9 • Skarbiec • Złote Wydmy | Wilczek Słonecznych Wydm 55,15%, Śluz Słonecznych Wydm 30%, Żółw Słonecznych Wydm 10,57%, Ronin Słonecznych Wydm 3,38%, Królowa Gwiazd 0,9% |
| 21 | 20 | Kraina Lodu | 1 | Jajo Rosy | 110 | loch 10 • Cytadela • Złote Wydmy | Wilczek Wiecznej Zimy 55,1%, Śluz Wiecznej Zimy 30%, Żółw Wiecznej Zimy 10,6%, Golem Wiecznej Zimy 3,4%, Zaklinaczka Wiecznej Zimy 0,9% |
| 22 | 21 | Kraina Lodu | 2 | Jajo Echa | 113 | loch 10 • Cytadela • Złote Wydmy | Pszczoła Wiecznej Zimy 55,05%, Śluz Wiecznej Zimy 30%, Nietoperz Wiecznej Zimy 10,63%, Ronin Wiecznej Zimy 3,42%, Mnich Wiecznej Zimy 0,9% |
| 23 | 22 | Kraina Lodu | 3 | Jajo Blasku | 116 | loch 11 • Brama • Kraina Lodu | Aksolotl Wiecznej Zimy 55,8%, Śluz Wiecznej Zimy 30%, Pająk Wiecznej Zimy 10,66%, Golem Wiecznej Zimy 3,44%, Łowczyni Wiecznej Zimy 0,1% |
| 24 | 23 | Kraina Lodu | 4 | Jajo Mgły | 119 | loch 11 • Brama • Kraina Lodu | Wilczek Wiecznej Zimy 55,849%, Sowa Wiecznej Zimy 30%, Pająk Wiecznej Zimy 10,69%, Ronin Wiecznej Zimy 3,46%, Mistrz Wiecznej Zimy 0,001% |
| 25 | 24 | Kraina Lodu | 5 | Jajo Iskier | 122 | loch 12 • Krypta • Kraina Lodu | Pszczoła Wiecznej Zimy 54,9%, Sowa Wiecznej Zimy 30%, Żółw Wiecznej Zimy 10,72%, Golem Wiecznej Zimy 3,48%, Zaklinaczka Wiecznej Zimy 0,9% |
| 26 | 25 | Kraina Lodu | 6 | Jajo Tajemnic | 125 | loch 12 • Krypta • Kraina Lodu | Aksolotl Wiecznej Zimy 54,85%, Sowa Wiecznej Zimy 30%, Nietoperz Wiecznej Zimy 10,75%, Władca Gromu 3,5%, Mnich Wiecznej Zimy 0,9% |
| 27 | 26 | Kraina Lodu | 7 | Jajo Pełni | 128 | loch 13 • Labirynt • Kraina Lodu | Lodowy Mag 55,6%, Lis Wiecznej Zimy 30%, Nietoperz Wiecznej Zimy 10,78%, Golem Wiecznej Zimy 3,52%, Łowczyni Wiecznej Zimy 0,1% |
| 28 | 27 | Kraina Lodu | 8 | Jajo Run | 131 | loch 13 • Labirynt • Kraina Lodu | Pszczoła Wiecznej Zimy 55,649%, Nocny Kruk 30%, Pająk Wiecznej Zimy 10,81%, Ronin Wiecznej Zimy 3,54%, Mistrz Wiecznej Zimy 0,001% |
| 29 | 28 | Kraina Lodu | 9 | Jajo Świtu | 134 | loch 14 • Skarbiec • Kraina Lodu | Aksolotl Wiecznej Zimy 54,7%, Lis Wiecznej Zimy 30%, Córka Słońca 10,84%, Golem Wiecznej Zimy 3,56%, Zaklinaczka Wiecznej Zimy 0,9% |
| 30 | 29 | Kraina Lodu | 10 | Jajo Zaćmienia | 137 | loch 14 • Skarbiec • Kraina Lodu | Wilczek Wiecznej Zimy 55,45%, Śluz Wiecznej Zimy 30%, Żółw Wiecznej Zimy 10,87%, Ronin Wiecznej Zimy 3,58%, Demon Otchłani 0,1% |
| 31 | 30 | Koralowa Rafa | 1 | Jajo Rosy | 140 | loch 15 • Cytadela • Kraina Lodu | Wilczek Głębin 54,6%, Śluz Głębin 30%, Żółw Głębin 10,9%, Golem Głębin 3,6%, Zaklinaczka Głębin 0,9% |
| 32 | 31 | Koralowa Rafa | 2 | Jajo Echa | 143 | loch 15 • Cytadela • Kraina Lodu | Pszczoła Głębin 54,55%, Śluz Głębin 30%, Nietoperz Głębin 10,93%, Ronin Głębin 3,62%, Mnich Głębin 0,9% |
| 33 | 32 | Koralowa Rafa | 3 | Jajo Blasku | 146 | loch 16 • Brama • Koralowa Rafa | Aksolotl Głębin 55,3%, Śluz Głębin 30%, Pająk Głębin 10,96%, Golem Głębin 3,64%, Łowczyni Głębin 0,1% |
| 34 | 33 | Koralowa Rafa | 4 | Jajo Mgły | 149 | loch 16 • Brama • Koralowa Rafa | Wilczek Głębin 55,349%, Sowa Głębin 30%, Pająk Głębin 10,99%, Ronin Głębin 3,66%, Mistrz Głębin 0,001% |
| 35 | 34 | Koralowa Rafa | 5 | Jajo Iskier | 152 | loch 17 • Krypta • Koralowa Rafa | Pszczoła Głębin 54,4%, Sowa Głębin 30%, Żółw Głębin 11,02%, Golem Głębin 3,68%, Zaklinaczka Głębin 0,9% |
| 36 | 35 | Koralowa Rafa | 6 | Jajo Tajemnic | 155 | loch 17 • Krypta • Koralowa Rafa | Aksolotl Głębin 54,35%, Sowa Głębin 30%, Nietoperz Głębin 11,05%, Szafirowy Feniks 3,7%, Mnich Głębin 0,9% |
| 37 | 36 | Koralowa Rafa | 7 | Jajo Pełni | 158 | loch 18 • Labirynt • Koralowa Rafa | Kamienny Strażnik 55,1%, Lis Głębin 30%, Nietoperz Głębin 11,08%, Golem Głębin 3,72%, Łowczyni Głębin 0,1% |
| 38 | 37 | Koralowa Rafa | 8 | Jajo Run | 161 | loch 18 • Labirynt • Koralowa Rafa | Pszczoła Głębin 55,149%, Iskra 30%, Pająk Głębin 11,11%, Ronin Głębin 3,74%, Mistrz Głębin 0,001% |
| 39 | 38 | Koralowa Rafa | 9 | Jajo Świtu | 164 | loch 19 • Skarbiec • Koralowa Rafa | Aksolotl Głębin 54,2%, Lis Głębin 30%, Opiekunka Źródeł 11,14%, Golem Głębin 3,76%, Zaklinaczka Głębin 0,9% |
| 40 | 39 | Koralowa Rafa | 10 | Jajo Zaćmienia | 167 | loch 19 • Skarbiec • Koralowa Rafa | Wilczek Głębin 55,049%, Śluz Głębin 30%, Żółw Głębin 11,17%, Ronin Głębin 3,78%, Bóg Czasu 0,001% |
| 41 | 40 | Grzybowy Las | 1 | Jajo Rosy | 170 | loch 20 • Cytadela • Koralowa Rafa | Wilczek Grzybowych Wysp 54,1%, Śluz Grzybowych Wysp 30%, Żółw Grzybowych Wysp 11,2%, Golem Grzybowych Wysp 3,8%, Zaklinaczka Grzybowych Wysp 0,9% |
| 42 | 41 | Grzybowy Las | 2 | Jajo Echa | 173 | loch 20 • Cytadela • Koralowa Rafa | Pszczoła Grzybowych Wysp 54,05%, Śluz Grzybowych Wysp 30%, Nietoperz Grzybowych Wysp 11,23%, Ronin Grzybowych Wysp 3,82%, Mnich Grzybowych Wysp 0,9% |
| 43 | 42 | Grzybowy Las | 3 | Jajo Blasku | 176 | loch 21 • Brama • Grzybowy Las | Aksolotl Grzybowych Wysp 54,8%, Śluz Grzybowych Wysp 30%, Pająk Grzybowych Wysp 11,26%, Golem Grzybowych Wysp 3,84%, Łowczyni Grzybowych Wysp 0,1% |
| 44 | 43 | Grzybowy Las | 4 | Jajo Mgły | 179 | loch 21 • Brama • Grzybowy Las | Wilczek Grzybowych Wysp 54,849%, Sowa Grzybowych Wysp 30%, Pająk Grzybowych Wysp 11,29%, Ronin Grzybowych Wysp 3,86%, Mistrz Grzybowych Wysp 0,001% |
| 45 | 44 | Grzybowy Las | 5 | Jajo Iskier | 182 | loch 22 • Krypta • Grzybowy Las | Pszczoła Grzybowych Wysp 53,9%, Sowa Grzybowych Wysp 30%, Żółw Grzybowych Wysp 11,32%, Golem Grzybowych Wysp 3,88%, Zaklinaczka Grzybowych Wysp 0,9% |
| 46 | 45 | Grzybowy Las | 6 | Jajo Tajemnic | 185 | loch 22 • Krypta • Grzybowy Las | Aksolotl Grzybowych Wysp 53,85%, Sowa Grzybowych Wysp 30%, Nietoperz Grzybowych Wysp 11,35%, Władca Gromu 3,9%, Mnich Grzybowych Wysp 0,9% |
| 47 | 46 | Grzybowy Las | 7 | Jajo Pełni | 188 | loch 23 • Labirynt • Grzybowy Las | Leśny Druid 54,6%, Lis Grzybowych Wysp 30%, Nietoperz Grzybowych Wysp 11,38%, Golem Grzybowych Wysp 3,92%, Łowczyni Grzybowych Wysp 0,1% |
| 48 | 47 | Grzybowy Las | 8 | Jajo Run | 191 | loch 23 • Labirynt • Grzybowy Las | Pszczoła Grzybowych Wysp 54,649%, Łowca Burz 30%, Pająk Grzybowych Wysp 11,41%, Ronin Grzybowych Wysp 3,94%, Mistrz Grzybowych Wysp 0,001% |
| 49 | 48 | Grzybowy Las | 9 | Jajo Świtu | 194 | loch 24 • Skarbiec • Grzybowy Las | Aksolotl Grzybowych Wysp 53,7%, Lis Grzybowych Wysp 30%, Piaskowy Duch 11,44%, Golem Grzybowych Wysp 3,96%, Zaklinaczka Grzybowych Wysp 0,9% |
| 50 | 49 | Grzybowy Las | 10 | Jajo Zaćmienia | 197 | loch 24 • Skarbiec • Grzybowy Las | Wilczek Grzybowych Wysp 53,65%, Śluz Grzybowych Wysp 30%, Żółw Grzybowych Wysp 11,47%, Ronin Grzybowych Wysp 3,98%, Smoczy Cesarz 0,9% |
| 51 | 50 | Kuźnia Magmy | 1 | Jajo Rosy | 200 | loch 25 • Cytadela • Grzybowy Las | Wilczek Bazaltu 53,6%, Śluz Bazaltu 30%, Żółw Bazaltu 11,5%, Golem Bazaltu 4%, Zaklinaczka Bazaltu 0,9% |
| 52 | 51 | Kuźnia Magmy | 2 | Jajo Echa | 203 | loch 25 • Cytadela • Grzybowy Las | Pszczoła Bazaltu 53,55%, Śluz Bazaltu 30%, Nietoperz Bazaltu 11,53%, Ronin Bazaltu 4,02%, Mnich Bazaltu 0,9% |
| 53 | 52 | Kuźnia Magmy | 3 | Jajo Blasku | 206 | loch 26 • Brama • Kuźnia Magmy | Aksolotl Bazaltu 54,3%, Śluz Bazaltu 30%, Pająk Bazaltu 11,56%, Golem Bazaltu 4,04%, Łowczyni Bazaltu 0,1% |
| 54 | 53 | Kuźnia Magmy | 4 | Jajo Mgły | 209 | loch 26 • Brama • Kuźnia Magmy | Wilczek Bazaltu 54,349%, Sowa Bazaltu 30%, Pająk Bazaltu 11,59%, Ronin Bazaltu 4,06%, Mistrz Bazaltu 0,001% |
| 55 | 54 | Kuźnia Magmy | 5 | Jajo Iskier | 212 | loch 27 • Krypta • Kuźnia Magmy | Pszczoła Bazaltu 53,4%, Sowa Bazaltu 30%, Żółw Bazaltu 11,62%, Golem Bazaltu 4,08%, Zaklinaczka Bazaltu 0,9% |
| 56 | 55 | Kuźnia Magmy | 6 | Jajo Tajemnic | 215 | loch 27 • Krypta • Kuźnia Magmy | Aksolotl Bazaltu 53,35%, Sowa Bazaltu 30%, Nietoperz Bazaltu 11,65%, Szafirowy Feniks 4,1%, Mnich Bazaltu 0,9% |
| 57 | 56 | Kuźnia Magmy | 7 | Jajo Pełni | 218 | loch 28 • Labirynt • Kuźnia Magmy | Lodowy Mag 54,1%, Lis Bazaltu 30%, Nietoperz Bazaltu 11,68%, Golem Bazaltu 4,12%, Łowczyni Bazaltu 0,1% |
| 58 | 57 | Kuźnia Magmy | 8 | Jajo Run | 221 | loch 28 • Labirynt • Kuźnia Magmy | Pszczoła Bazaltu 54,149%, Nocny Kruk 30%, Pająk Bazaltu 11,71%, Ronin Bazaltu 4,14%, Mistrz Bazaltu 0,001% |
| 59 | 58 | Kuźnia Magmy | 9 | Jajo Świtu | 224 | loch 29 • Skarbiec • Kuźnia Magmy | Aksolotl Bazaltu 53,2%, Lis Bazaltu 30%, Córka Słońca 11,74%, Golem Bazaltu 4,16%, Zaklinaczka Bazaltu 0,9% |
| 60 | 59 | Kuźnia Magmy | 10 | Jajo Zaćmienia | 227 | loch 29 • Skarbiec • Kuźnia Magmy | Wilczek Bazaltu 53,15%, Śluz Bazaltu 30%, Żółw Bazaltu 11,77%, Ronin Bazaltu 4,18%, Królowa Gwiazd 0,9% |
| 61 | 60 | Bambusowy Gaj | 1 | Jajo Rosy | 230 | loch 30 • Cytadela • Kuźnia Magmy | Wilczek Jadeitu 53,1%, Śluz Jadeitu 30%, Żółw Jadeitu 11,8%, Golem Jadeitu 4,2%, Zaklinaczka Jadeitu 0,9% |
| 62 | 61 | Bambusowy Gaj | 2 | Jajo Echa | 233 | loch 30 • Cytadela • Kuźnia Magmy | Pszczoła Jadeitu 53,05%, Śluz Jadeitu 30%, Nietoperz Jadeitu 11,83%, Ronin Jadeitu 4,22%, Mnich Jadeitu 0,9% |
| 63 | 62 | Bambusowy Gaj | 3 | Jajo Blasku | 236 | loch 31 • Brama • Bambusowy Gaj | Aksolotl Jadeitu 53,8%, Śluz Jadeitu 30%, Pająk Jadeitu 11,86%, Golem Jadeitu 4,24%, Łowczyni Jadeitu 0,1% |
| 64 | 63 | Bambusowy Gaj | 4 | Jajo Mgły | 239 | loch 31 • Brama • Bambusowy Gaj | Wilczek Jadeitu 53,849%, Sowa Jadeitu 30%, Pająk Jadeitu 11,89%, Ronin Jadeitu 4,26%, Mistrz Jadeitu 0,001% |
| 65 | 64 | Bambusowy Gaj | 5 | Jajo Iskier | 242 | loch 32 • Krypta • Bambusowy Gaj | Pszczoła Jadeitu 52,9%, Sowa Jadeitu 30%, Żółw Jadeitu 11,92%, Golem Jadeitu 4,28%, Zaklinaczka Jadeitu 0,9% |
| 66 | 65 | Bambusowy Gaj | 6 | Jajo Tajemnic | 245 | loch 32 • Krypta • Bambusowy Gaj | Aksolotl Jadeitu 52,85%, Sowa Jadeitu 30%, Nietoperz Jadeitu 11,95%, Władca Gromu 4,3%, Mnich Jadeitu 0,9% |
| 67 | 66 | Bambusowy Gaj | 7 | Jajo Pełni | 248 | loch 33 • Labirynt • Bambusowy Gaj | Kamienny Strażnik 53,6%, Lis Jadeitu 30%, Nietoperz Jadeitu 11,98%, Golem Jadeitu 4,32%, Łowczyni Jadeitu 0,1% |
| 68 | 67 | Bambusowy Gaj | 8 | Jajo Run | 251 | loch 33 • Labirynt • Bambusowy Gaj | Pszczoła Jadeitu 53,649%, Iskra 30%, Pająk Jadeitu 12,01%, Ronin Jadeitu 4,34%, Mistrz Jadeitu 0,001% |
| 69 | 68 | Bambusowy Gaj | 9 | Jajo Świtu | 254 | loch 34 • Skarbiec • Bambusowy Gaj | Aksolotl Jadeitu 52,7%, Lis Jadeitu 30%, Opiekunka Źródeł 12,04%, Golem Jadeitu 4,36%, Zaklinaczka Jadeitu 0,9% |
| 70 | 69 | Bambusowy Gaj | 10 | Jajo Zaćmienia | 257 | loch 34 • Skarbiec • Bambusowy Gaj | Wilczek Jadeitu 53,45%, Śluz Jadeitu 30%, Żółw Jadeitu 12,07%, Ronin Jadeitu 4,38%, Demon Otchłani 0,1% |
| 71 | 70 | Kryształowe Groty | 1 | Jajo Rosy | 260 | loch 35 • Cytadela • Bambusowy Gaj | Wilczek Geody 52,6%, Śluz Geody 30%, Żółw Geody 12,1%, Golem Geody 4,4%, Zaklinaczka Geody 0,9% |
| 72 | 71 | Kryształowe Groty | 2 | Jajo Echa | 263 | loch 35 • Cytadela • Bambusowy Gaj | Pszczoła Geody 52,55%, Śluz Geody 30%, Nietoperz Geody 12,13%, Ronin Geody 4,42%, Mnich Geody 0,9% |
| 73 | 72 | Kryształowe Groty | 3 | Jajo Blasku | 266 | loch 36 • Brama • Kryształowe Groty | Aksolotl Geody 53,3%, Śluz Geody 30%, Pająk Geody 12,16%, Golem Geody 4,44%, Łowczyni Geody 0,1% |
| 74 | 73 | Kryształowe Groty | 4 | Jajo Mgły | 269 | loch 36 • Brama • Kryształowe Groty | Wilczek Geody 53,349%, Sowa Geody 30%, Pająk Geody 12,19%, Ronin Geody 4,46%, Mistrz Geody 0,001% |
| 75 | 74 | Kryształowe Groty | 5 | Jajo Iskier | 272 | loch 37 • Krypta • Kryształowe Groty | Pszczoła Geody 52,4%, Sowa Geody 30%, Żółw Geody 12,22%, Golem Geody 4,48%, Zaklinaczka Geody 0,9% |
| 76 | 75 | Kryształowe Groty | 6 | Jajo Tajemnic | 275 | loch 37 • Krypta • Kryształowe Groty | Aksolotl Geody 52,35%, Sowa Geody 30%, Nietoperz Geody 12,25%, Szafirowy Feniks 4,5%, Mnich Geody 0,9% |
| 77 | 76 | Kryształowe Groty | 7 | Jajo Pełni | 278 | loch 38 • Labirynt • Kryształowe Groty | Leśny Druid 53,1%, Lis Geody 30%, Nietoperz Geody 12,28%, Golem Geody 4,52%, Łowczyni Geody 0,1% |
| 78 | 77 | Kryształowe Groty | 8 | Jajo Run | 281 | loch 38 • Labirynt • Kryształowe Groty | Pszczoła Geody 53,149%, Łowca Burz 30%, Pająk Geody 12,31%, Ronin Geody 4,54%, Mistrz Geody 0,001% |
| 79 | 78 | Kryształowe Groty | 9 | Jajo Świtu | 284 | loch 39 • Skarbiec • Kryształowe Groty | Aksolotl Geody 52,2%, Lis Geody 30%, Piaskowy Duch 12,34%, Golem Geody 4,56%, Zaklinaczka Geody 0,9% |
| 80 | 79 | Kryształowe Groty | 10 | Jajo Zaćmienia | 287 | loch 39 • Skarbiec • Kryształowe Groty | Wilczek Geody 53,049%, Śluz Geody 30%, Żółw Geody 12,37%, Ronin Geody 4,58%, Bóg Czasu 0,001% |
| 81 | 80 | Wyspy Burz | 1 | Jajo Rosy | 290 | loch 40 • Cytadela • Kryształowe Groty | Wilczek Piorunów 52,1%, Śluz Piorunów 30%, Żółw Piorunów 12,4%, Golem Piorunów 4,6%, Zaklinaczka Piorunów 0,9% |
| 82 | 81 | Wyspy Burz | 2 | Jajo Echa | 293 | loch 40 • Cytadela • Kryształowe Groty | Pszczoła Piorunów 52,05%, Śluz Piorunów 30%, Nietoperz Piorunów 12,43%, Ronin Piorunów 4,62%, Mnich Piorunów 0,9% |
| 83 | 82 | Wyspy Burz | 3 | Jajo Blasku | 296 | loch 41 • Brama • Wyspy Burz | Aksolotl Piorunów 52,8%, Śluz Piorunów 30%, Pająk Piorunów 12,46%, Golem Piorunów 4,64%, Łowczyni Piorunów 0,1% |
| 84 | 83 | Wyspy Burz | 4 | Jajo Mgły | 299 | loch 41 • Brama • Wyspy Burz | Wilczek Piorunów 52,849%, Sowa Piorunów 30%, Pająk Piorunów 12,49%, Ronin Piorunów 4,66%, Mistrz Piorunów 0,001% |
| 85 | 84 | Wyspy Burz | 5 | Jajo Iskier | 302 | loch 42 • Krypta • Wyspy Burz | Pszczoła Piorunów 51,9%, Sowa Piorunów 30%, Żółw Piorunów 12,52%, Golem Piorunów 4,68%, Zaklinaczka Piorunów 0,9% |
| 86 | 85 | Wyspy Burz | 6 | Jajo Tajemnic | 305 | loch 42 • Krypta • Wyspy Burz | Aksolotl Piorunów 51,85%, Sowa Piorunów 30%, Nietoperz Piorunów 12,55%, Władca Gromu 4,7%, Mnich Piorunów 0,9% |
| 87 | 86 | Wyspy Burz | 7 | Jajo Pełni | 308 | loch 43 • Labirynt • Wyspy Burz | Lodowy Mag 52,6%, Lis Piorunów 30%, Nietoperz Piorunów 12,58%, Golem Piorunów 4,72%, Łowczyni Piorunów 0,1% |
| 88 | 87 | Wyspy Burz | 8 | Jajo Run | 311 | loch 43 • Labirynt • Wyspy Burz | Pszczoła Piorunów 52,649%, Nocny Kruk 30%, Pająk Piorunów 12,61%, Ronin Piorunów 4,74%, Mistrz Piorunów 0,001% |
| 89 | 88 | Wyspy Burz | 9 | Jajo Świtu | 314 | loch 44 • Skarbiec • Wyspy Burz | Aksolotl Piorunów 51,7%, Lis Piorunów 30%, Córka Słońca 12,64%, Golem Piorunów 4,76%, Zaklinaczka Piorunów 0,9% |
| 90 | 89 | Wyspy Burz | 10 | Jajo Zaćmienia | 317 | loch 44 • Skarbiec • Wyspy Burz | Wilczek Piorunów 51,65%, Śluz Piorunów 30%, Żółw Piorunów 12,67%, Ronin Piorunów 4,78%, Smoczy Cesarz 0,9% |
| 91 | 90 | Astralne Ruiny | 1 | Jajo Rosy | 320 | loch 45 • Cytadela • Wyspy Burz | Wilczek Kresu 51,6%, Śluz Kresu 30%, Żółw Kresu 12,7%, Golem Kresu 4,8%, Zaklinaczka Kresu 0,9% |
| 92 | 91 | Astralne Ruiny | 2 | Jajo Echa | 323 | loch 45 • Cytadela • Wyspy Burz | Pszczoła Kresu 51,55%, Śluz Kresu 30%, Nietoperz Kresu 12,73%, Ronin Kresu 4,82%, Mnich Kresu 0,9% |
| 93 | 92 | Astralne Ruiny | 3 | Jajo Blasku | 326 | loch 46 • Brama • Astralne Ruiny | Aksolotl Kresu 52,3%, Śluz Kresu 30%, Pająk Kresu 12,76%, Golem Kresu 4,84%, Łowczyni Kresu 0,1% |
| 94 | 93 | Astralne Ruiny | 4 | Jajo Mgły | 329 | loch 46 • Brama • Astralne Ruiny | Wilczek Kresu 52,349%, Sowa Kresu 30%, Pająk Kresu 12,79%, Ronin Kresu 4,86%, Mistrz Kresu 0,001% |
| 95 | 94 | Astralne Ruiny | 5 | Jajo Iskier | 332 | loch 47 • Krypta • Astralne Ruiny | Pszczoła Kresu 51,4%, Sowa Kresu 30%, Żółw Kresu 12,82%, Golem Kresu 4,88%, Zaklinaczka Kresu 0,9% |
| 96 | 95 | Astralne Ruiny | 6 | Jajo Tajemnic | 335 | loch 47 • Krypta • Astralne Ruiny | Aksolotl Kresu 51,35%, Sowa Kresu 30%, Nietoperz Kresu 12,85%, Szafirowy Feniks 4,9%, Mnich Kresu 0,9% |
| 97 | 96 | Astralne Ruiny | 7 | Jajo Pełni | 338 | loch 48 • Labirynt • Astralne Ruiny | Kamienny Strażnik 52,1%, Lis Kresu 30%, Nietoperz Kresu 12,88%, Golem Kresu 4,92%, Łowczyni Kresu 0,1% |
| 98 | 97 | Astralne Ruiny | 8 | Jajo Run | 341 | loch 48 • Labirynt • Astralne Ruiny | Pszczoła Kresu 52,149%, Iskra 30%, Pająk Kresu 12,91%, Ronin Kresu 4,94%, Mistrz Kresu 0,001% |
| 99 | 98 | Astralne Ruiny | 9 | Jajo Świtu | 344 | loch 49 • Skarbiec • Astralne Ruiny | Aksolotl Kresu 51,2%, Lis Kresu 30%, Opiekunka Źródeł 12,94%, Golem Kresu 4,96%, Zaklinaczka Kresu 0,9% |
| 100 | 99 | Astralne Ruiny | 10 | Jajo Zaćmienia | 347 | loch 49 • Skarbiec • Astralne Ruiny | Wilczek Kresu 51,15%, Śluz Kresu 30%, Żółw Kresu 12,97%, Ronin Kresu 4,98%, Królowa Gwiazd 0,9% |

## Bronie (20 sztuk)

„Motyw efektów” to rodzina efektów wizualnych ataku (zamach, smuga, trafienie). „Rodzina dźwięku” to brzmienie
zamachu i uderzenia; do tego każda broń ma dźwięki swojego żywiołu.

| id | Nazwa | Rodzaj | Żywioł | Rzadkość | Motyw efektów | Rodzina dźwięku |
|---|---|---|---|---|---|---|
| kazen | Kazen (Katana Wiatru) | Katana | Wiatr | Niepospolita | wiatr (spirala, rozcięcie) | lekkie ostrze |
| ignar | Ignar (Miecz Feniksa) | Miecz | Ogień | Epicka | magma (pęknięcia, odłamki skał) | ostrze |
| hyora | Hyora (Lodowa Katana) | Katana | Lód | Rzadka | lód (odłamki, kryształy) | lekkie ostrze |
| raigen | Raigen (Ostrze Burzy) | Katana | Elektryczność | Epicka | burza (wyładowania) | lekkie ostrze |
| noctis | Noctis (Kosa Otchłani) | Kosa | Ciemność | Legendarna | astral (gwiazdy, konstelacja) | ciężkie ostrze |
| terron | Terron (Młot Tytana) | Młot | Ziemia | Rzadka | magma (pęknięcia, odłamki skał) | obuch |
| umbra | Umbra (Sztylety Cienia) | Sztylety | Cień | Niepospolita | kryształy (ostrze energii, odłamki) | lekkie ostrze |
| solaris | Solaris (Włócznia Światła) | Włócznia | Światło | Rzadka | piasek i złote runy | pchnięcie |
| astra | Astra (Łuk Gwiazd) | Łuk | Kosmos | Epicka | astral (gwiazdy, konstelacja) | łuk |
| arcanum | Arcanum (Kostur Arcymaga) | Kostur | Magia | Legendarna | zarodniki (pocisk, chmurka) | magia |
| draven | Draven (Wielki Miecz Smoka) | Wielki miecz | Smoczy ogień | Legendarna | magma (pęknięcia, odłamki skał) | ciężkie ostrze |
| hanami | Hanami (Ostrze Sakury) | Katana | Natura | Epicka | natura (liście, płatki) | lekkie ostrze |
| nereus | Nereus (Trójząb Oceanu) | Trójząb | Woda | Niepospolita | woda (spirala, bąbelki) | pchnięcie |
| feral | Feral (Rękawice Bestii) | Rękawice | Energia | Zwykła | burza (wyładowania) | pięści |
| grimor | Grimor (Księga Zaklęć) | Księga | Magia runiczna | Rzadka | zarodniki (pocisk, chmurka) | magia |
| vortex | Vortex (Kusza Mechaniczna) | Kusza | Technologia | Zwykła | burza (wyładowania) | kusza |
| crimson | Crimson (Ostrze Krwi) | Miecz | Karmazynowa energia | Legendarna | kryształy (ostrze energii, odłamki) | ostrze |
| chronos | Chronos (Katana Czasu) | Katana | Czas | Mityczna | piasek i złote runy | lekkie ostrze |
| nebula | Nebula (Miecz Galaktyki) | Miecz | Kosmos | Mityczna | astral (gwiazdy, konstelacja) | ostrze |
| eternum | Eternum (Ostrze Stwórcy) | Miecz | Energia pierwotna | Sekretna | piasek i złote runy | ostrze |

## Co się zmieniło i jak to sprawdzić w grze

1. **Wylęgarnia jest jedną ekspozycją na północnym łuku Koloseum.** Stań na środku róży i spójrz na północ: od lewej
   Zielona Dolina, po prawej Astralne Ruiny. Nad każdym regionem wisi sztandar z symbolem i nazwa regionu.
2. **Jedna płaska alejka.** Przejdź od pierwszego do ostatniego jajka: bez schodów, murków i skakania.
3. **100 różnych jajek.** Każde ma własny model; ostatnie w regionie są najbogatsze. Pod każdym leży mała złota płytka.
4. **Opis po spojrzeniu.** Najedź celownikiem na jajko: złoty obrys i jeden opis (nazwa, region, numer, cena, czy
   odblokowane, czego brakuje). Widzisz go tylko Ty. Sprawdź też górne jajko z alejki.
5. **Kliknięcie otwiera okno, nigdy nie kupuje.** PPM albo LPM na jajku: okno z 5 pomocnikami, szansami, saldem,
   strzałkami „poprzednie/następne jajko”. Zablokowane jajko mówi, który loch ukończyć, i prowadzi do mapy lochów.
6. **Animacja wyklucia w 4 fazach.** Kup jajko ×1 i ×10: kopia jajka unosi się przed Tobą, kołysze, pęka, pokazuje
   pomocnika. Jajko na ekspozycji się nie rusza. Shift pomija. Potem okno wyniku (Wyposaż, Otwórz ponownie,
   Pomocnicy, Wróć do jajka).
7. **Ostatnie jajko.** Otwórz okno jakiegoś jajka, wyjdź z serwera, wróć. Kompas → Wylęgarnia → „Wróć do ostatniego
   jajka”: stajesz przed nim, patrzysz na nie, świeci 2,5 s. Jest też „Mój aktualny region” i wybór regionu.
8. **Po lochu.** Ukończ loch, który odblokowuje jajka: dostajesz wiadomość, nowa para świeci na turkusowo. Nikt Cię
   nie teleportuje.
9. **Bronie.** 6 broni przerysowanych (Raigen, Noctis, Umbra, Solaris, Arcanum, Nereus), 6 poprawionych (Kazen,
   Hyora, Astra, Hanami, Crimson, Chronos), wszystkie mają poprawiony chwyt w dłoni i ikony na cały slot. Weź każdą do ręki, obejrzyj z 1. i 3. osoby (F5).
10. **Efekty ataków.** Każdy atak ma 5 taktów: przygotowanie, ruch, kontakt, trafienie, wygaszanie. Uderz manekina
    na Placu treningowym każdą bronią; uderz też w powietrze (pudło: bez błysku trafienia i bez dźwięku trafienia).
11. **Dźwięki.** Każda rodzina broni brzmi inaczej, krytyk ma dodatkowy akcent, pokonanie wroga ma swój dźwięk.
12. **Ustawienia.** Zbrojownia → „Jakość efektów”: LPM NISKIE / STANDARDOWE / WYSOKIE, PPM efekty innych graczy
    (pełne / uproszczone / ukryte).

## Co da się ocenić tylko w grze

- Czy sztandary są zwrócone przodem do placu i czy nazwy regionów mieszczą się nad swoim regionem (pozycje są
  policzone, ale nikt z nas nie widział ich na prawdziwym kliencie).
- Wygląd jajek z bliska: przezroczystości, świecenie, czy ozdoby (rogi, korony) nie wchodzą w sąsiednie jajka.
- Czy złoty obrys i opis nie migają przy szybkim przesuwaniu celownika między jajkami.
- Wszystkie dźwięki: w chmurze nikt ich nie słyszał, są dobrane pomiarami. Szczególnie: czy narastanie przed
  pęknięciem jajka kończy się równo z błyskiem.
- Efekty z pierwszej osoby (czy nie zasłaniają celownika), płynność przy lagach, limity przy 4 graczach z pomocnikami.
- Bronie w dłoni na prawdziwym kliencie (podglądy liczą pozę tak jak gra, ale to nie jest zrzut z gry).

## Uwagi z przeglądu podglądów

- **Terron (Młot Tytana)** ma motyw „magma”, ale kolory bierze z żywiołu Ziemia, więc pęknięcia są złoto-brązowe,
  nie pomarańczowe jak lawa z briefu. Jeśli mają być pomarańczowe, trzeba zmienić kolory tego motywu (to decyzja
  wizualna, nie balans).
- **Noctis, ultimate „Szczelina wymiarowa”**: na podglądzie przez pierwsze 15 ticków prawie nic nie widać, szczelina
  pojawia się dopiero pod koniec. Warto sprawdzić w grze, czy ładowanie jest czytelne.
- **Noctis, „Kradzież energii”**: łuki są bardzo duże w stosunku do postaci; do oceny w grze.
- Podglądy architektury (`architektura/*.png`) pokazują zastępcze, nakrapiane jajka i napisy na ciemnym tle; w grze
  stoją prawdziwe modele, a napisy nie mają tła.
- Na arkuszu „przed/po” 8 z 20 broni wygląda tak samo po obu stronach: to zamierzone (audyt uznał je za dobre),
  zmienił się tylko chwyt i ikona.
