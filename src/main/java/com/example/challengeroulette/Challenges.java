package com.example.challengeroulette;

import java.util.ArrayList;
import java.util.List;

public final class Challenges {
    public static final int COUNT = 30;
    public static final List<ChallengeDef> ALL = new ArrayList<>();

    private static final String[] NAMES = {
        "NexaCore", "SucukYm", "Ozayfy", "Denizhix", "Oksib",
        "Koyuun", "Xanthus", "Milyo", "Wuzi", "HamsiTe"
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
        "Hayvanlardan yemek düşmez"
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
