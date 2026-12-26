package app.superflow;

import java.util.*;

/** Certified, low-terminal-density puzzle families. Standard seeds are untouched. */
final class SparseGenerator {
    private static final class Entry {
        final int size, pairs, mode;
        final String routes;
        Entry(int size, int pairs, int mode, String routes) {
            this.size = size; this.pairs = pairs; this.mode = mode; this.routes = routes;
        }
    }
    // Distinct full-cover geometries, certified offline by exact edge/SAT solvers.
    private static final Entry[] POOL = {
        new Entry(8, 4, 3, "13:RDDLLLUULLDDDDRRRRRRDDLLLLLLL;6:RDDDDLLLLLUU;5:LDDR;3:LLLDDDDDDRRRRRR"),
        new Entry(8, 4, 3, "10:RRRRDDDDDLLLULULULDDRDRDLLU;2:RRRRRDDDDDDDLLLL;16:UURDDRDRDRU;19:RRDDDL"),
        new Entry(8, 4, 3, "15:ULLLLLLLDDDDRRRRRDDLLLLLD;40:RRRR;28:LLLUURRRRRDRDDDDDLLLLLL;18:RRRDRDDD"),
        new Entry(8, 4, 3, "3:LDDDR;1:LDRDDDDDRRRRRUUUUU;11:DRDDL;16:DDDDDRRRRRRRUUUUUUULLLDRDDDDLLLU"),
        new Entry(8, 4, 3, "23:LLLLLDDRRRRRDDDLLLLLLL;27:RRRR;7:DLLLLLLDDDDRRRRR;6:LLLLLLDDDDDDRRRRRR"),
        new Entry(8, 4, 3, "34:LLUUUURRRRRRRDDDDDDDL;36:LDLLLDD;14:LLLLLDDRRRRDDLDLLLD;18:RRRRDDDDLDLLL"),
        new Entry(8, 4, 3, "18:URRRRDDD;0:RDDDRRURRDDDLLLLLDDRRRRRRRU;2:RRRRRDDDDDLDLLLLL;8:DDDRRRRU"),
        new Entry(8, 4, 3, "1:RRRRRRDDLLLLLLDDDDRRRRR;31:DLLLL;0:DRRRRRR;16:DDDDDRRRRRRRUULLLLLUURRRR"),
        new Entry(8, 4, 3, "1:LDDDDDDRRRRRR;9:RRRRRDDLLLLDDRRRRRDDLLLLLLL;2:RRRRRDDDDLLLL;21:LLLLDDD"),
        new Entry(8, 4, 3, "11:ULDDDRURDDL;12:RRDDDDDLLLLLU;9:DDDRDRRRUUU;1:LDDDDDDDRRRRRRRUUUUUUULLL"),
        new Entry(8, 4, 3, "28:LLLLDDDDRRRRRR;23:UULLLLLLLDDRRRRRDDLLLLDDRRRRR;38:DLLLL;9:RRRRRDDRDDDD"),
        new Entry(8, 4, 3, "18:DRURDDL;14:DDDDDLLLLLUUUU;0:DRURDRURDRDDDDLLLU;5:RRDDDDDDDLLLLLLLUUUUU"),
        new Entry(8, 4, 3, "1:RDDDRDR;9:DDDDDRRRRRUUU;14:DLDDDLLLU;0:DDDDDDDRRRRRRRUUUUUUULLDLULDDRD"),
        new Entry(8, 4, 3, "20:DDL;2:DDLDDDDRRRRRUUUUULL;11:DDLDDRRRUUU;3:RRRRDDDDDDDLLLLLLLUUUUUUURD"),
        new Entry(8, 4, 3, "2:DD;9:DDDDDRRRRRUUUUULLDDDL;21:DDDLLLU;1:LDDDDDDDRRRRRRRUUUUUUULLLLDDDL"),
        new Entry(8, 4, 3, "2:DD;1:LDRDDDDDRRRRRUUUUULLDDDL;21:DDDLLLUU;16:DDDDDRRRRRRRUUUUUUULLLLDDD"),
        new Entry(8, 4, 3, "16:DDDDDRRRRRRRUUUUUUULLLLLLLDRRD;12:RRDDDDDLLLLLUUUU;21:DDDLLLUUR;11:DRDDL"),
        new Entry(8, 4, 3, "2:DDRD;9:DDDDDRRRRRUUUUULLDDDL;21:DDDLLLUU;1:LDDDDDDDRRRRRRRUUUUUUULLLLD"),
        new Entry(8, 4, 3, "0:RRDDRD;11:URRRRDDDDDDDLLLLLLLUUUU;21:DDDLLLUU;9:LDRDDDDRRRRRUUUUULLDDDL"),
        new Entry(8, 4, 3, "1:RDD;9:DDDDDRRRRRUUUUULLDDDL;21:DDDLLLUU;0:DDDDDDDRRRRRRRUUUUUUULLLLDDD"),
        new Entry(8, 4, 4, "2:DD;1:DDDDDDRRRRRUUUUULL;21:DDDLLLUURD;0:DDDDDDDRRRRRRRUUUUUUULLLLDDRDD"),
        new Entry(8, 4, 4, "13:LLLLDDRRRRDDLLLLLDDRRRRRRRUUUUU;14:DLLLL;30:DDDLLLLL;15:ULLLLLLLDDDDRRRR"),
        new Entry(8, 4, 4, "24:DDDRRRRRR;0:RRRRRRRDDDDLLLLL;17:RRRR;16:URRRRRRDDLLLLLDDRRRRRRDDLLLLLLL"),
        new Entry(8, 4, 4, "22:LLLLDDRRRRRDDD;7:DDDLLLL;14:ULLLLLLDDDDDDDRRRRRRUULLLL;13:LLLLDDDDDRRRR"),
        new Entry(8, 4, 4, "2:DDDR;1:LDRDDDDDRRRRRUUUUU;12:RDDDDLLL;16:DDDDDRRRRRRRUUUUUUULLLLDDRDDLL"),
        new Entry(8, 4, 4, "18:RRURRDDDDLLLLLLDDRRRRRRR;2:LLDDDDRRRRRUU;10:RURRRRDDDDDDLLLLLL;9:DDRRR"),
        new Entry(8, 4, 4, "12:LLLDDDDDRRRRR;3:LLLDDDDDDDRRRRRRRUULLLLLUURRRRUUL;18:RRR;4:RRRDDDDLLLL"),
        new Entry(8, 4, 4, "4:RRRDDLLLLLUULLDDDDRRRRRRDDLLLLLLD;40:RRRRR;3:DRRR;9:DDRRRRRRDDDDLLLLLL"),
        new Entry(8, 4, 4, "24:UUURRRRRRRDDDDDDDLLUUUUULLLD;35:DDLL;27:RDDDDLLLLUURRU;32:RUUURRRRRDDDDD"),
        new Entry(8, 4, 4, "5:RRDDDDDDDLLLLLLLUUUUUUURRRDDDDR;10:LDDDDDRRRRRUUUUU;13:DDDDLLLUUU;4:DDD"),
        new Entry(8, 4, 4, "3:LDD;0:RDDDDDDRRRRRUUUUU;8:DDDDDDRRRRRRRUUUUUUULLLDRDDDDLLLUUR;11:DRDDL"),
        new Entry(8, 4, 4, "2:DDD;17:DDDDRRRRRUUUUULLDD;21:DDDLLLU;9:ULDDDDDDDRRRRRRRUUUUUUULLLLDDDDR"),
        new Entry(8, 4, 4, "0:DRURDDL;12:RRDDDDDLLLLLUUU;21:DDDLLLUUR;16:DDDDDRRRRRRRUUUUUUULLLLDDRDDL"),
        new Entry(8, 4, 4, "1:LDDDDDDDRRRRRRRUUUUUUULLLLLDRDDLU;9:DDDDDRRRRRUUUUU;13:DDDDLLLU;12:DDDL"),
        new Entry(8, 4, 4, "29:DDLLLLLDD;14:LLLDL;27:LLUURURRRRRDDDDDDDLLLLL;1:LDDDDRRRRUURRDDDDLLLLLD"),
        new Entry(8, 4, 4, "2:DDDR;35:RUUURRDDDDDLLLLLU;17:DDRDRRRUUU;9:ULDDDDDDDRRRRRRRUUUUUUULLLLDD"),
        new Entry(8, 4, 4, "8:RRRRRR;25:RRRRRRDDDDLLLLLLLU;40:RRRRR;0:RRRRRRRDDLLLLLLLDDRRRRRRDDLLLLL"),
        new Entry(8, 4, 4, "21:LLLDDRRRRR;15:ULLLLLLLDDDDDDRRRRRR;23:LULLLLLDDDDRRRRRRDDLLLLLLL;27:RRRR"),
        new Entry(8, 4, 4, "1:RDDDRURDDL;11:URRRDDDDDDLLLLLU;9:DDDRDRRRUUUUL;0:DDDDDDDRRRRRRRUUUUUUU"),
        new Entry(8, 4, 4, "47:LLLLUURRRUULLLLLDDDDD;21:LLLDDDDRRRR;15:ULLLLLLLDDDDDDDRRRRRRRU;23:DDLLL"),
        new Entry(8, 4, 4, "3:RRRRDDDDDDDLLLLLLLUUUUUUURRDRDD;12:RRDDDDDLLLLL;9:DDDDRRRRUUUL;18:DDRRU"),
        new Entry(8, 4, 4, "0:DRURDDDR;17:DDDDRRRRRUUUUULLDDDL;21:DDDLLLU;16:DDDDDRRRRRRRUUUUUUULLLLDD"),
        new Entry(8, 4, 4, "9:LURRDDDR;12:RRDDDDDLLLLLULUUUR;21:DDDLLLULU;35:RUULUURRRRDDDDDDDLLLLLLLU"),
        new Entry(8, 4, 4, "16:DRRRDR;10:RRRDRDDDDLLLLLU;7:DDDDDDDLLLLLLLUUURRDRRRUULULLLU;8:URRRRRRD"),
        new Entry(8, 4, 4, "20:DDL;12:RRDDDDDLLLLLUUUUR;9:URDRDDLDDRRRUUU;0:DDDDDDDRRRRRRRUUUUUUULLLL"),
        new Entry(8, 4, 4, "16:DRRRR;1:RDRRRRDDDDDLLLL;45:LLLLD;0:DRDRRRRDDLLLLLDDDRRRRRRRUUUUUUULLLL"),
        new Entry(8, 4, 4, "0:RRRDDRDDLLD;14:DDDDDLLLLLUUUU;4:DRDDDDLL;5:RRDDDDDDDLLLLLLLUUUUUURRDDR"),
        new Entry(8, 4, 4, "2:LLDRRDDRDR;14:DDDDDLLLLLUUUU;12:RDDDDLLLU;16:DDDDDRRRRRRRUUUUUUULLLLDDRD"),
        new Entry(8, 4, 4, "14:LLLLLDDDDRRRRD;27:RRRRDDDDL;54:UULLLLUURRRRRUULLLLLLLDDDDDDDRRRRR;49:RRR"),
        new Entry(8, 4, 4, "8:URRRRRRRDDDDDDDLLLLUUULLDDDL;42:DD;9:RRRRRDDDDDLLUUULLL;45:UUULLLLLDDDD"),
        new Entry(8, 4, 4, "42:RRRUULLLLLDDDDR;7:LLLLLLLDDRRRRRRDDDDLLLLL;36:LLLD;9:RRRRRRDDDDDDLLLLL"),
        new Entry(8, 4, 4, "42:UUURRRDRRUUULLLLLLLDDDDDDDRRRR;27:RDRRRDDD;35:DRRRD;22:ULLLLLDDDDDRRRRDR"),
        new Entry(8, 4, 4, "9:URDD;17:DDDDRRRRRUUUUULLDDD;21:DDDLLLUU;0:DDDDDDDRRRRRRRUUUUUUULLLLDDDD"),
        new Entry(8, 4, 4, "2:DDRDLDDRRRUUU;1:DDDDDDRRRRRUUUUULLD;0:DDDDDDDRRRRRRRUUUUUUULLLLD;28:DL"),
        new Entry(8, 4, 4, "41:RURRUULLLLUURRRRRRRDDDDDDDLL;21:DDDLLDLLLUUR;24:RRR;9:RRRRRDDDDDLLDLLLL"),
        new Entry(8, 4, 4, "35:RRRDDDR;14:LLLLLDDDDDRRR;18:RRRRRUULLLLLLLDDDDDDDRRRRRU;45:LLLUURRRRRDDD"),
        new Entry(8, 5, 3, "7:DDDDD;9:DDDDDRRRRRUUU;4:LDLDDDDRRRUULD;5:RDDLULDLDD;2:LLDDDDDDDRRRRRRRU"),
        new Entry(8, 5, 3, "45:DLDRRR;51:LLUUUUURRRRRDDDDD;21:LLLDDDRRUR;29:LLD;55:UUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "4:DD;5:DDRDDDDLLLLLUUUUUR;18:DDDRRRUU;28:DL;14:URDDDDDDDLLLLLLLUUUUUUURRRDDD"),
        new Entry(8, 5, 3, "22:ULLLLLDDDDDRRRDR;53:RUUURUUULLLLLLLDDDDDDDRRR;18:DDDRRRU;28:RULLDDR;39:DDDL"),
        new Entry(8, 5, 3, "46:LDRRDLL;30:UULLLLLDDDDD;29:ULLLDDDDR;28:LDDRURR;47:UUUUULLLLLLLDDDDDDDRRRRU"),
        new Entry(8, 5, 3, "12:RRDRUULLLLDDRD;9:DDDDDRRRRRUUU;27:LDDRRR;21:DDLL;18:UULLDDDDDDDRRRRRRRUUUU"),
        new Entry(8, 5, 3, "37:RDRUUUUULLLLLLLDDDDDDDRRRRR;28:DDDLLLUUUUURRRRRDD;29:ULLLDDD;27:DD;45:DRDRU"),
        new Entry(8, 5, 3, "45:DL;30:UULLLLLDDDDDRRURU;42:UUURRRDDRDD;28:LD;39:UUUULLLLLLLDDDDDDDRRRRRRRUU"),
        new Entry(8, 5, 3, "50:LUUUUURRRRRDDDDDLDRRU;37:DLDLDR;29:ULLLDDDR;27:DRU;47:UUUUULLLLLLLDDDDDDDRR"),
        new Entry(8, 5, 3, "37:DDLDRRR;51:LLUUUUURRRRRDDDDDR;29:ULLLDDDRRU;28:LD;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "38:DLDRRDLLLU;47:UULUULLLLLDDDDDR;37:UULLLDDD;28:LDDRU;23:UULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 3, "45:DLDR;46:ULURUULLLLLDDDDDRR;19:LDDDRRU;21:LDLD;59:LLLUUUUUUURRRRRRRDDDDDDLDR"),
        new Entry(8, 5, 3, "20:RDDDLLLDLDLUU;25:UURRRRRDDDDDLLL;18:RDLDLD;28:DL;32:UUUURRRRRRRDDDDDDDLLLLL"),
        new Entry(8, 5, 3, "28:DL;14:LLLLLDDDDDRDRRRRRUUUUU;18:RDLDDRDRRRUUUU;20:RDDDL;15:ULLLLLLLDDDDDDDR"),
        new Entry(8, 5, 3, "51:LLUUUUURRRRRDDDDLDLDRRR;47:DL;21:LLLDDDRRU;35:URRD;39:UUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "47:DDLUULDLDR;30:UULLLLLDDDDDRR;26:URRRDD;28:LDRDLLU;38:RUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "46:LDLDRRURD;30:UULLLLLDDDDDRR;42:UUURRRDDRRD;28:LDDRU;31:UUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "46:LDRRDLLLU;30:UULLLLLDDDDDR;21:LLLDDD;36:DLUURRDRRD;31:UUULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 3, "56:UUUUUUURRRRRRRDDDDDDDLLLLL;45:DLL;28:LDDR;34:UURRRDDL;54:UUUUULLLLLDDDDRDLD"),
        new Entry(8, 5, 3, "45:DL;51:LLUUUUURRRRRDDLDRDDDR;21:LLLDDD;28:LDDRU;55:UUUUUULLLLLLLDDDDDDDRRRRR"),
        new Entry(8, 5, 3, "36:DDDRRR;45:DRRUUULUULLLLLDDDDDRR;43:LUUURRRDDRD;28:LD;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "52:DRRR;30:UULLLLLDDDDDRRD;36:DLLUUURRRDDR;28:LD;46:LDRRUUUUUULLLLLLLDDDDDDDRR"),
        new Entry(8, 5, 3, "36:DRDLDR;43:DLLUUUUURRRRRDDDDRDDLU;37:UULLLDDD;28:LD;39:UUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "45:DLDR;14:LLLLLDDDDDRR;36:DLLUUURRRRDDDD;35:URRD;59:LLLUUUUUUURRRRRRRDDDDDDDL"),
        new Entry(8, 5, 3, "45:DLDRRR;39:ULUULLLLLDDDDD;21:LLLDDDDR;36:DLUURRDRDRDL;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "45:DLDR;28:LDDDLLUUUUURRRRRDDDD;29:ULLLDDD;37:LD;54:DRUUUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "52:DR;30:UULLLLLDDDDDRR;45:DRDRUULURUUUULLLLLLLDDDDDDDRRR;28:LD;36:DLLUUURRRDD"),
        new Entry(8, 5, 3, "52:RURRDLDR;39:ULUULLLLLDDDDDRR;21:LLLDDDRRU;35:URRDR;23:UULLLLLLLDDDDDDDRRRRR"),
        new Entry(8, 5, 3, "45:DLDRRRU;47:UULUULLLLLDDDDDRR;42:UUURRRDDRDD;28:LDDRU;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "45:DRRDLLL;30:UULLLLLDDDDDR;21:LLLDDDRRUL;27:RRDRD;47:UUUUULLLLLLLDDDDDDDRRRUR"),
        new Entry(8, 5, 3, "45:DLDRRURD;36:RRD;21:LLLDDDRR;35:URRRUULLLLLDDDDDRR;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "22:ULLLLLDDDDDRRRDR;23:UULLLLLLLDDDDDDDRRR;28:RULLLDDDRRRURDDL;27:DR;30:RDDDDL"),
        new Entry(8, 5, 3, "45:DLDRRRU;30:UULLLLLDDDDDRR;21:LLLDDDRRU;35:URRDRDD;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "22:ULLLLLDDDDDRRR;53:RUUURUUULLLLLLLDDDDDDDRRRRR;28:RULLLDDDR;27:DRDRU;39:DDDL"),
        new Entry(8, 5, 3, "46:LDLDRRURD;31:LUULLLLLDDDDDRR;26:URRRDDRRD;28:LDRDLLU;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "28:DDRDLDR;30:UULLLLLDDDDDRR;42:UUURRRDDRD;27:DD;54:DRUUUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "37:DDLDRRRUUUUUUULLLLLLLDDDDDDDRRR;22:ULLLLLDDDDDRRURU;30:LULLLDDD;28:LD;38:DD"),
        new Entry(8, 5, 3, "60:RRURD;30:UULLLLLDDDDDRRRRUR;21:LLLDDDRRU;35:URRDRRD;31:UUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "45:DLDRRRUL;14:LLLLLDDDDDRR;30:ULLLLDDDRRU;35:URRDRDR;39:UUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "37:DDLDR;49:UUUUURRRRRDDDDRDDLU;29:ULLLDDDDR;28:LDDRU;39:UUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "1:LDDDDDDDRRRRRRRUUUUUUULLL;3:LDRRRRD;19:LDDDRRRU;27:RDL;9:DDDDDRRRRRUUULUL"),
        new Entry(8, 5, 3, "45:DLDR;30:UULLLLLDDDDDRRU;47:DDLUUURUUUULLLLLLLDDDDDDDRRR;28:LD;42:UUURRRDDLD"),
        new Entry(8, 5, 3, "52:DRRR;30:UULLLLLDDDDDRRURU;21:LLLDDD;35:URRDRRUUUULLLLLLLDDDDDDDRRR;46:LDRRU"),
        new Entry(8, 5, 3, "37:DDLDRRRUU;22:ULLLLLDDDDDRR;21:LLLDDDRRU;30:LLLD;54:UURUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "52:DR;45:DRDRUULUUUULLLLLDDDDDRR;21:LLLDDDRRUL;27:RRD;39:UUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "36:DDDRRR;46:ULURUULLLLLDDDDDRR;21:LLLDDD;28:LDD;45:DRRUUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "45:DLDR;51:LLUUUUURRRRRDDRDDD;21:LLLDDDRRU;35:URRDRDDDR;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "38:DLDLDRRRUL;30:UULLLLLDDDDDRR;29:ULLLDDD;28:LDDRUR;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "45:DLDR;49:UUUUURRRRRDDDDDDRU;37:UULLLDDDDR;28:LDDRU;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "47:DDLU;36:DLDLLUUUUURRRRRDDRD;42:UUURRRDDRDLDLDR;28:LD;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "45:DLDRR;51:LLUUUUURRRRRDDDDD;37:UULLLDDD;28:LDDRU;59:LLLUUUUUUURRRRRRRDDDDDDD"),
        new Entry(8, 5, 3, "45:DLDRRR;36:DLDLLUUUUURRRRRDDDDD;26:URRRDD;28:LDLD;55:UUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 3, "36:DLLUUURRRDDRDLDL;30:UULLLLLDDDDDRR;47:DL;28:LD;39:UUUULLLLLLLDDDDDDDRRRRRRR"),
        new Entry(8, 5, 4, "45:DLDRRR;51:LLUUUUURRRRRDDDDD;36:DLLUUURRRDD;28:LD;55:UUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "46:LDRRDLLLU;30:UULLLLLDDDDDR;29:ULLLDDD;28:LDDRURR;47:UUUUULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 4, "45:DLDRRRUL;28:RRUULLLLLDDDDDRR;21:LLLDDD;27:DDRURR;46:RUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DRRDLLLU;30:UULLLLLDDDDDRR;21:LLLDDDRRU;35:URRDRD;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "38:DLDRRDLLLU;47:UULUULLLLLDDDDDR;21:LLLDDD;36:DLUURRD;23:UULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 4, "35:URDD;30:UULLLLLDDDDDR;19:LDDDRDRDRRRULLUR;20:RDDR;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "61:LURURRDLDR;39:ULUULLLLLDDDDDRR;38:LUULLLDDD;28:LDDRU;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "37:DDLDRRRUU;22:ULLLLLDDDDDRR;30:LULLLDDD;28:LDDRU;54:UURUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "52:DRRR;30:UULLLLLDDDDDR;21:LLLDDDRRUL;27:RRDRDRDLLU;39:UUUULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 4, "53:LDRRR;27:DDDLLUUUUURRRRRDDDDL;37:UULLLDDD;28:DD;54:RUUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "52:DRRRUL;50:LUUUUURRRRRDDDRDLLD;29:ULLLDDD;28:LDDRUR;31:UUULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 4, "45:DLDR;47:UULUULLLLLDDDDDRR;36:DLLUUURRRDDRDDRDL;28:LD;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "52:DRRRUL;30:UULLLLLDDDDDRR;36:DLLUUURRRDDR;28:LD;53:URRUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "46:LDRRDLL;30:UULLLLLDDDDDRRURU;21:LLLDDD;35:URRDR;47:UUUUULLLLLLLDDDDDDDRRRRU"),
        new Entry(8, 5, 4, "46:LDLDRRRUL;29:RUULLLLLDDDDDRR;21:LLLDDD;28:LDDRURR;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DLDR;37:RD;21:LLLDDDRRU;35:URRRUULLLLLDDDDDRR;54:DRUUUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "46:LDLDR;38:LURUULLLLLDDDDDRR;21:LLLDDDRRU;28:LD;59:LLLUUUUUUURRRRRRRDDDDDDLDR"),
        new Entry(8, 5, 4, "45:DLDR;46:UUUULLLLLDDDDDRR;21:LLLDDD;36:DLUURRD;59:LLLUUUUUUURRRRRRRDDDDDDLDR"),
        new Entry(8, 5, 4, "36:DLDRDRRRULLUR;30:UULLLLLDDDDDR;38:LUULLLDDD;28:LD;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DLDRRRUL;30:UULLLLLDDDDDRR;29:ULLLDDD;28:LDDRURRD;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "51:LLUUUUURRRRRDDDDLDLDR;47:DLDR;36:DLLUUURRRDD;28:LD;39:UUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DRRDLLLU;30:UULLLLLDDDDDR;21:LLLDDD;36:DLUURRDRD;47:UUUUULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 4, "45:DLDRRU;30:UULLLLLDDDDDRR;36:DLLUUURRRDDRD;28:LD;59:LLLUUUUUUURRRRRRRDDDDDDD"),
        new Entry(8, 5, 4, "46:LDLDRRURD;31:LUULLLLLDDDDDRR;36:DLLUUURRRDDRRD;28:LD;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "46:LDRRDLLLU;47:ULUUULLLLLDDDDD;29:ULLLDDDD;28:LDDRUR;31:UUULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 4, "37:DDLDRRRUUUUUUULLLLLLLDDDDDDDRRR;22:ULLLLLDDDDDRR;30:LULLLDDDRRU;28:LD;38:DD"),
        new Entry(8, 5, 4, "45:DLDRR;37:RDDRD;21:LLLDDDRRU;35:URRRUULLLLLDDDDDRR;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DLDRRRUL;47:LULURUULLLLLDDDDDRR;21:LLLDDDRRU;28:LD;39:UUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DLDRRR;39:ULUULLLLLDDDDDRR;36:DLLUUURRRDDRDRDL;28:LD;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DLDRRR;46:ULURUULLLLLDDDDDRR;21:LLLDDDRRU;28:LD;54:RUUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DLDR;30:UULLLLLDDDDDRR;36:DLLUUURRRDDRDDDR;28:LD;55:UUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "46:LDRRDLLLU;47:UULUULLLLLDDDDDR;38:LUULLLDDD;28:LDDRU;23:UULLLLLLLDDDDDDDRRRU"),
        new Entry(8, 5, 4, "47:DDLUULDLDR;30:UULLLLLDDDDDRR;36:DLLUUURRRDD;28:LD;38:RUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "38:DLDLDR;51:LLUUUUURRRRRDDRDDDLDR;36:DLLUUURRRDD;28:LD;23:UULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "46:LDDLU;38:UUULLLLLDDDDDRR;36:DLLUUURRRDD;28:LD;54:DRUUUUUUULLLLLLLDDDDDDDRRR"),
        new Entry(8, 5, 4, "45:DLDR;51:LLUUUUURRRRRDDDDDDRU;36:DLLUUURRRDD;28:LD;47:UUUUULLLLLLLDDDDDDDRRR"),
        new Entry(9, 5, 4, "2:DD;1:DDDDDDRRRRRUUUUULL;23:DDDLLLUUR;0:DDDDDDDRRRRRRRUUUUUUULLLLDDRDDL;72:RRRRRRRRUUUUUUUU"),
        new Entry(9, 5, 4, "3:DD;2:DDDDDDRRRRRUUUUULL;24:DDDLLLUUR;1:DDDDDDDRRRRRRRUUUUUUULLLLDDRDDL;80:LLLLLLLLUUUUUUUU"),
        new Entry(9, 5, 4, "11:DD;10:DDDDDDRRRRRUUUUULL;32:DDDLLLUUR;9:DDDDDDDRRRRRRRUUUUUUULLLLDDRDDL;0:RRRRRRRRDDDDDDDD"),
        new Entry(9, 5, 4, "20:UUL;13:RRDDDDDLLLLLUUUUU;23:DDDLLLUUR;0:DDDDDDDRRRRRRRUUUUUUULLLLDDRDDL;72:RRRRRRRRUUUUUUUU"),
        new Entry(9, 5, 4, "2:DD;13:RRDDDDDLLLLLUUUUUUL;23:DDDLLLUUR;39:RUULUURRRRDDDDDDDLLLLLLLUUUUUU;72:RRRRRRRRUUUUUUUU"),
        new Entry(9, 5, 4, "2:DD;13:RRDDDDDLLLLLUUUUU;23:DDDLLLUUR;39:RUULUURRRRDDDDDDDLLLLLLLUUUUUUUR;72:RRRRRRRRUUUUUUUU"),
        new Entry(9, 5, 4, "2:DD;1:DDDDDDRRRRRUUUUULL;23:DDDLLLUUR;0:DDDDDDDRRRRRRRUUUUUU;72:RRRRRRRRUUUUUUUULLLLLDDRDDL"),
        new Entry(9, 5, 4, "21:UUL;14:RRDDDDDLLLLLUUUUU;24:DDDLLLUUR;1:DDDDDDDRRRRRRRUUUUUUULLLLDDRDDL;80:LLLLLLLLUUUUUUUU"),
        new Entry(9, 5, 4, "3:DD;2:DDDDDDRRRRRUUUUULL;24:DDDLLLUUR;40:RUULUURRRRDDDDDDDLLLLLLLUUUUUU;80:LLLLLLLLUUUUUUUUR"),
        new Entry(9, 5, 4, "3:DD;2:DDDDDDRRRRRUUUUULL;24:DDDLLLUUR;1:DDDDDDDRRRRRR;0:DDDDDDDDRRRRRRRRUUUUUUUULLLLDDRDDL"),
        new Entry(9, 5, 4, "29:UUULL;10:DDDDDDRRRRRUUUUULL;32:DDDLLLUUR;9:DDDDDDDRRRRRRRUUUUUUULLLLDDRDDL;80:UUUUUUUULLLLL"),
        new Entry(9, 5, 4, "11:DD;22:RRDDDDDLLLLLUUUUUUL;32:DDDLLLUUR;48:RUULUURRRRDDDDDDDLLLLLLLUUUUUU;0:RRRRRRRRDDDDDDDD"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;27:DDDLLLUURD;99:LLLLLLLLLUUUUUUUUURRDDDDDDDRRRRRRRUUUUUUULLLLDDRDD;89:LLLLLLLLUUUUUUU"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;27:DDDLLLUUR;45:RUULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRRRR;89:LLLLLLLLUUUUUUU"),
        new Entry(10, 5, 4, "4:DD;16:RRDDDDDLLLLLUUUUUULLLDDDDDDDDDRRRRRRRRR;27:DDDLLLUURD;46:UULUURRRRDDDDDDDLLLLLLLUUUUUU;89:LLLLLLLLUUUUUUU"),
        new Entry(10, 5, 4, "24:UULLLLDDDDDDDDDRRRRRRRRR;13:DDDDDRRRRRUUUUULL;45:ULDDRRRUUU;46:UULUURRRRDDDDDDDLLLLLLLUUUUUU;11:DDDDDDDRRRRRRRR"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;27:DDDLLLUUR;45:RUULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRRRRU;11:DDDDDDDRRRRRRR"),
        new Entry(10, 5, 4, "24:UUL;16:RRDDDDDLLLLLUUUUU;27:DDDLLLUUR;45:RUULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRRRRU;11:DDDDDDDRRRRRRR"),
        new Entry(10, 5, 4, "24:UU;16:RRDDDDDLLLLLUUUUUULLLDDDDDDDDDRRRRRRRR;27:DDDLLLUURD;46:UULUURRRRDDDDDDDLLLLLLLUUUUUUL;21:DDDDDDRRRRRRRRD"),
        new Entry(10, 5, 4, "24:UULLLLDDDDDDDDDRRRRRRRRR;16:RRDDDDDLLLLLUUUUU;45:ULDDRRRUUU;46:UULUURRRRDDDDDDDLLLLLLLUUUUUUL;89:LLLLLLLLUUUUUU"),
        new Entry(10, 5, 4, "24:UULLLLDDDDDDDDDRRRRRRRRRU;16:RRDDDDDLLLLLUUUU;45:ULDDRRRUUU;46:UULUURRRRDDDDDDDLLLLLLLUUUUUUR;11:DDDDDDDRRRRRRR"),
        new Entry(10, 5, 4, "3:RDD;13:DDDDDRRRRRUUUUULL;27:DDDLLLUURD;46:UULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRRRR;89:LLLLLLLLUUUUUUU"),
        new Entry(10, 5, 4, "24:UULLLLDDDDDDDDDRRRRRRRRRU;16:RRDDDDDLLLLLUUUUU;45:ULDDRRRUUU;46:UULUURRRRDDDDDDDLLLLLLLUUUUUU;11:DDDDDDDRRRRRRR"),
        new Entry(10, 5, 4, "4:DD;16:RRDDDDDLLLLLUUUUUULLLDDDDDDDDDRRRRRRRRR;27:DDDLLLUURD;11:RDDDDDDRRRRRRRUUUUUUULLLLDDRDD;89:LLLLLLLLUUUUUU"),
        new Entry(10, 5, 4, "3:RDD;16:RRDDDDDLLLLLUUUUU;35:LDDRRRUUU;45:RUULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRR;11:DDDDDDDRRRRRRRRDL"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;27:DDDLLLUUR;45:RUULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRRR;99:ULLLLLLLLUUUUUUU"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;27:DDDLLLUURD;89:DLLLLLLLLLUUUUUUUUURRDDDDDDDRRRRRRRUUUUUUULLLLDDRDD;11:DDDDDDDRRRRRRR"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;27:DDDLLLUURD;97:LLLLLLLUUUUUUUUURRDDDDDDDRRRRRRRUUUUUUULLLLDDRDD;11:DDDDDDDRRRRRRRRDL"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;45:ULDDRRRUUU;97:LLLLLLLUUUUUUUUURRDDDDDDDRRRRRRRUUUUUUULLLLDDRDD;11:DDDDDDDRRRRRRRDRU"),
        new Entry(10, 5, 4, "4:DD;3:DDDDDDRRRRRUUUUULL;35:LDDRRRUUU;45:RUULUURRRRDDDDDDDLLLLLLLUUUUUUULLDDDDDDDDDRRRRRRR;11:DDDDDDDRRRRRRRRDL"),
    };

    static boolean supportsMax(int n,int pairs){return MaxGenerator.supports(n,pairs);}
    static Generator generateAdvanced(int n,int pairs,long seed){return MaxGenerator.generate(n,pairs,seed);}

    static boolean supports(int size, int pairs, int mode) {
        if (size < 8 || size > 10 || pairs < 3 || pairs > 5 || mode < 3 || mode > 4) return false;
        int count = 0;
        for (Entry e : POOL) if (e.size == size && e.pairs == pairs && e.mode == mode) count++;
        return count >= 3;
    }

    static Generator generate(int size, int pairs, int mode, long seed) {
        if (!supports(size, pairs, mode)) throw new IllegalArgumentException("Unsupported sparse configuration");
        List<Entry> pool = new ArrayList<>();
        for (Entry e : POOL) if (e.size == size && e.pairs == pairs && e.mode == mode) pool.add(e);
        // Seed zero reproduces the first certified board exactly, useful for challenge sharing.
        if (seed == 0) return build(size, pairs, seed, decode(size, pool.get(0).routes));
        long mixed = seed;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58476d1ce4e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d049bb133111ebL;
        Random choice = new Random(mixed ^ (mixed >>> 31));
        Entry entry = pool.get(choice.nextInt(pool.size()));
        List<List<Integer>> base = decode(size, entry.routes);
        // Rotations, mirrors and relabeling preserve the mathematical full-cover
        // uniqueness. The scoring gate uses actual geometry after any transformation.
        List<List<Integer>> transformed = transform(size, base, choice);
        Puzzle sample = new Puzzle(size, pairs, transformed);
        // Master's structural and residual gate is invariant under D4/relabel.
        // Expert's number of individual probe decisions can depend on order.
        if (mode == PlayRequest.MASTER || SparseDifficulty.assess(size, sample.terminal).grade(0, pairs) == mode)
            base = transformed;
        return build(size, pairs, seed, vary(size, pairs, mode, base, choice));
    }

    static Generator build(int size, int pairs, long seed, List<List<Integer>> paths) {
        Generator g = new Generator(size, pairs, seed);
        g.paths.clear();
        g.paths.addAll(paths);
        Puzzle validated = new Puzzle(size, pairs, g.paths);
        System.arraycopy(validated.terminal, 0, g.terminal, 0, g.terminal.length);
        return g;
    }

    static List<List<Integer>> transform(int size, List<List<Integer>> base, Random choice) {
        int symmetry = choice.nextInt(8);
        List<List<Integer>> paths = new ArrayList<>();
        for (List<Integer> route : base) {
            List<Integer> path = new ArrayList<>();
            for (int cell : route) {
                int row = cell / size, col = cell % size;
                if ((symmetry & 4) != 0) col = size - 1 - col;
                for (int i = 0; i < (symmetry & 3); i++) {
                    int old = row; row = col; col = size - 1 - old;
                }
                path.add(row * size + col);
            }
            if (choice.nextBoolean()) Collections.reverse(path);
            paths.add(path);
        }
        Collections.shuffle(paths, choice);
        return paths;
    }

    private static List<List<Integer>> vary(int n, int pairs, int mode, List<List<Integer>> base, Random random) {
        String original = geometry(n, base);
        int budget = 6000;
        for (int attempt = 0; attempt < 3 && budget > 0; attempt++) {
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            List<List<Integer>> paths = new ArrayList<>();
            for (List<Integer> path : base) paths.add(new ArrayList<>(path));
            int steps = 1 + random.nextInt(4);
            for (int i = 0; i < steps; i++) mutate(n, paths, random);
            if (geometry(n, paths).equals(original)) continue;
            Puzzle candidate = new Puzzle(n, pairs, paths);
            int sum = 0;
            for (List<Integer> route : paths) sum += distance(n, route.get(0), route.get(route.size()-1));
            if (100*(n*n-pairs-sum) < (mode==4?55:40)*(n*n-pairs)
                    || blankRectangle(n,candidate.terminal)*100 < (mode==4?25:15)*n*n) continue;
            SparseSolver solver = new SparseSolver(n, pairs, Math.min(2000, budget));
            boolean unique = solver.unique(candidate.terminal);
            budget -= solver.visits;
            if (!unique) continue;
            SparseDifficulty difficulty = SparseDifficulty.assess(n, candidate.terminal);
            if (difficulty.grade(solver.wrongTurns, pairs) != mode
                    || solver.solution.stream().anyMatch(path -> path.size() < 3)) continue;
            return solver.solution;
        }
        return base;
    }

    private static int distance(int n, int a, int b) {
        return Math.abs(a/n-b/n)+Math.abs(a%n-b%n);
    }

    static void mutate(int n, List<List<Integer>> paths, Random r) {
        List<Integer> a = paths.get(r.nextInt(paths.size()));
        if (r.nextBoolean()) Collections.reverse(a);
        int x = a.get(a.size()-1);
        int[] neighbors = new int[4]; int count = 0;
        if (x%n > 0) neighbors[count++] = x-1;
        if (x%n < n-1) neighbors[count++] = x+1;
        if (x >= n) neighbors[count++] = x-n;
        if (x < n*n-n) neighbors[count++] = x+n;
        int y = neighbors[r.nextInt(count)];
        List<Integer> b = null;
        for (List<Integer> route : paths) if (route.contains(y)) { b=route; break; }
        if (a==b) {
            int j=a.indexOf(y);
            if (j<a.size()-2) Collections.reverse(a.subList(j+1,a.size()));
        } else {
            if (r.nextBoolean()) Collections.reverse(b);
            int j=b.indexOf(y);
            if (j>=3) { a.addAll(b.subList(j,b.size())); b.subList(j,b.size()).clear(); }
        }
    }

    static int blankRectangle(int n, int[] terminal) {
        int best=0;
        for (int top=0;top<n;top++) {
            boolean[] free=new boolean[n]; Arrays.fill(free,true);
            for (int bot=top;bot<n;bot++) {
                int run=0;
                for (int x=0;x<n;x++) {
                    free[x]&=terminal[bot*n+x]<0; run=free[x]?run+1:0;
                    best=Math.max(best,run*(bot-top+1));
                }
            }
        }
        return best;
    }

    static String geometry(int n,List<List<Integer>> paths) {
        String best=null;
        for (int t=0;t<8;t++) {
            int[] ends=new int[paths.size()];
            for (int i=0;i<ends.length;i++) {
                List<Integer> a=paths.get(i);
                int[] q={a.get(0),a.get(a.size()-1)};
                for (int j=0;j<2;j++) {
                    int row=q[j]/n,col=q[j]%n;
                    if ((t&4)!=0) col=n-1-col;
                    for (int k=0;k<(t&3);k++) { int old=row; row=col; col=n-1-old; }
                    q[j]=row*n+col;
                }
                ends[i]=Math.min(q[0],q[1])*n*n+Math.max(q[0],q[1]);
            }
            Arrays.sort(ends); String key=Arrays.toString(ends);
            if (best==null||key.compareTo(best)<0) best=key;
        }
        return best;
    }

    static List<List<Integer>> decode(int size,String encoded) {
        List<List<Integer>> paths=new ArrayList<>();
        for (String route:encoded.split(";")) {
            String[] parts=route.split(":",2);
            int cell=Integer.parseInt(parts[0]); List<Integer> path=new ArrayList<>(); path.add(cell);
            for (char move:parts[1].toCharArray()) {
                if (move=='L') cell--; else if (move=='R') cell++;
                else if (move=='U') cell-=size; else if (move=='D') cell+=size;
                else throw new IllegalArgumentException("Bad route");
                path.add(cell);
            }
            paths.add(path);
        }
        return paths;
    }

    static List<List<List<Integer>>> reserves(int size, int pairs, int mode) {
        List<List<List<Integer>>> paths = new ArrayList<>();
        for (Entry e:POOL) if(e.size==size && e.pairs==pairs && e.mode==mode) paths.add(decode(size,e.routes));
        return paths;
    }
}
