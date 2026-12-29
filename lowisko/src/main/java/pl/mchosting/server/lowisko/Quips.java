package pl.mchosting.server.lowisko;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * One friendly line about every fish, in one or two short rows. The chat says it when a fish is new, and it is always on
 * its page in the album. Seen often, so it never makes fun of the player.
 */
final class Quips {

    /** So many letters fit in a row on a phone and in the bag. */
    static final int ROW = 26;

    private static final Map<Species, List<String>> ALL = new EnumMap<>(Species.class);

    static {
        put(Species.PLOTKA, "Prawdziwa płotka,", "a nie żadna plotka.");
        put(Species.OKON, "Ma paski,", "ale to nie zebra.");
        put(Species.SLEDZ, "Ktoś mnie śledził.", "To był śledź!");
        put(Species.MAKRELA, "Modnie ubrana.", "Paski zawsze pasują.");
        put(Species.DORSZ, "Dorósł do tego,", "żeby być dorszem.");
        put(Species.LESZCZ, "Płaski jak naleśnik,", "a dumny jak król.");
        put(Species.FLADRA, "Dwa oczy na jednym boku.", "Drugi bok śpi.");
        put(Species.CIERNIK, "Mały, ale ma swoje", "ostre zdanie.");
        put(Species.KREWETKA, "Pływa tyłem, więc nie wie,", "dokąd zmierza.");
        put(Species.PSTRAG, "Połknął tęczę", "i nie żałuje.");
        put(Species.WEGORZ, "Najdłuższa ryba", "do krótkiej rozmowy.");
        put(Species.SZCZUPAK, "Uśmiech ma szeroki.", "Dentysta jest dumny.");
        put(Species.SUM, "Suma summarum:", "ma wspaniałe wąsy.");
        put(Species.KRAB, "Do domu wraca bokiem.", "Zawsze trafia.");
        put(Species.MEDUZA, "Bez kości, bez planu,", "bez pośpiechu.");
        put(Species.NAJEZKA, "Nie lubi się przytulać.", "Widać dlaczego.");
        put(Species.KONIK, "Najmniejszy koń świata.", "Siodła nie trzeba.");
        put(Species.OSMIORNICA, "Osiem rąk i żadna", "nie chce sprzątać.");
        put(Species.REKIN, "Koleń, czyli prawie", "koleżka.");
        put(Species.LATARNIK, "Nosi lampkę, bo boi się", "ciemności.");
        put(Species.MIECZNIK, "Zawsze pierwszy", "do krojenia tortu.");
        put(Species.SKARBNIK, "Pilnuje złota.", "Szczypie za darmo.");
        put(Species.KARP, "Myje się codziennie,", "dlatego tak błyszczy.");
        put(Species.PLASZCZKA, "Spadła z nieba", "i udaje, że nic.");
        put(Species.BLAZENEK, "Zna sto żartów.", "Wszystkie mokre.");
        put(Species.POKOLEC, "Królewski kolor,", "zwykły apetyt.");
        put(Species.CHETONIK, "Oko z tyłu?", "To tylko przebranie.");
        put(Species.KOSTERKA, "Kanciasta jak pudełko.", "W środku też ryba.");
        put(Species.TRABKA, "Umie zagrać", "tylko jedno: blup.");
        put(Species.ROZGWIAZDA, "Gwiazda, ale autografów", "nie rozdaje.");
        put(Species.JEZOWIEC, "Elegancki kapelusz,", "kłujące maniery.");
        put(Species.ROGATNICA, "Uparta jak osioł,", "tylko ładniejsza.");
        put(Species.ANANASEK, "Na pizzę?", "Lepiej jej nie pytać.");
        put(Species.PAPUGORYBA, "Powtarza wszystko,", "ale pod wodą.");
        put(Species.ZOLWIK, "Spóźnił się na haczyk", "o dwa dni.");
        put(Species.LANGUSTA, "Wąsy dłuższe", "niż cierpliwość.");
        put(Species.OSMIORNICZKA, "Macha uszami,", "żeby się przywitać.");
        put(Species.WSTAZNIK, "Wygląda jak prezent,", "który się rozwinął.");
        put(Species.USTNIK, "Cesarz rafy.", "Koronę zostawił w domu.");
        put(Species.MANDARYN, "Pomalował się sam", "i to bez lustra.");
        put(Species.LISCIASTY, "Udaje krzaczek.", "Prawie się udało.");
        put(Species.BOKSER, "Trenuje codziennie.", "Pokonał już bąbelek.");
        put(Species.SKRZYDLICA, "Piękna z daleka.", "Z daleka, mówię!");
        put(Species.PERLOPLAW, "Oddał perłę,", "zachował minę.");
        put(Species.SAMOGLOW, "Sama głowa.", "Reszta nie zdążyła.");
        put(Species.BOJOWNIK, "Walczy tylko o to,", "kto jest ładniejszy.");
        put(Species.RAFOGRZBIET, "Myśli, że jest wyspą.", "Rafa mu wierzy.");
        put(Species.PERLOWYSMOK, "Nie zieje ogniem,", "za to perłami.");
        put(Species.KARMAZYN, "Cały czerwony.", "Chyba z zimna.");
        put(Species.TASZA, "Okrągła i zadowolona.", "Można się uczyć.");
        put(Species.IGLA, "Zgubiła się kiedyś", "w stogu śniegu.");
        put(Species.SZPROTKA, "Szalik od babci", "to rzecz święta.");
        put(Species.KOSTKA, "Świeżość gwarantowana", "na sto lat.");
        put(Species.GOLEC, "Golec, bo futro", "zabrał mu pstrąg.");
        put(Species.SOPLOWKA, "Wisiała u dachu,", "aż spadła do wody.");
        put(Species.SZKLANA, "Widać ją na wylot,", "a sekretów nie zdradzi.");
        put(Species.LYZWIARKA, "Zrobiła piruet", "prosto na haczyk.");
        put(Species.LODOWKA, "W środku światło,", "mleko i ryba.");
        put(Species.ZEBACZ, "Myje zęby", "trzy razy dziennie.");
        put(Species.KRABSNIEZNY, "Lepi kulki śniegu", "szybciej niż wszyscy.");
        put(Species.KALMAR, "Pisze listy", "własnym atramentem.");
        put(Species.FUTRZAK, "Pstrąg, który", "wie, jak żyć na mrozie.");
        put(Species.BALWANEK, "Marchewka jego.", "Proszę nie jeść.");
        put(Species.ANIOLEK, "Lata pod wodą.", "Tak też można.");
        put(Species.RENIFER, "Ciągnął sanie,", "teraz ciągnie żyłkę.");
        put(Species.SNIEZYNKA, "Drugiej takiej samej", "nie ma na świecie.");
        put(Species.PINGWIN, "Przyszedł bez biletu", "i bez wstydu.");
        put(Species.LAMPION, "Oświetla drogę", "zgubionym szprotkom.");
        put(Species.MAMUT, "Miał wyginąć,", "ale zapomniał.");
        put(Species.LODOLAMACZ, "Przełamuje lody", "na każdym przyjęciu.");
        put(Species.KROLOWASNIEGU, "Zimna z wyglądu,", "serce ma ciepłe.");
        put(Species.RUMAK, "Galopuje po niebie,", "gdy nikt nie patrzy.");
        put(Species.WEGIELEK, "Święty Mikołaj", "szuka go do dziś.");
        put(Species.PAPRYCZKA, "Ostra ryba.", "Woda pod ręką?");
        put(Species.ZAPALKA, "Łatwo się zapala", "do nowych pomysłów.");
        put(Species.GRZANKA, "Zawsze spada", "masłem do wody.");
        put(Species.ISKIERKA, "Z Wojtusiem mruga", "od lat.");
        put(Species.SWIECZKA, "Zdmuchnij i pomyśl", "życzenie.");
        put(Species.SMIERDZIUSZEK, "Nikt go nie przytula,", "a szkoda.");
        put(Species.PETARDA, "Huczna impreza", "w małym opakowaniu.");
        put(Species.DYMEK, "Był tu przed chwilą.", "O, znowu jest!");
        put(Species.SALAMANDRA, "Opala się", "w lawie po szyję.");
        put(Species.KOMINIARZ, "Złap się za guzik", "i pomyśl o szczęściu.");
        put(Species.SZASZLYK, "Sam wskoczył na patyk.", "Naprawdę!");
        put(Species.BAZALTOWIEC, "Twardy z wierzchu,", "w środku też skała.");
        put(Species.OBSYDIANEK, "Najostrzejszy", "w swojej klasie.");
        put(Species.KOCIOLEK, "W domku gotuje zupę.", "Powoli.");
        put(Species.SKORPION, "Podaje rękę", "na gorąco.");
        put(Species.SMOCZEK, "Mały smok", "czy duży smoczek?");
        put(Species.NIETOPEREK, "Śpi do góry ogonem.");
        put(Species.KOMETA, "Leciała w kosmos,", "skręciła w morze.");
        put(Species.KOWAL, "Kuje żelazo,", "póki mokre.");
        put(Species.ZOLWWULKAN, "Wybucha rzadko,", "głównie śmiechem.");
        put(Species.SAMURAJ, "Kłania się nisko,", "bo tak wypada.");
        put(Species.SMOKWAWELSKI, "Po owcy z siarką", "pije tylko wodę.");
        put(Species.FENIKS, "Wstaje z popiołów", "przed śniadaniem.");
        put(Species.STARYBUT, "Rozmiar 43.", "Drugiego nie widać.");
        put(Species.OSCIAK, "Same ości,", "a tyle wdzięku.");
        put(Species.MONECIAK, "Orzeł czy reszka?", "Płetwa!");
        put(Species.KLUCZNIK, "Pasuje do drzwi,", "których nikt nie zna.");
        put(Species.KRANIK, "Kapie od stu lat.", "Kto go zakręci?");
        put(Species.SIEKIERNIK, "Nie rąbie drewna.", "Pracuje nad tym.");
        put(Species.SMUTAS, "Cieszy się na widok", "gości. Serio.");
        put(Species.SWIETLIK, "Zostawia światło", "włączone na noc.");
        put(Species.OGOREK, "Do kanapki", "się nie nadaje.");
        put(Species.POLYKACZ, "Zje wszystko,", "nawet większe od siebie.");
        put(Species.ZMIJOWIEC, "Uśmiecha się krzywo,", "ale szczerze.");
        put(Species.DUSZEK, "Straszy szeptem,", "żeby nikogo nie zbudzić.");
        put(Species.LODZIK, "Ma własną łódkę", "i nie płaci za port.");
        put(Species.AMFORNIK, "Mieszka w dzbanie.", "Czynsz: muszelka.");
        put(Species.BUTELKOWIEC, "List mówi:", "proszę oddać butelkę.");
        put(Species.NUREK, "Zszedł na dno po klucze", "i został.");
        put(Species.GORGONA, "Codziennie inna fryzura.", "Wszystkie syczą.");
        put(Species.NAKRECANA, "Trzy obroty kluczyka", "i płynie dalej.");
        put(Species.MIMIK, "To nie skrzynia.", "To język!");
        put(Species.GLADIATOR, "Walczy o wolność", "i dokładkę.");
        put(Species.KRAKENEK, "Statek w objęciach", "to jego przytulanka.");
        put(Species.KAPITAN, "Szuka załogi.", "Od trzystu lat.");
        put(Species.POSEJDON, "Widelec ma duży,", "bo lubi obiady.");
        put(Species.ATLANTYDA, "Miasto zaginęło,", "a tu proszę.");
        put(Species.SZTABKA, "Waży swoje.", "I to w złocie.");
        put(Species.PIRAT, "Jedno oko zakryte,", "drugie na skarb.");
        put(Species.KOSMONAUTA, "Mały plusk dla ryby,", "wielki dla rybek.");
        put(Species.BACZEK, "Kręci się od rana.", "Nie ma mdłości.");
        put(Species.SKARBONKA, "Brzęczy,", "gdy się śmieje.");
        put(Species.ARMATA, "Celuje bokiem,", "bo tak chodzi.");
        put(Species.UFO, "Przybywa w pokoju", "i w wodzie.");
        put(Species.CYKLON, "Koń, który nigdy", "nie biega prosto.");
        put(Species.MIDAS, "Czego dotknie, to złote.", "Wędka nie.");
        put(Species.KORSARZ, "Zakopał skarb.", "Tylko pod którą falą?");
        put(Species.KSIEZYC, "Gdy śpi,", "robi się przypływ.");
        put(Species.CHARYBDA, "Wciąga wszystko,", "także rozmową.");
        put(Species.PASZCZA, "Czekała tu dłużej", "niż dinozaury.");
        put(Species.PLEZJOZAUR, "Szyja długa jak kolejka", "do rybaka.");
        put(Species.TRYLOBIT, "Pół miliarda lat", "i ani zmarszczki.");
        put(Species.ICHTIOZAUR, "Pamięta wulkan,", "gdy był pagórkiem.");
        put(Species.AMONIT, "Kręci się w kółko", "od miliona pokoleń.");
        put(Species.KACZKA, "Kwak.");
    }

    private Quips() {}

    private static void put(Species species, String... rows) {
        ALL.put(species, List.of(rows));
    }

    /** One or two rows. */
    static List<String> of(Species species) {
        return ALL.getOrDefault(species, List.of());
    }

    static String line(Species species) {
        return String.join(" ", of(species));
    }
}
