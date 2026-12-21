# Legendy • Zbrojownia V2

Zmiany bazują na 2f2a5731. Do integracji potrzebny jest cały commit, w tym pliki w resourcepack. Uruchom `./gradlew :legendy:test :legendy:jar` i zbuduj paczkę zasobów standardową procedurą projektu. Zaktualizuj plugin Legendy i paczkę razem na środowisku testowym. Same modele nie włączą nowych ataków. Kod czyta pliki walka/bronie.yml i walka/efekty.yml z JAR przy uruchomieniu. Identyfikatory broni i zapis ekwipunku pozostają takie same.

## Próby w grze

W lobby sprawdź kombinacje na manekinie, następnie w walce sprawdź trafienia grupowe. Porównaj niską i wysoką jakość efektów. Przecięcie kilku stref w jednym uderzeniu ma dać jedno trafienie w przeciwnika. Osobne impulsy i pociski liczą się oddzielnie.

| Broń | Co sprawdzić |
| --- | --- |
| Kazen | Cięcie z lewej, pchnięcie, seria naprzemienna i obracający się wir |
| Ignar | Skrzydła żaru, podwójna eksplozja i wznoszący się feniks |
| Hyora | Trzy tory na wejściu, wychłodzenie, krzyż na końcu pchnięcia |
| Raigen | Rozgałęzienia i wiązki zmieniające stronę |
| Noctis | Hak przyciąga, kosa wraca do pozycji gracza wyznaczonej przy zawracaniu |
| Terron | Uderzenie przed graczem i wstrząsy rozchodzące się w czterech kierunkach |
| Umbra | Cztery szybkie kroki kombinacji, skrzyżowane ostrza oraz ataki klona z obu stron |
| Solaris | Dystans włóczni, poprzeczka, rozbłysk po osłonie |
| Astra | Trzy strzały zbiegają się na pierwszym celu w linii wzroku |
| Arcanum | Dwa pociski helisy i promień rozszczepiany na przemian |
| Draven | Szerokie skrzydła i rozszerzający się oddech |
| Hanami | Zamiatanie wachlarzem i płatki po leczeniu |
| Nereus | Trzy tory trójzębu, powrót rzutu i szerokie czoło fali |
| Feral | Krótkie doskoki, hak i seria lewych i prawych ciosów |
| Grimor | Pociski po przeciwnych łukach i trójkąt pieczęci |
| Vortex | Bełt przyspiesza, drugi odbija się raz od ściany, salwa krzyżuje tory |
| Crimson | Skrzyżowane cięcie, przyciągnięcie i wysysanie życia |
| Chronos | Opóźnione echo i obracające się wskazówki |
| Nebula | Uderzenia na orbicie i zbieżne pola przed wybuchem |
| Eternum | Pchnięcie z poprzeczką, rozłam i dwa ostrza światła |

Logika zasięgów i torów jest w combat/StrikePath.java i combat/Flight.java. Fray wykonuje trafienia, VfxStage pokazuje ich przebieg. Animacje używają modeli efektów, części ruchów gracza i pocisków. Nie wymagają moda klienta.
