package com.example.challengeroulette;

import java.util.ArrayList;
import java.util.List;

public final class Challenges {
    public static final int COUNT = 30;
    public static final List<ChallengeDef> ALL = new ArrayList<>();

    private static final String[] NAMES = {
        "NexaCore", "SucukYm", "Ozayfy", "Denizhix", "Oksib",
        "Koyuun", "Xanthus", "Milyo", "Wuzi", "HamsiTe",
        "Pugo", "Kabak", "Sagoo", "DioWind", "Yuser",
        "Fotrix", "KöfteQ", "Emoli", "Mexrt", "YasoSoda",
        "Freaksting", "LucaFlaat_", "BnPink", "Walther White", "Arednell",
        "Ligox", "ItzRealKagan", "Atleeth", "Leah", "Elytraxx"
    };
    private static final String[] TITLES = {
        "Chat'e yazdığın mob yanında doğar",
        "Yeşil bir şeye dokunursan hasar alırsın",
        "Kütük kırmaya çalışırsan hasar alırsın",
        "Yüzeydeki tüm kütükler kaybolur",
        "Hasar alırsan yanında rastgele mob doğar",
        "Toprağa basarsan ölürsün",
        "Her 15 saniyede körlük gelir, süt içersen 30 saniye korunursun",
        "Hasar alırsan miyavlarsın",
        "Koyunlar Milyo olup seni piston makinesine itmeye çalışır",
        "Hayvanlardan yemek düşmez",
        "Verity'ler etrafta gezer ve seni uzaktan takip eder",
        "5 dakika envanter kapalı, sadece hotbar",
        "Suya girersen hasar alırsın",
        "Açlık 10'dan 7'ye düşerse yarım kalp gider",
        "Boyun 3 blok olur, büyürsün",
        "Baktığın çimenli topraklar yok olur",
        "Altın zırh giysen de piglinler saldırır",
        "Ağaç yaprakları yok olur",
        "Kalkanı artık kullanamazsın",
        "5 dakika kontroller ters",
        "5 tam kalp kaybedersen envanterinden rastgele eşya silinir",
        "10 dakika boyunca tüm moblar sana saldırır",
        "Vegan ol: sadece elma, havuç ve ekmek yiyebilirsin",
        "Maden bloğuna dokunursan ölürsün, ama kırabilirsin",
        "Pişmiş hiçbir şeyi yiyemezsin",
        "Her crafting table'a tıklayınca matematik sorusu gelir",
        "Lavlar yok olur",
        "Balta kullanmak yasak",
        "Yerçekimine kapılan bloklara değme",
        "Köylüler eşya ister, atmazsan bıçaklar"
    };

    static {
        for (int i = 1; i <= COUNT; i++) {
            String name = i <= NAMES.length ? NAMES[i - 1] : "Youtuber " + i;
            String title = i <= TITLES.length ? TITLES[i - 1] : "Deneme Challenge " + i;
            ALL.add(new ChallengeDef(i, name, title, null));
        }
    }

    public static ChallengeDef get(int id) {
        return (id >= 1 && id <= ALL.size()) ? ALL.get(id - 1) : null;
    }

    private Challenges() {}
}
