package roundshift;

/** 변형탄 목록 — tools/make_assets.py가 만듦(손으로 고치지 말 것). 46종 */
public final class Variants {
    public record V(String id, String caliber, String kind, int stack) {}

    public static final V[] ALL = {
        new V("hp_9mm", "9mm", "hp", 99),
        new V("ap_9mm", "9mm", "ap", 99),
        new V("subsonic_9mm", "9mm", "subsonic", 99),
        new V("hp_45acp", "45acp", "hp", 80),
        new V("ap_45acp", "45acp", "ap", 80),
        new V("subsonic_45acp", "45acp", "subsonic", 80),
        new V("hp_magnum", "magnum", "hp", 40),
        new V("shot_magnum", "magnum", "shot", 40),
        new V("subsonic_300blk", "300blk", "subsonic", 60),
        new V("ap_300blk", "300blk", "ap", 60),
        new V("hp_57x28", "57x28", "hp", 99),
        new V("ap_57x28", "57x28", "ap", 99),
        new V("hp_46x30", "46x30", "hp", 99),
        new V("ap_46x30", "46x30", "ap", 99),
        new V("hp_556", "556", "hp", 80),
        new V("ap_556", "556", "ap", 80),
        new V("incendiary_556", "556", "incendiary", 80),
        new V("hp_545", "545", "hp", 80),
        new V("ap_545", "545", "ap", 80),
        new V("hp_58", "58", "hp", 80),
        new V("ap_58", "58", "ap", 80),
        new V("hp_762x39", "762x39", "hp", 60),
        new V("ap_762x39", "762x39", "ap", 60),
        new V("incendiary_762x39", "762x39", "incendiary", 60),
        new V("hp_308", "308", "hp", 40),
        new V("ap_308", "308", "ap", 40),
        new V("incendiary_308", "308", "incendiary", 40),
        new V("hp_68x51", "68x51", "hp", 40),
        new V("ap_68x51", "68x51", "ap", 40),
        new V("ap_338", "338", "ap", 20),
        new V("incendiary_338", "338", "incendiary", 20),
        new V("ap_50bmg", "50bmg", "ap", 20),
        new V("incendiary_50bmg", "50bmg", "incendiary", 20),
        new V("he_50bmg", "50bmg", "he", 20),
        new V("ap_416", "416", "ap", 20),
        new V("incendiary_416", "416", "incendiary", 20),
        new V("slug_12g", "12g", "slug", 30),
        new V("flechette_12g", "12g", "flechette", 30),
        new V("incendiary_12g", "12g", "incendiary", 30),
        new V("he_40mm", "40mm", "he", 20),
        new V("buckshot_40mm", "40mm", "buckshot", 20),
        new V("incendiary_40mm", "40mm", "incendiary", 20),
        new V("tear_gas_40mm", "40mm", "tear_gas", 20),
        new V("smoke_40mm", "40mm", "smoke", 20),
        new V("incendiary_arrow", "arrow", "incendiary", 30),
        new V("explosive_arrow", "arrow", "explosive", 30)
    };

    private Variants() {}
}
