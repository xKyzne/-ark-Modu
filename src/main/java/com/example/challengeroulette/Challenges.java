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
        "Sohbete bir mob adı yazarsan, o mob yanında doğar",
        "Yeşil bir bloğa dokunursan, yarım kalp hasar alırsın",
        "Odun kırdıkça yavaş yavaş hasar alırsın",
        "Yüzeydeki odunlar kaybolur",
        "Hasar alınca rastgele bir mob doğar (boss'lar hariç)",
        "Toprak bloğuna dokunursan ölürsün",
        "Her 15 saniyede körlük gelir; süt içersen 30 saniye korunursun",
        "Hasar alınca miyavlarsın",
        "Koyunlar Milyo'ya dönüşür; seni piston makinesine oturtur (1 kalp)",
        "Hayvanlardan yemek düşmez",
        "Verity'ler seni sürekli kovalar",
        "5 dakika boyunca envanterin kapalı; yalnızca hotbar açık",
        "Suya dokunursan hasar alırsın",
        "Açlığın 10'dan 7'ye düşerse yarım kalp kaybedersin; altın elma 5 kalp verir",
        "Boyun 3 blok olur",
        "Baktığın çimen bloğu kaybolur",
        "Altın zırh giysen bile piglinler sana saldırır",
        "Ağaçların yaprakları kaybolur",
        "Kalkan kullanamazsın",
        "5 dakika boyunca kontroller ters çalışır",
        "5 kalp hasar alınca envanterinden rastgele 1 eşya silinir",
        "5 dakika boyunca bütün moblar sana saldırır",
        "Et ve balık yiyemezsin",
        "Maden bloğuna dokunursan ölürsün; yine de bloğu kırabilirsin",
        "Minecraft'ın cooked etiketindeki yiyecekleri yiyemezsin",
        "Crafting table'a tıklayınca 3 şıklı matematik sorusu çıkar",
        "Lav kaybolur",
        "Balta kullanamazsın",
        "Yer çekimine sahip bloklara (kum ve çakıl) dokunamazsın",
        "Bir köylüye yaklaşırsan senden eşya ister; vermezsen saldırır"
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
