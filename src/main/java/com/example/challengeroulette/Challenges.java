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
        "Chat'e bir mob adı yazarsan, o mob yanında doğar",
        "Yeşil bir bloğa dokunursan, yarım kalp hasar alırsın",
        "Kütük kırmaya çalışırsan, hasar alırsın",
        "Yeryüzüne çıkarsan, hiçbir kütük bulamazsın",
        "Hasar alırsan, yanında rastgele bir mob doğar",
        "Toprağa basarsan, ölürsün",
        "Süt içmezsen, her 15 saniyede kör olursun",
        "Hasar alırsan, miyavlarsın",
        "Koyunlara yaklaşırsan, Milyo olup seni piston makinesine oturtur",
        "Bir hayvanı öldürürsen, yemek düşmez",
        "Nereye gidersen git, Verity'ler seni takip eder",
        "Envanteri açmaya çalışırsan, açamazsın",
        "Suya girersen, hasar alırsın",
        "Açlığın 3 çubuk düşerse, yarım kalp kaybedersin",
        "Ayakta durduğun her an, 3 blok boyunda olursun",
        "Çimenli toprağa bakarsan, yok olur",
        "Altın zırh giysen bile, piglinler sana saldırır",
        "Ağaçlara yaklaşırsan, yaprakları yok olur",
        "Kalkan kullanmaya çalışırsan, kalkanın silinir",
        "Yürümek istersen, tuşlar ters çalışır",
        "5 kalp hasar alırsan, envanterinden rastgele eşya silinir",
        "Bir mobun yakınına gidersen, sana saldırır",
        "Et ya da balık yemeye çalışırsan, yiyemezsin",
        "Maden bloğuna dokunursan, ölürsün",
        "Pişmiş et ya da balık yemeye çalışırsan, yiyemezsin",
        "Crafting table'a tıklarsan, önce bir soru çözersin",
        "Lava yaklaşırsan, lav yok olur",
        "Balta kullanmaya çalışırsan, baltan silinir",
        "Yerçekimine kapılan bloklara dokunursan, hasar alırsın",
        "Bir köylüye yaklaşırsan, eşya ister; atmazsan seni bıçaklar"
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
