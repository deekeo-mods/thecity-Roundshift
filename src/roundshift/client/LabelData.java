package roundshift.client;

import java.util.Map;

/** 이름표 글자·색 — tools/make_assets.py가 만듦(손으로 고치지 말 것). 그리기는 AmmoLabels */
final class LabelData {
    /** 구경 id → [이름표, 줄인 이름표] */
    static final Map<String, String[]> CAL = Map.ofEntries(
        Map.entry("10mm", new String[]{"10MM", "10"}),
        Map.entry("12g", new String[]{"12G", "12"}),
        Map.entry("22wmr", new String[]{".22", ".22"}),
        Map.entry("3006", new String[]{"30-06", "3006"}),
        Map.entry("300blk", new String[]{".300", ".300"}),
        Map.entry("308", new String[]{".308", ".308"}),
        Map.entry("338", new String[]{".338", ".338"}),
        Map.entry("357mag", new String[]{".357", "357"}),
        Map.entry("40mm", new String[]{"40MM", "40"}),
        Map.entry("416", new String[]{".416", ".416"}),
        Map.entry("4570", new String[]{"45-70", "4570"}),
        Map.entry("45acp", new String[]{".45", ".45"}),
        Map.entry("46x30", new String[]{"4.6", "4.6"}),
        Map.entry("500mag", new String[]{".500", "500"}),
        Map.entry("50bmg", new String[]{".50", ".50"}),
        Map.entry("545", new String[]{"5.45", "5.45"}),
        Map.entry("556", new String[]{"5.56", "5.56"}),
        Map.entry("57x28", new String[]{"5.7", "5.7"}),
        Map.entry("58", new String[]{"5.8", "5.8"}),
        Map.entry("65cm", new String[]{"6.5CM", "6.5"}),
        Map.entry("68x51", new String[]{"6.8", "6.8"}),
        Map.entry("762x25", new String[]{"7.62T", "TT"}),
        Map.entry("762x39", new String[]{"7.62", "7.62"}),
        Map.entry("762x54", new String[]{"7.62R", "54R"}),
        Map.entry("792x57", new String[]{"8MM", "8MM"}),
        Map.entry("9mm", new String[]{"9MM", "9"}),
        Map.entry("9x39", new String[]{"9X39", "939"}),
        Map.entry("aa_battery", new String[]{"BATT", "BATT"}),
        Map.entry("aa_cluster", new String[]{"CLUST", "CLUST"}),
        Map.entry("aa_etched", new String[]{"ETCH", "ETCH"}),
        Map.entry("aa_grenade", new String[]{"FLUIX", "FLUIX"}),
        Map.entry("aa_hardcore", new String[]{"HCORE", "HCORE"}),
        Map.entry("arrow", new String[]{"ARW", "ARW"}),
        Map.entry("magnum", new String[]{".50AE", "AE"})
    );
    /** 종류 id → [이름표, 글자 색 0xRRGGBB] */
    static final Map<String, Object[]> KIND = Map.ofEntries(
        Map.entry("airburst", new Object[]{"AB", 6594780}),
        Map.entry("ap", new Object[]{"AP", 9868958}),
        Map.entry("api", new Object[]{"API", 12944259}),
        Map.entry("bleed", new Object[]{"BLD", 12548232}),
        Map.entry("decoy", new Object[]{"DCY", 11837067}),
        Map.entry("du", new Object[]{"DU", 12506930}),
        Map.entry("duplex", new Object[]{"DPX", 12953486}),
        Map.entry("execute", new Object[]{"EXE", 14800820}),
        Map.entry("explosive", new Object[]{"EXP", 15440253}),
        Map.entry("flare", new Object[]{"ILLUM", 16773270}),
        Map.entry("flechette", new Object[]{"FLEC", 12510760}),
        Map.entry("frag", new Object[]{"FRAG", 7257835}),
        Map.entry("hardcast", new Object[]{"HC", 10987433}),
        Map.entry("he", new Object[]{"HE", 15761950}),
        Map.entry("hp", new Object[]{"HP", 15517736}),
        Map.entry("incendiary", new Object[]{"INC", 14912392}),
        Map.entry("light", new Object[]{"LT", 16427720}),
        Map.entry("match", new Object[]{"MATCH", 9678816}),
        Map.entry("multi", new Object[]{"MP", 8959123}),
        Map.entry("overload", new Object[]{"OVR", 16757760}),
        Map.entry("penetrator", new Object[]{"PEN", 9671626}),
        Map.entry("plusp", new Object[]{"+P", 16439130}),
        Map.entry("shock", new Object[]{"SHK", 2009760}),
        Map.entry("slow", new Object[]{"SLW", 12490480}),
        Map.entry("slug", new Object[]{"SLUG", 9148112}),
        Map.entry("smart", new Object[]{"SMART", 9877975}),
        Map.entry("smoke", new Object[]{"SMK", 11711156}),
        Map.entry("snake", new Object[]{"SNAKE", 4631110}),
        Map.entry("stacking", new Object[]{"STK", 16747580}),
        Map.entry("swift", new Object[]{"SWF", 11200090}),
        Map.entry("tear_gas", new Object[]{"GAS", 3980860}),
        Map.entry("venom", new Object[]{"VEN", 12555227}),
        Map.entry("vuln", new Object[]{"VUL", 11844232})
    );

    private LabelData() {}
}
