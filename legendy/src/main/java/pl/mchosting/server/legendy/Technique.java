package pl.mchosting.server.legendy;

/** Timing in server ticks, contact radius in tenths of a block. Keys match the resource pack, not the old roles. */
record Technique(Motion motion, int hits, int beat, int width, int rgb, String name) {
    enum Motion {
        SLAM,
        ROOT,
        FAN,
        ORBIT,
        BOLT,
        DIVE,
        FOAM,
        STORM,
        RAY,
        BREATH,
        RAIN,
        DASH,
        LEAF,
        SHELL,
        LEAP,
        ROLL,
        CUT;

        boolean moves() {
            return switch (this) {
                case SLAM, DIVE, DASH, SHELL, LEAP, ROLL, CUT, LEAF -> true;
                default -> false;
            };
        }
    }

    private static final Technique[] BOOK = new Technique[Roster.NAMES.length];

    static {
        BOOK[0] = new Technique(Motion.SLAM, 1, 11, 30, 0x928788, "Bastion z głazu");
        BOOK[1] = new Technique(Motion.ROOT, 3, 6, 24, 0x61ba41, "Splot korzeni");
        BOOK[2] = new Technique(Motion.FAN, 5, 3, 14, 0x82eaff, "Igły szadzi");
        BOOK[3] = new Technique(Motion.ORBIT, 3, 5, 18, 0xff8435, "Iskrowy taniec");
        BOOK[4] = new Technique(Motion.BOLT, 3, 4, 14, 0x53ddff, "Bełty burzy");
        BOOK[5] = new Technique(Motion.DIVE, 2, 9, 18, 0x8158bd, "Kruczy zmierzch");
        BOOK[6] = new Technique(Motion.FOAM, 4, 4, 18, 0x55eeff, "Perły źródła");
        BOOK[7] = new Technique(Motion.STORM, 4, 5, 27, 0xf2ca75, "Wir mirażu");
        BOOK[8] = new Technique(Motion.RAY, 2, 7, 22, 0xffda4c, "Korona świtu");
        BOOK[9] = new Technique(Motion.SLAM, 2, 10, 29, 0x69caff, "Młot gromu");
        BOOK[10] = new Technique(Motion.DIVE, 1, 13, 32, 0x4098ff, "Szafirowe odrodzenie");
        BOOK[11] = new Technique(Motion.BREATH, 4, 4, 24, 0xff5332, "Oddech cesarza");
        BOOK[12] = new Technique(Motion.RAIN, 5, 4, 22, 0xffaaff, "Spadające gwiazdy");
        BOOK[13] = new Technique(Motion.DASH, 2, 8, 21, 0xa42258, "Rozdarcie otchłani");
        BOOK[14] = new Technique(Motion.ORBIT, 3, 8, 30, 0xffd780, "Orbita czasu");
        BOOK[15] = new Technique(Motion.DASH, 1, 9, 21, 0x9bd143, "Szarża poroża");
        BOOK[16] = new Technique(Motion.BOLT, 4, 3, 12, 0xffc334, "Miodowe żądła");
        BOOK[17] = new Technique(Motion.FOAM, 3, 5, 19, 0xff82ac, "Różane krople");
        BOOK[18] = new Technique(Motion.ROOT, 2, 7, 20, 0x9de665, "Rozkwit paproci");
        BOOK[19] = new Technique(Motion.DIVE, 1, 10, 19, 0xcfab65, "Dębowe szpony");
        BOOK[20] = new Technique(Motion.LEAF, 3, 6, 24, 0x92ed48, "Lisi wir liści");
        BOOK[21] = new Technique(Motion.SHELL, 3, 9, 19, 0x75bc36, "Toczący się pradąb");
        BOOK[22] = new Technique(Motion.LEAP, 3, 7, 16, 0x6fc943, "Skok przez mech");
        BOOK[23] = new Technique(Motion.BREATH, 3, 4, 20, 0x56af74, "Echo bluszczu");
        BOOK[24] = new Technique(Motion.SLAM, 1, 14, 34, 0x8eaf45, "Gniew puszczy");
        BOOK[25] = new Technique(Motion.CUT, 2, 6, 19, 0xe77b35, "Klonowy krzyż");
        BOOK[26] = new Technique(Motion.RAIN, 4, 5, 17, 0xe4ffcc, "Dzwonki konwalii");
        BOOK[27] = new Technique(Motion.ORBIT, 2, 8, 25, 0xb29455, "Dębowa obręcz");
        BOOK[28] = new Technique(Motion.FAN, 3, 4, 14, 0x78bf55, "Strzały kniei");
        BOOK[29] = new Technique(Motion.LEAF, 4, 5, 28, 0x37c779, "Wachlarz paproci");
        BOOK[30] = new Technique(Motion.DASH, 3, 6, 15, 0xffe49b, "Pogoń miraży");
        BOOK[31] = new Technique(Motion.ORBIT, 2, 7, 23, 0xffb031, "Dysk skarabeusza");
        BOOK[32] = new Technique(Motion.STORM, 3, 6, 25, 0xecb34a, "Syk wydm");
        BOOK[33] = new Technique(Motion.FAN, 6, 3, 13, 0x8fb858, "Kolce kaktusa");
        BOOK[34] = new Technique(Motion.DIVE, 2, 8, 17, 0xe5984c, "Sierp pustyni");
        BOOK[35] = new Technique(Motion.LEAP, 2, 9, 20, 0xffc873, "Sus po wydmach");
        BOOK[36] = new Technique(Motion.ROLL, 2, 10, 22, 0xad7545, "Walec piramid");
        BOOK[37] = new Technique(Motion.BOLT, 1, 8, 23, 0xd99031, "Kolec skorpiona");
        BOOK[38] = new Technique(Motion.STORM, 5, 4, 30, 0xf6c26c, "Burza piaskowa");
        BOOK[39] = new Technique(Motion.SLAM, 2, 12, 33, 0xffbe33, "Wstrząs słońca");
        BOOK[40] = new Technique(Motion.CUT, 3, 5, 18, 0x45dbcb, "Cięcia oazy");
        BOOK[41] = new Technique(Motion.RAIN, 3, 7, 26, 0xffdd76, "Złoty deszcz");
        BOOK[42] = new Technique(Motion.RAY, 3, 6, 15, 0xffeab2, "Załamanie mirażu");
        BOOK[43] = new Technique(Motion.BOLT, 3, 5, 16, 0x69c4a0, "Szlak skarabeuszy");
        BOOK[44] = new Technique(Motion.ROOT, 4, 6, 30, 0xeaa853, "Obeliski");
        BOOK[45] = new Technique(Motion.SLAM, 2, 11, 26, 0xcbfaff, "Łapy lodowca");
        BOOK[46] = new Technique(Motion.FAN, 4, 4, 20, 0xe2edff, "Pył zamieci");
        BOOK[47] = new Technique(Motion.DASH, 1, 11, 17, 0x61ddff, "Przebicie kry");
        BOOK[48] = new Technique(Motion.STORM, 4, 4, 22, 0xd5faff, "Biały szkwał");
        BOOK[49] = new Technique(Motion.DIVE, 3, 7, 16, 0xb3c9ff, "Lot po śniegu");
        BOOK[50] = new Technique(Motion.LEAP, 2, 8, 18, 0x9ecfff, "Pazury zamieci");
        BOOK[51] = new Technique(Motion.ROLL, 1, 13, 27, 0x94daff, "Taranujące kły");
        BOOK[52] = new Technique(Motion.CUT, 4, 4, 16, 0x71eafd, "Kosy szronu");
        BOOK[53] = new Technique(Motion.BREATH, 5, 4, 26, 0xbbeeff, "Smoczy mróz");
        BOOK[54] = new Technique(Motion.SLAM, 1, 15, 36, 0xa3c4ff, "Tąpnięcie yeti");
        BOOK[55] = new Technique(Motion.CUT, 2, 7, 24, 0xc9fbff, "Ostrze zamieci");
        BOOK[56] = new Technique(Motion.RAIN, 6, 3, 21, 0xc9eaff, "Śnieżna kaskada");
        BOOK[57] = new Technique(Motion.ROOT, 3, 7, 29, 0x85beff, "Lodowe filary");
        BOOK[58] = new Technique(Motion.RAY, 2, 8, 16, 0x63ffd9, "Pasma zorzy");
        BOOK[59] = new Technique(Motion.SLAM, 2, 13, 32, 0x91deff, "Młot tundry");
        BOOK[60] = new Technique(Motion.FOAM, 5, 3, 16, 0x3defff, "Bańki wydry");
        BOOK[61] = new Technique(Motion.DIVE, 3, 6, 14, 0x38cfce, "Lot nad rafą");
        BOOK[62] = new Technique(Motion.FOAM, 3, 6, 22, 0x64ffe0, "Bąble rafy");
        BOOK[63] = new Technique(Motion.ORBIT, 4, 5, 27, 0xff90db, "Puls meduzy");
        BOOK[64] = new Technique(Motion.DIVE, 2, 10, 16, 0x64d6ff, "Nurkowanie po perły");
        BOOK[65] = new Technique(Motion.LEAF, 3, 5, 21, 0xff7875, "Koralowe ogony");
        BOOK[66] = new Technique(Motion.SHELL, 4, 7, 21, 0x36cdeb, "Odbicie archipelagu");
        BOOK[67] = new Technique(Motion.CUT, 2, 8, 26, 0xfe7147, "Kleszcze głębin");
        BOOK[68] = new Technique(Motion.DIVE, 2, 7, 22, 0x55c0ff, "Ślizg nad falą");
        BOOK[69] = new Technique(Motion.SLAM, 1, 12, 35, 0x459fd9, "Zrzut kotwicy");
        BOOK[70] = new Technique(Motion.CUT, 3, 6, 21, 0x28e5eb, "Ostrze przypływu");
        BOOK[71] = new Technique(Motion.FOAM, 4, 5, 25, 0x6affcb, "Pieśń laguny");
        BOOK[72] = new Technique(Motion.ORBIT, 3, 6, 20, 0xffeeff, "Perłowy krąg");
        BOOK[73] = new Technique(Motion.BOLT, 1, 10, 17, 0x32b0d1, "Harpun otchłani");
        BOOK[74] = new Technique(Motion.BREATH, 3, 7, 32, 0x168cff, "Grzywa fali");
        BOOK[75] = new Technique(Motion.DASH, 2, 7, 20, 0xe09d68, "Podkop borsuka");
        BOOK[76] = new Technique(Motion.RAIN, 3, 5, 18, 0xff484f, "Kropki zarodników");
        BOOK[77] = new Technique(Motion.LEAP, 3, 8, 23, 0xaaca45, "Trujący podskok");
        BOOK[78] = new Technique(Motion.ROOT, 3, 5, 22, 0xfe6351, "Las muchomorów");
        BOOK[79] = new Technique(Motion.DIVE, 1, 12, 24, 0xe3a238, "Czub zarodników");
        BOOK[80] = new Technique(Motion.LEAP, 4, 6, 17, 0xff8870, "Sus muchomorka");
        BOOK[81] = new Technique(Motion.ROLL, 1, 16, 30, 0xd59055, "Ślad borowika");
        BOOK[82] = new Technique(Motion.ROOT, 4, 4, 20, 0xc4c4a1, "Sieć grzybni");
        BOOK[83] = new Technique(Motion.STORM, 5, 5, 24, 0xb87bea, "Chmura zarodników");
        BOOK[84] = new Technique(Motion.SLAM, 2, 9, 31, 0xbb803e, "Grzmot huby");
        BOOK[85] = new Technique(Motion.CUT, 4, 5, 17, 0xdc9abb, "Ostrza zarodników");
        BOOK[86] = new Technique(Motion.RAIN, 5, 5, 23, 0xce58b7, "Grad kapeluszy");
        BOOK[87] = new Technique(Motion.ROOT, 2, 9, 33, 0x9ddd78, "Zacisk grzybni");
        BOOK[88] = new Technique(Motion.FAN, 5, 4, 16, 0xe6ce77, "Rozsiew");
        BOOK[89] = new Technique(Motion.ORBIT, 3, 7, 28, 0xd69141, "Dwór borowików");
        BOOK[90] = new Technique(Motion.DASH, 2, 9, 24, 0xff361f, "Gon piekieł");
        BOOK[91] = new Technique(Motion.BOLT, 5, 3, 14, 0xff941c, "Żądła lawy");
        BOOK[92] = new Technique(Motion.BREATH, 4, 5, 19, 0xff5729, "Język magmy");
        BOOK[93] = new Technique(Motion.LEAP, 2, 7, 25, 0xffad12, "Wrzący rozprysk");
        BOOK[94] = new Technique(Motion.DIVE, 2, 11, 23, 0xe66238, "Skrzydła popiołu");
        BOOK[95] = new Technique(Motion.LEAP, 1, 12, 22, 0xff8032, "Szable żaru");
        BOOK[96] = new Technique(Motion.SHELL, 3, 10, 26, 0xff4d14, "Kaldera w ruchu");
        BOOK[97] = new Technique(Motion.ROOT, 5, 4, 21, 0xdc3721, "Magmowe nici");
        BOOK[98] = new Technique(Motion.BREATH, 6, 3, 29, 0xff9021, "Ogień wiwerny");
        BOOK[99] = new Technique(Motion.STORM, 3, 8, 32, 0xed5022, "Podmuch pieca");
        BOOK[100] = new Technique(Motion.CUT, 3, 7, 23, 0xff8040, "Hak popiołu");
        BOOK[101] = new Technique(Motion.RAIN, 4, 6, 28, 0xff6233, "Meteory magmy");
        BOOK[102] = new Technique(Motion.SLAM, 2, 8, 25, 0xffaf30, "Kuźnia kaldery");
        BOOK[103] = new Technique(Motion.FAN, 3, 5, 19, 0xff6b16, "Płonące groty");
        BOOK[104] = new Technique(Motion.RAY, 1, 12, 30, 0xff3615, "Przetop żużlu");
        BOOK[105] = new Technique(Motion.SLAM, 1, 10, 28, 0x82cb54, "Bambusowy chwyt");
        BOOK[106] = new Technique(Motion.CUT, 5, 3, 14, 0x67e36e, "Sierpy modliszki");
        BOOK[107] = new Technique(Motion.FOAM, 2, 7, 24, 0xff985b, "Strumień koi");
        BOOK[108] = new Technique(Motion.ROOT, 2, 6, 26, 0xffadc5, "Kwiat lotosu");
        BOOK[109] = new Technique(Motion.DIVE, 1, 14, 21, 0x43e6a3, "Jadeitowy dziób");
        BOOK[110] = new Technique(Motion.LEAF, 5, 4, 23, 0x5fffc9, "Ogony jadeitu");
        BOOK[111] = new Technique(Motion.ROLL, 3, 8, 18, 0x8ac453, "Koło łusek");
        BOOK[112] = new Technique(Motion.DASH, 4, 5, 16, 0xddaa44, "Pochód stonogi");
        BOOK[113] = new Technique(Motion.DIVE, 3, 8, 15, 0xce9450, "Lot między pędami");
        BOOK[114] = new Technique(Motion.ROOT, 3, 8, 32, 0x64d981, "Bramy pagody");
        BOOK[115] = new Technique(Motion.CUT, 2, 5, 22, 0x7edd62, "Cięcie bambusa");
        BOOK[116] = new Technique(Motion.ORBIT, 4, 6, 24, 0xff9abb, "Taniec płatków");
        BOOK[117] = new Technique(Motion.BREATH, 2, 8, 27, 0x47e389, "Oddech zielonego smoka");
        BOOK[118] = new Technique(Motion.BOLT, 4, 4, 15, 0x32ec99, "Jadeitowa salwa");
        BOOK[119] = new Technique(Motion.DASH, 3, 7, 19, 0xffb541, "Tygrysie pazury");
        BOOK[120] = new Technique(Motion.LEAP, 2, 10, 20, 0xbb6aff, "Skok pantery");
        BOOK[121] = new Technique(Motion.FAN, 6, 4, 18, 0xf9a6ff, "Widmo motyla");
        BOOK[122] = new Technique(Motion.BREATH, 3, 6, 28, 0x9deaff, "Opalowa fala");
        BOOK[123] = new Technique(Motion.ROOT, 3, 4, 18, 0xb059f4, "Kieł ametystu");
        BOOK[124] = new Technique(Motion.DIVE, 2, 12, 20, 0xc282ff, "Szpony geody");
        BOOK[125] = new Technique(Motion.DASH, 1, 10, 23, 0xc380ff, "Ametystowe rogi");
        BOOK[126] = new Technique(Motion.DASH, 1, 14, 32, 0x9f7fe5, "Taran geody");
        BOOK[127] = new Technique(Motion.BOLT, 6, 3, 12, 0xc496ff, "Drzazgi kryształu");
        BOOK[128] = new Technique(Motion.DIVE, 1, 15, 30, 0xd9cfff, "Upadek gargulca");
        BOOK[129] = new Technique(Motion.SLAM, 1, 16, 38, 0xe8ddff, "Pęknięcie kwarcu");
        BOOK[130] = new Technique(Motion.CUT, 3, 4, 20, 0xc066ed, "Fioletowa krawędź");
        BOOK[131] = new Technique(Motion.RAIN, 4, 7, 25, 0x9877ff, "Grad geody");
        BOOK[132] = new Technique(Motion.SLAM, 2, 7, 21, 0xeeafff, "Młot szlifierza");
        BOOK[133] = new Technique(Motion.RAY, 3, 5, 17, 0x80faff, "Strzał pryzmatu");
        BOOK[134] = new Technique(Motion.ORBIT, 5, 5, 26, 0xbffaff, "Diamentowy pierścień");
        BOOK[135] = new Technique(Motion.BREATH, 3, 5, 30, 0xffdc43, "Ryk piorunów");
        BOOK[136] = new Technique(Motion.BOLT, 5, 4, 13, 0xfff49e, "Migotliwa seria");
        BOOK[137] = new Technique(Motion.RAY, 4, 4, 18, 0x65caff, "Łuk węgorza");
        BOOK[138] = new Technique(Motion.RAIN, 6, 4, 26, 0xb2dfff, "Gradobicie");
        BOOK[139] = new Technique(Motion.DIVE, 2, 6, 21, 0xfff14e, "Pikowanie gromu");
        BOOK[140] = new Technique(Motion.DASH, 2, 6, 25, 0x70dfff, "Galop iskier");
        BOOK[141] = new Technique(Motion.ORBIT, 2, 10, 33, 0xe9c245, "Ogon burzy");
        BOOK[142] = new Technique(Motion.ROOT, 4, 5, 24, 0x77bfff, "Sieć napięcia");
        BOOK[143] = new Technique(Motion.BREATH, 4, 3, 21, 0x84affe, "Echo błyskawic");
        BOOK[144] = new Technique(Motion.RAY, 2, 9, 25, 0xffdd44, "Wyładowanie cewki");
        BOOK[145] = new Technique(Motion.CUT, 5, 4, 18, 0xffec66, "Błysk katany");
        BOOK[146] = new Technique(Motion.STORM, 4, 6, 31, 0x9fbdff, "Oko chmur");
        BOOK[147] = new Technique(Motion.LEAP, 3, 9, 24, 0xbf95ff, "Pięści nawałnicy");
        BOOK[148] = new Technique(Motion.FAN, 4, 5, 17, 0x8aeeff, "Strzały wichru");
        BOOK[149] = new Technique(Motion.SLAM, 2, 9, 30, 0xbc9bff, "Młot tajfunu");
        BOOK[150] = new Technique(Motion.LEAP, 3, 6, 18, 0xb48cff, "Skok przez gwiazdy");
        BOOK[151] = new Technique(Motion.DASH, 2, 10, 17, 0xd8ceff, "Gwiezdne poroże");
        BOOK[152] = new Technique(Motion.BREATH, 5, 5, 33, 0x8d69fa, "Przypływ galaktyki");
        BOOK[153] = new Technique(Motion.STORM, 5, 6, 35, 0x7348bd, "Horyzont zdarzeń");
        BOOK[154] = new Technique(Motion.FAN, 7, 3, 20, 0x668cff, "Konstelacja piór");
        BOOK[155] = new Technique(Motion.RAY, 1, 10, 24, 0xffbcff, "Promień mgławic");
        BOOK[156] = new Technique(Motion.SHELL, 4, 8, 24, 0x875fff, "Tocząca się planeta");
        BOOK[157] = new Technique(Motion.ORBIT, 4, 7, 31, 0xa887ff, "Orbitalna pajęczyna");
        BOOK[158] = new Technique(Motion.DIVE, 1, 16, 34, 0x8650bd, "Cień zaćmienia");
        BOOK[159] = new Technique(Motion.ROOT, 2, 11, 36, 0x6947cb, "Kolumny Kresu");
        BOOK[160] = new Technique(Motion.CUT, 2, 10, 29, 0x8866ef, "Ostrze zaćmienia");
        BOOK[161] = new Technique(Motion.RAIN, 3, 9, 32, 0xffa4ef, "Komety");
        BOOK[162] = new Technique(Motion.ORBIT, 3, 9, 29, 0xb66aff, "Krąg mgławicy");
        BOOK[163] = new Technique(Motion.BOLT, 2, 6, 22, 0x7fcfff, "Bliźniacze kwazary");
        BOOK[164] = new Technique(Motion.STORM, 3, 9, 38, 0x6740bf, "Zapadnięcie osobliwości");
        BOOK[165] = new Technique(Motion.STORM, 4, 5, 32, 0x4ac8f0, "Przypływ wyspy");
        BOOK[166] = new Technique(Motion.RAY, 3, 6, 24, 0x7dffd6, "Promienie zorzy");
        BOOK[167] = new Technique(Motion.RAIN, 5, 4, 28, 0xffb347, "Deszcz lampionów");
        BOOK[168] = new Technique(Motion.FOAM, 4, 5, 26, 0xb6ff5c, "Bulgoczące mikstury");
        BOOK[169] = new Technique(Motion.FAN, 3, 6, 25, 0xb27dff, "Rzut maskami");
        BOOK[170] = new Technique(Motion.DIVE, 1, 14, 36, 0xffe27a, "Upadek z chmur");
        BOOK[171] = new Technique(Motion.ORBIT, 4, 5, 29, 0x8f7bff, "Rozpędzone planety");
        BOOK[172] = new Technique(Motion.BREATH, 3, 7, 30, 0xff7a3d, "Potrójny oddech");
        BOOK[173] = new Technique(Motion.ROOT, 4, 5, 31, 0xff4a1a, "Gejzery lawy");
        BOOK[174] = new Technique(Motion.SLAM, 1, 16, 37, 0x6fb7e8, "Całym ciężarem");
    }

    static Technique of(int hero) {
        return BOOK[hero];
    }

    String description(int tier) {
        String verb = switch (motion) {
            case SLAM -> "Uderzenia z wyskoku";
            case ROLL -> "Przetoczenia";
            case SHELL -> "Odbicia w kierunku celownika";
            case DIVE -> "Pikowania";
            case CUT -> "Cięcia z obrotu";
            case LEAP -> "Skoki";
            case FOAM -> "Pękające bańki";
            case STORM -> "Fale wiru";
            case ORBIT -> "Orbity";
            case RAIN -> "Zrzuty z góry";
            case ROOT -> "Kolce z ziemi";
            case LEAF -> "Wirujące płatki";
            case BREATH -> "Podmuchy";
            case BOLT -> "Pociski";
            case FAN -> "Groty wachlarza";
            case RAY -> "Promienie";
            case DASH -> "Doskok";
        };
        return String.format(
                java.util.Locale.forLanguageTag("pl"),
                "%s ×%d • zasięg %.1f • promień %.1f",
                verb,
                hits,
                range(tier),
                radius(tier));
    }

    double range(int tier) {
        return (motion.moves() ? 16 : 20) * (1 + tier * .025);
    }

    double radius(int tier) {
        return width * .1 * (1 + tier * .03);
    }

    float scale(int tier) {
        return 1 + .025f * tier;
    }

    int sparks(int tier) {
        return 12 + tier;
    }

    int flight() {
        return motion.moves() ? beat : 9;
    }

    int impact(int index) {
        return flight() + index * beat;
    }

    int duration() {
        return impact(hits - 1);
    }

    // Local coordinates along the approach, perpendicular to it, and above it.
    record Offset(double along, double side, double up) {}

    Offset path(int index, double t) {
        double arc = 4 * t * (1 - t);
        double sign = index % 2 == 0 ? 1 : -1;
        double spread = width * .1;
        return switch (motion) {
            case SLAM -> new Offset(t, 0, arc * (index == 0 ? 3.2 : 2.3));
            case LEAP -> new Offset(t, sign * arc * .8, arc * 1.6);
            case DIVE -> new Offset(t * t, sign * arc * 1.4, arc * 2.1);
            case DASH -> new Offset(Math.sqrt(t), sign * arc * .45, .2 * arc);
            case LEAF -> new Offset(t, sign * arc * spread, .65 * arc);
            case SHELL -> new Offset(t, 0, .38 * arc);
            case ROLL -> new Offset(t, 0, .15 * arc);
            case CUT -> new Offset(t, sign * arc * 1.2, .35 * arc);
            case FAN -> new Offset(t, arc * (index - (hits - 1) * .5), arc);
            case FOAM -> new Offset(t, sign * .55 * arc, arc * (1.1 + .35 * index));
            case RAIN -> new Offset(1, sign * (1 - t) * spread, 5 * (1 - t));
            case ROOT -> new Offset(t, sign * arc * .6, -.8 * arc);
            case ORBIT -> new Offset(t, Math.sin(t * 6.28) * spread * arc, (1 - Math.cos(t * 6.28)) * arc);
            case BREATH -> new Offset(t, arc * Math.sin(t * 9 + index), arc * .45);
            case STORM -> new Offset(t, sign * arc * spread, arc * 2);
            case RAY -> new Offset(t, 0, 0);
            case BOLT -> new Offset(t, sign * arc * .18, .45 * arc);
        };
    }

    int damage(int base, int tier, int index) {
        int total = (int) Math.round(base * (1 + .04 * tier));
        return (total * (index + 1) + hits / 2) / hits - (total * index + hits / 2) / hits;
    }
}
