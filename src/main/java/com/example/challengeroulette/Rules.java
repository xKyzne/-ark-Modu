package com.example.challengeroulette;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Challenge kuralları. Numara = challenge numarası. */
public final class Rules {
    private static final Set<String> BOSSES = Set.of("minecraft:ender_dragon", "minecraft:wither", "minecraft:elder_guardian");
    private static final Set<String> EXTRA_OK = Set.of("minecraft:villager", "minecraft:wandering_trader", "minecraft:iron_golem", "minecraft:snow_golem");
    private static final Set<String> RANDOM_CATS = Set.of("monster", "creature", "ambient");
    private static final Set<String> NO_RANDOM = Set.of("minecraft:shulker", "minecraft:giant", "minecraft:guardian");
    private static final Set<MapColor> GREENS = Set.of(MapColor.GRASS, MapColor.PLANT, MapColor.COLOR_GREEN, MapColor.COLOR_LIGHT_GREEN);
    private static final Random RNG = new Random();
    private static List<String> randomPool = null;
    private static int lastRandomSpawn = -100;
    private static String lastRandomMob = "";
    private static final Map<UUID, Float> damageAcc = new HashMap<>();
    private static final Map<UUID, Integer> lastHint = new HashMap<>();
    private static final TagKey<Item> COOKED_TAG = TagKey.create(Registries.ITEM, Identifier.tryParse("minecraft:cooked"));
    // 26 - Ligox
    private static final Map<UUID, Integer> mathCorrect = new HashMap<>();
    private static final Map<UUID, int[]> mathOptions = new HashMap<>();
    private static final Map<UUID, UUID> verityOwner = new HashMap<>();
    private static final Map<UUID, String> mathText = new HashMap<>();
    private static final Map<UUID, BlockPos> mathPositions = new HashMap<>();
    // 27 - ItzRealKagan
    private static int lavaLayer = 0;
    private static final Set<String> lavaDone = new HashSet<>();
    private static final Map<UUID, Integer> transforming = new HashMap<>();
    // 30 - Elytraxx
    private static final String NAME_ELY = "Elytraxx", NAME_YUSA = "Yusabakal";
    private static boolean elyBroken = false;
    private static final class AskState { Item item; int startCount; int until; int cooldown; String npc = ""; }
    private static final Map<UUID, AskState> asks = new HashMap<>();
    // 9 - Wuzi / 11 - Pugo / 14 - DioWind
    private static final String NAME_MILYO = "Milyo", NAME_VERITY = "Verity", NAME_SEAT = "cr_seat";
    private static final String MILYO_NBT = "{profile:\"Milyo0\",CustomName:\"Milyo\",CustomNameVisible:1b,hide_description:1b,Health:1.0f,attributes:[{id:\"minecraft:max_health\",base:1.0d}]}";
    private static final String VERITY_NBT = "{profile:\"Verity\",CustomName:\"Verity\",CustomNameVisible:1b,hide_description:1b}";
    private static final String NAME_VERITY_ALT = "Verity "; // sondaki boşluk: alternatif skinli Verity
    private static final String MILYO_TEX = MILYO_NBT.replace("profile:\"Milyo0\"", "profile:{texture:\"challengeroulette:entity/milyo\"}");
    private static boolean milyoBroken = false, verityBroken = false;
    private static final Map<UUID, Integer> seatUntil = new HashMap<>();
    private static final Map<UUID, Integer> seatCooldown = new HashMap<>();
    private static final Map<UUID, Map<BlockPos, BlockState>> seatBlocks = new HashMap<>();
    private static final Map<UUID, ServerLevel> seatLevels = new HashMap<>();
    private static final class DState { int ref = -1; boolean lastUsing; int lastGapples; int maxHp = 20; }
    private static final Map<UUID, DState> dstates = new HashMap<>();

    private static final class Clean {
        final ServerLevel level; final double x, y, z; int ttl;
        Clean(ServerLevel level, double x, double y, double z, int ttl) {
            this.level = level; this.x = x; this.y = y; this.z = z; this.ttl = ttl;
        }
    }
    private static final List<Clean> cleans = new ArrayList<>();

    // 3 - Ozayfy: kütük kırmaya başlayınca [başlangıç, bitiş] tick
    private static final Map<UUID, int[]> mining = new HashMap<>();

    // 4 - Denizhix
    private static final int RADIUS = 10, PER_TICK = 3;
    private static final List<int[]> OFFSETS = new ArrayList<>();
    private static int sweepCursor = 0;
    static {
        for (int dx = -RADIUS; dx <= RADIUS; dx++)
            for (int dz = -RADIUS; dz <= RADIUS; dz++)
                if (dx * dx + dz * dz <= RADIUS * RADIUS) OFFSETS.add(new int[]{dx, dz});
        OFFSETS.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
    }

    // 7 - Xanthus
    private static final class BState { boolean lastUsing; int lastCount; int protectedUntil; int nextBlind = -1; }
    private static final Map<UUID, BState> bstates = new HashMap<>();

    /** Kalan hasar (can puanı) bir sonraki Freaksting eşya silinmesine kadar. */
    public static float freakDamageRemaining(UUID playerId) {
        return Math.max(0.0f, 10.0f - damageAcc.getOrDefault(playerId, 0.0f));
    }

    /** DioWind'de bir sonraki can azalmasına kalan açlık puanı. */
    public static int dioHungerRemaining(UUID playerId, int currentFood) {
        DState state = dstates.get(playerId);
        if (state == null || state.ref < 0) return 6;
        return Math.max(0, currentFood - (state.ref - 6));
    }

    public static void reset() {
        cleans.clear();
        mining.clear();
        bstates.clear();
        lastRandomSpawn = -100;
        lastRandomMob = "";
        damageAcc.clear();
        lastHint.clear();
        mathCorrect.clear();
        mathOptions.clear();
        mathText.clear();
        mathPositions.clear();
        lavaLayer = 0;
        milyoBroken = false;
        verityBroken = false;
        seatUntil.clear();
        seatCooldown.clear();
        for (UUID id : new ArrayList<>(seatBlocks.keySet())) restoreSeat(id);
        seatBlocks.clear();
        seatLevels.clear();
        dstates.clear();
        lavaDone.clear();
        transforming.clear();
        asks.clear();
        verityOwner.clear();
        elyBroken = false;
        sweepCursor = 0;
    }

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) ->
            onChat(message.decoratedContent().getString(), sender));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (damageTaken > 0 && entity instanceof ServerPlayer p) onPlayerDamaged(p, damageTaken);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> onDeath(entity));

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            if (!ChallengeEngine.isActive(3)) return InteractionResult.PASS;
            MinecraftServer server = world.getServer();
            if (server == null) return InteractionResult.PASS;
            if (world.getBlockState(pos).is(BlockTags.LOGS)) {
                int now = server.getTickCount();
                mining.put(sp.getUUID(), new int[]{now, now + 100});
            } else {
                mining.remove(sp.getUUID());
            }
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer sp) mining.remove(sp.getUUID());
        });

        // 28 - Atleeth: balta kullanmak yasak (kırma, vurma, soyma)
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> axeCheck(player, world.isClientSide(), hand));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> axeCheck(player, world.isClientSide(), hand));
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> axeCheck(player, world.isClientSide(), hand));

        // 26 - Ligox: crafting table'a tıklayınca önce matematik sorusu
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide() || !ChallengeEngine.isActive(26)) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            if (!world.getBlockState(hitResult.getBlockPos()).is(Blocks.CRAFTING_TABLE)) return InteractionResult.PASS;
            MinecraftServer server = world.getServer();
            if (server == null) return InteractionResult.PASS;
            mathPositions.put(sp.getUUID(), hitResult.getBlockPos().immutable());
            showMath(server, sp, false);
            return InteractionResult.FAIL;
        });
    }

    private static void damage(MinecraftServer server, ServerPlayer p) {
        ChallengeEngine.run(server, "damage " + p.getStringUUID() + " 1 minecraft:generic");
    }

    private static String turkishMobId(String input) {
        String key = input.replace('ı', 'i').replace('ğ', 'g').replace('ü', 'u')
            .replace('ş', 's').replace('ö', 'o').replace('ç', 'c')
            .replaceAll("[^a-z0-9 ]", "").trim().replaceAll("\\s+", " ");
        Map<String, String> aliases = Map.ofEntries(
            Map.entry("zombi", "minecraft:zombie"), Map.entry("zombie", "minecraft:zombie"),
            Map.entry("iskelet", "minecraft:skeleton"), Map.entry("okcu iskelet", "minecraft:skeleton"),
            Map.entry("creeper", "minecraft:creeper"), Map.entry("kriper", "minecraft:creeper"),
            Map.entry("orumcek", "minecraft:spider"),
            Map.entry("magara orumcegi", "minecraft:cave_spider"),
            Map.entry("inek", "minecraft:cow"), Map.entry("koyun", "minecraft:sheep"),
            Map.entry("domuz", "minecraft:pig"), Map.entry("tavuk", "minecraft:chicken"),
            Map.entry("at", "minecraft:horse"), Map.entry("esek", "minecraft:donkey"),
            Map.entry("katir", "minecraft:mule"), Map.entry("kurt", "minecraft:wolf"),
            Map.entry("kopek", "minecraft:wolf"), Map.entry("kedi", "minecraft:cat"),
            Map.entry("koylu", "minecraft:villager"),
            Map.entry("demir golemi", "minecraft:iron_golem"), Map.entry("slime", "minecraft:slime"),
            Map.entry("cadi", "minecraft:witch"),
            Map.entry("enderman", "minecraft:enderman"), Map.entry("ghast", "minecraft:ghast"),
            Map.entry("alev", "minecraft:blaze"), Map.entry("blaze", "minecraft:blaze"),
            Map.entry("piglin", "minecraft:piglin"), Map.entry("hoglin", "minecraft:hoglin"),
            Map.entry("magma kupu", "minecraft:magma_cube"), Map.entry("bogulmus", "minecraft:drowned"),
            Map.entry("phantom", "minecraft:phantom"), Map.entry("guardian", "minecraft:guardian"),
            Map.entry("yasli guardian", "minecraft:elder_guardian"), Map.entry("wither", "minecraft:wither"),
            Map.entry("ender ejderhasi", "minecraft:ender_dragon"), Map.entry("ender dragon", "minecraft:ender_dragon"),
            Map.entry("ari", "minecraft:bee"), Map.entry("balik", "minecraft:cod"),
            Map.entry("yunus", "minecraft:dolphin"), Map.entry("kaplumbaga", "minecraft:turtle"),
            Map.entry("tilki", "minecraft:fox"), Map.entry("panda", "minecraft:panda"),
            Map.entry("ayi", "minecraft:polar_bear"), Map.entry("tavsan", "minecraft:rabbit"),
            Map.entry("papagan", "minecraft:parrot"), Map.entry("yarasa", "minecraft:bat"),
            Map.entry("gozlemci", "minecraft:allay")
        );
        return aliases.getOrDefault(key, input.trim().toLowerCase(Locale.ROOT).replace(' ', '_'));
    }

    // 1 - NexaCore: chat'e yazılan mob yanında doğar
    private static void onChat(String text, ServerPlayer sender) {
        if (!ChallengeEngine.isActive(1)) return;
        MinecraftServer server = sender.level().getServer();
        if (server == null) return;
        String raw = text.trim().toLowerCase(Locale.ROOT);
        String mapped = turkishMobId(raw);
        Identifier id = Identifier.tryParse(mapped);
        if (id == null) return;
        var opt = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (opt.isEmpty()) return;
        EntityType<?> type = opt.get();
        String key = id.toString();
        if (BOSSES.contains(key) || !type.canSummon()) return;
        if (type.getCategory() == MobCategory.MISC && !EXTRA_OK.contains(key)) return;
        String uuid = sender.getStringUUID();
        server.execute(() -> ChallengeEngine.run(server, "execute at " + uuid + " run summon " + key + " ^ ^ ^2"));
    }

    // 5 - Oksib: hasar alınca rastgele mob, 8 - Milyo: hasar alınca miyav
    private static void onPlayerDamaged(ServerPlayer p, float damageTaken) {
        MinecraftServer server = p.level().getServer();
        if (server == null) return;
        String uuid = p.getStringUUID();
        // 21 - Freaksting: 5 tam kalp (10 can) hasar biriktikçe envanterden rastgele eşya silinir
        if (ChallengeEngine.isActive(21)) {
            float acc = damageAcc.merge(p.getUUID(), damageTaken, Float::sum);
            if (acc >= 10f) {
                damageAcc.put(p.getUUID(), acc - 10f);
                deleteRandomItem(server, p);
            }
        }
        if (ChallengeEngine.isActive(8)) {
            ChallengeEngine.run(server, "execute at " + uuid + " run playsound minecraft:entity.cat.ambient master @a ~ ~ ~ 1 1");
        }
        if (ChallengeEngine.isActive(5)) {
            int now = server.getTickCount();
            if (now - lastRandomSpawn >= 10) {
                lastRandomSpawn = now;
                String mob = randomMob();
                if (mob != null) ChallengeEngine.run(server, "execute at " + uuid + " run summon " + mob + " ~ ~ ~");
            }
        }
    }

    private static String randomMob() {
        if (randomPool == null) {
            List<String> list = new ArrayList<>();
            for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
                String key = BuiltInRegistries.ENTITY_TYPE.getKey(t).toString();
                if (!t.canSummon() || BOSSES.contains(key) || NO_RANDOM.contains(key)) continue;
                if (!RANDOM_CATS.contains(t.getCategory().getName()) && !EXTRA_OK.contains(key)) continue;
                list.add(key);
            }
            randomPool = list;
        }
        if (randomPool.isEmpty()) return null;
        if (randomPool.size() == 1) return randomPool.get(0);
        // Eşit olasılık korunur; aynı mobun arka arkaya gelmesi engellenir.
        String chosen;
        do { chosen = randomPool.get(RNG.nextInt(randomPool.size())); } while (chosen.equals(lastRandomMob));
        lastRandomMob = chosen;
        return chosen;
    }

    // 10 - HamsiTe: hayvanlardan yemek düşmez
    private static void onDeath(LivingEntity entity) {
        if (!ChallengeEngine.isActive(10)) return;
        if (!(entity instanceof Mob) || entity instanceof Enemy) return;
        if (!(entity.level() instanceof ServerLevel level)) return;
        cleanFood(level, entity.getX(), entity.getY(), entity.getZ());
        cleans.add(new Clean(level, entity.getX(), entity.getY(), entity.getZ(), 3));
    }

    private static void cleanFood(ServerLevel level, double x, double y, double z) {
        for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, new AABB(x - 4, y - 2, z - 4, x + 4, y + 3, z + 4))) {
            if (ie.getItem().has(DataComponents.FOOD)) ie.discard();
        }
    }

    // Oyuncunun hitbox'ına (inflate kadar genişletilmiş) değen bloklardan biri testi geçiyor mu
    private interface BlockTest { boolean test(ServerLevel level, BlockPos pos, BlockState st); }

    private static boolean touches(ServerPlayer p, double inflate, BlockTest test) {
        if (!(p.level() instanceof ServerLevel level)) return false;
        AABB bb = p.getBoundingBox();
        int x0 = (int) Math.floor(bb.minX - inflate), x1 = (int) Math.floor(bb.maxX + inflate);
        int y0 = (int) Math.floor(bb.minY - inflate), y1 = (int) Math.floor(bb.maxY + inflate);
        int z0 = (int) Math.floor(bb.minZ - inflate), z1 = (int) Math.floor(bb.maxZ + inflate);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    pos.set(x, y, z);
                    BlockState st = level.getBlockState(pos);
                    if (st.isAir()) continue;
                    if (test.test(level, pos, st)) return true;
                }
        return false;
    }

    // 2 - SucukYm: yeşil bloğa dokunan oyuncu saniyede yarım kalp hasar alır
    private static void greenTouch(MinecraftServer server, ServerPlayer p) {
        if (p.isAlive() && touches(p, 0.1, (lv, pos, st) -> GREENS.contains(st.getMapColor(lv, pos)))) damage(server, p);
    }

    // 29 - Leah: Minecraft'ta yerçekiminden etkilenen tüm bloklara dokunmak yasak.
    // Fallable; kum, çakıl, beton tozu, örsler ve ejderha yumurtası gibi blokları kapsar.
    private static void gravityTouch(MinecraftServer server, ServerPlayer p) {
        if (p.isAlive() && touches(p, 0.1, (lv, pos, st) -> st.getBlock() instanceof Fallable)) damage(server, p);
    }

    // 24 - Walther White: maden bloğuna dokunursan ölürsün (kırabilirsin)
    private static boolean isOre(BlockState st) {
        String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
        return path.endsWith("_ore") || path.equals("ancient_debris");
    }

    // 4 - Denizhix (kütükler) ve 18 - Emoli (yapraklar): çevredeki chunk'ları döngüyle tarar
    private static void sweep(MinecraftServer server, boolean logs, boolean leaves) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!(p.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) continue;
            int pcx = p.blockPosition().getX() >> 4;
            int pcz = p.blockPosition().getZ() >> 4;
            for (int k = 0; k < PER_TICK; k++) {
                int[] o = OFFSETS.get((sweepCursor + k) % OFFSETS.size());
                sweepChunk(level, pcx + o[0], pcz + o[1], logs, leaves);
            }
        }
        sweepCursor = (sweepCursor + PER_TICK) % OFFSETS.size();
    }

    private static void sweepChunk(ServerLevel level, int cx, int cz, boolean logs, boolean leaves) {
        if (!level.hasChunk(cx, cz)) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = (cx << 4) + dx, z = (cz << 4) + dz;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top - 1; y >= Math.max(-64, top - 64); y--) {
                    pos.set(x, y, z);
                    BlockState st = level.getBlockState(pos);
                    boolean isLog = st.is(BlockTags.LOGS);
                    boolean isLeaf = st.is(BlockTags.LEAVES);
                    if (isLog && logs) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    } else if (isLeaf && leaves) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    } else if (isLog || isLeaf || st.isAir() || st.canBeReplaced()) {
                        continue;
                    } else {
                        break;
                    }
                }
            }
        }
    }

    // 7 - Xanthus: 15 saniyede bir körlük, süt içersen 30 saniye koruma
    private static int countItem(ServerPlayer p, Item item) {
        int c = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(item)) c += st.getCount();
        }
        return c;
    }

    private static int countMilk(ServerPlayer p) {
        return countItem(p, Items.MILK_BUCKET);
    }

    private static void blindness(MinecraftServer server, int now) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            BState s = bstates.computeIfAbsent(p.getUUID(), k -> new BState());
            if (s.nextBlind < 0) s.nextBlind = now + 300;
            boolean using = p.isUsingItem() && p.getUseItem().is(Items.MILK_BUCKET);
            int count = countMilk(p);
            if (s.lastUsing && !using && count < s.lastCount) s.protectedUntil = now + 600;
            s.lastUsing = using;
            s.lastCount = count;
            if (now >= s.nextBlind) {
                s.nextBlind = now + 300;
                if (now >= s.protectedUntil && p.isAlive()) {
                    int sec = 1 + RNG.nextInt(2);
                    ChallengeEngine.run(server, "effect give " + p.getStringUUID() + " minecraft:blindness " + sec + " 0 true");
                }
            }
        }
    }

    // 26 - Ligox: crafting table'a tıklayınca 3 şıklı soru penceresi (diyalog) açılır
    private static String newQuestion(UUID id) {
        int kind = RNG.nextInt(3);
        int a, b, ans;
        String op;
        if (kind == 0) {
            a = 10 + RNG.nextInt(90); b = 10 + RNG.nextInt(90); ans = a + b; op = "+";
        } else if (kind == 1) {
            a = 50 + RNG.nextInt(50); b = 10 + RNG.nextInt(40); ans = a - b; op = "-";
        } else {
            a = 3 + RNG.nextInt(10); b = 3 + RNG.nextInt(10); ans = a * b; op = "x";
        }
        String text = a + " " + op + " " + b + " = ?";
        int w1, w2;
        do { w1 = ans + (1 + RNG.nextInt(9)) * (RNG.nextBoolean() ? 1 : -1); } while (w1 == ans);
        do { w2 = ans + (1 + RNG.nextInt(9)) * (RNG.nextBoolean() ? 1 : -1); } while (w2 == ans || w2 == w1);
        int pos = RNG.nextInt(3);
        int[] wrong = {w1, w2};
        int[] opts = new int[3];
        int wi = 0;
        for (int i = 0; i < 3; i++) opts[i] = (i == pos) ? ans : wrong[wi++];
        mathText.put(id, text);
        mathCorrect.put(id, pos + 1);
        mathOptions.put(id, opts);
        return text;
    }

    private static void showMath(MinecraftServer server, ServerPlayer p, boolean fresh) {
        UUID id = p.getUUID();
        if (fresh || mathText.get(id) == null) newQuestion(id);
        int[] opts = mathOptions.get(id);
        if (ServerPlayNetworking.canSend(p, MathQuestionPayload.TYPE)) {
            ServerPlayNetworking.send(p, new MathQuestionPayload(mathText.get(id), opts[0], opts[1], opts[2]));
        } else {
            warn(p, "Ligox soru arayüzü için istemci modunun da yüklü olması gerekiyor.");
        }
    }

    /** Ligox ekranından gelen seçimi işler; doğru cevap crafting ekranını açar. */
    public static void mathChoose(ServerPlayer sp, int choice) {
        MinecraftServer server = sp.level().getServer();
        if (server == null) return;
        UUID id = sp.getUUID();
        Integer correct = mathCorrect.get(id);
        if (correct == null || choice < 1 || choice > 3) return;
        if (choice == correct) {
            mathCorrect.remove(id);
            mathText.remove(id);
            mathOptions.remove(id);
            BlockPos pos = mathPositions.remove(id);
            if (pos != null && sp.level() instanceof ServerLevel level
                && level.getBlockState(pos).is(Blocks.CRAFTING_TABLE)
                && sp.blockPosition().distSqr(pos) <= 64.0) {
                sp.openMenu(new SimpleMenuProvider(
                    (syncId, inventory, player) -> new CraftingMenu(syncId, inventory, ContainerLevelAccess.create(level, pos)),
                    net.minecraft.network.chat.Component.translatable("container.crafting")));
            } else {
                ChallengeEngine.broadcast(server, "Doğru cevap! Çalışma masası artık açılabilir.");
            }
        } else {
            showMath(server, sp, true);
            warn(sp, "Yanlış cevap! Yeni soru geldi.");
        }
    }

    // 16 - Fotrix: baktığın çimenli topraklar (çimen blokları) yok olur
    private static void lookGrass(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level)) return;
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getViewVector(1.0f).scale(40.0));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) return;
        BlockPos pos = hit.getBlockPos();
        BlockState st = level.getBlockState(pos);
        if (st.is(Blocks.GRASS_BLOCK)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    // 27 - ItzRealKagan: yüklü her chunk bir kez baştan sona taranır (tick başına en fazla 1 chunk)
    private static void lavaChunks(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel level)) return;
        int pcx = p.blockPosition().getX() >> 4, pcz = p.blockPosition().getZ() >> 4;
        String dim = level.dimension().toString();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int[] o : OFFSETS) {
            int cx = pcx + o[0], cz = pcz + o[1];
            String key = dim + ":" + cx + ":" + cz;
            if (lavaDone.contains(key) || !level.hasChunk(cx, cz)) continue;
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    for (int y = -64; y < 128; y++) {
                        pos.set((cx << 4) + dx, y, (cz << 4) + dz);
                        if (level.getBlockState(pos).is(Blocks.LAVA)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
            lavaDone.add(key);
            return;
        }
    }

    // 27 - ItzRealKagan: oyuncunun çevresindeki lavlar silinir (her tick bir yatay katman taranır)
    private static void lavaSweep(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!(p.level() instanceof ServerLevel level)) continue;
            lavaChunks(p);
            int px = p.blockPosition().getX(), pz = p.blockPosition().getZ();
            int y = p.blockPosition().getY() - 32 + (lavaLayer % 65);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = px - 24; x <= px + 24; x++) {
                for (int z = pz - 24; z <= pz + 24; z++) {
                    if (!level.hasChunk(x >> 4, z >> 4)) continue;
                    pos.set(x, y, z);
                    if (level.getBlockState(pos).is(Blocks.LAVA)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        lavaLayer++;
    }

    private static boolean isVerity(LivingEntity e) {
        return !(e instanceof ServerPlayer) && e.getName().getString().trim().equals(NAME_VERITY);
    }

    private static String verityTex(boolean alt) {
        String name = alt ? NAME_VERITY_ALT : NAME_VERITY;
        return "{profile:{texture:\"challengeroulette:entity/" + (alt ? "verity_alt" : "verity")
            + "\"},CustomName:\"" + name + "\",CustomNameVisible:1b,hide_description:1b}";
    }

    private static String verityName(boolean alt) {
        String name = alt ? NAME_VERITY_ALT : NAME_VERITY;
        return "{profile:\"Verity\",CustomName:\"" + name + "\",CustomNameVisible:1b,hide_description:1b}";
    }

    private static int countNamed(ServerLevel level, AABB box, String name) {
        return level.getEntitiesOfClass(LivingEntity.class, box, e -> named(e, name)).size();
    }

    private static String ownedTag(String nbt) {
        return nbt.substring(0, nbt.length() - 1) + ",Tags:[\"challenge_roulette_owned\"]}";
    }

    // Önce skin dosyasıyla, olmazsa oyuncu adıyla mannequin doğurur
    private static boolean tryMannequin(MinecraftServer server, ServerLevel level, String execAt, String coords,
                                        String nbtTex, String nbtName, String expect, AABB box) {
        int before = countNamed(level, box, expect);
        String base = "execute at " + execAt + " run summon minecraft:mannequin " + coords + " ";
        ChallengeEngine.run(server, base + ownedTag(nbtTex));
        if (countNamed(level, box, expect) > before) return true;
        ChallengeEngine.run(server, base + ownedTag(nbtName));
        return countNamed(level, box, expect) > before;
    }

    private static boolean isType(net.minecraft.world.entity.Entity e, String path) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals(path);
    }

    private static boolean named(LivingEntity e, String name) {
        return !(e instanceof ServerPlayer) && e.getName().getString().equals(name);
    }

    // Mannequin / canlıyı oyuncuya doğru yürüt (basit takip: zıplama dahil, yol bulma yok)
    private static void steer(LivingEntity e, ServerPlayer p, double speed, double stopDist, boolean away) {
        double dx = p.getX() - e.getX(), dz = p.getZ() - e.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 0.001) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        e.setYRot(yaw);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        Vec3 v = e.getDeltaMovement();
        if (away) {
            double vy = (e.horizontalCollision && e.onGround()) ? 0.42 : v.y;
            e.setDeltaMovement(-dx / dist * speed, vy, -dz / dist * speed);
        } else if (dist > stopDist) {
            double vy = (e.horizontalCollision && e.onGround()) ? 0.42 : v.y;
            e.setDeltaMovement(dx / dist * speed, vy, dz / dist * speed);
        }
    }

    // 9 - Wuzi: oyuncuya 10 blok yaklaşan koyun 1.5 saniye partikül çıkarır, sonra Milyo olur
    private static void convertSheep(MinecraftServer server, ServerPlayer p, int now) {
        if (milyoBroken || !(p.level() instanceof ServerLevel level)) return;
        for (Mob sheep : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(10.0), m -> isType(m, "sheep"))) {
            UUID sid = sheep.getUUID();
            Integer start = transforming.get(sid);
            if (start == null) {
                transforming.put(sid, now);
                continue;
            }
            String su = sheep.getStringUUID();
            if (now % 2 == 0) {
                ChallengeEngine.run(server, "execute at " + su + " run particle minecraft:poof ~ ~0.8 ~ 0.3 0.5 0.3 0.05 12 force");
            }
            if (now - start >= 30) {
                transforming.remove(sid);
                boolean made = tryMannequin(server, level, su, "~ ~ ~", MILYO_TEX, MILYO_NBT, NAME_MILYO,
                    sheep.getBoundingBox().inflate(1.5));
                if (!made) {
                    milyoBroken = true;
                    ChallengeEngine.broadcast(server, "Milyo oluşturulamadı (mannequin komutu çalışmadı).");
                    return;
                }
                ChallengeEngine.run(server, "execute at " + su + " run particle minecraft:cloud ~ ~1 ~ 0.4 0.6 0.4 0.1 30 force");
                sheep.discard();
            }
        }
    }

    private static void milyoTick(MinecraftServer server, ServerPlayer p, int now) {
        if (!(p.level() instanceof ServerLevel level)) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48.0), x -> named(x, NAME_MILYO))) {
            steer(e, p, 0.30, 0.8, false);
            if (e.distanceTo(p) < 1.7 && !p.isPassenger() && !seatUntil.containsKey(p.getUUID())
                && now >= seatCooldown.getOrDefault(p.getUUID(), 0)) {
                startSeat(server, p, now);
            }
        }
        seatTick(server, p, now);
    }

    // Milyo için gerçek, geçici observer saati + yapışkan piston + end rod düzeneği.
    // Önceden bulunan blok durumları saklanır ve makine bitince aynen geri yüklenir.
    private static void startSeat(MinecraftServer server, ServerPlayer p, int now) {
        UUID id = p.getUUID();
        ServerLevel level = (ServerLevel) p.level();
        BlockPos origin = p.blockPosition();
        Map<BlockPos, BlockState> old = new HashMap<>();
        BlockPos[] positions = new BlockPos[] {
            origin.offset(1, 0, 0), origin.offset(2, 0, 0),
            origin.offset(3, 0, 0), origin.offset(4, 0, 0)
        };
        for (BlockPos pos : positions) old.put(pos.immutable(), level.getBlockState(pos));
        seatBlocks.put(id, old);
        seatLevels.put(id, level);
        seatUntil.put(id, now + 200);
        seatCooldown.put(id, now + 800);

        ChallengeEngine.run(server, "execute at " + p.getStringUUID() + " run setblock ~1 ~ ~ minecraft:observer[facing=east]");
        ChallengeEngine.run(server, "execute at " + p.getStringUUID() + " run setblock ~2 ~ ~ minecraft:observer[facing=west]");
        ChallengeEngine.run(server, "execute at " + p.getStringUUID() + " run setblock ~3 ~ ~ minecraft:sticky_piston[facing=east]");
        ChallengeEngine.run(server, "execute at " + p.getStringUUID() + " run setblock ~4 ~ ~ minecraft:end_rod[facing=east]");
        ChallengeEngine.run(server, "execute at " + p.getStringUUID() + " run summon minecraft:oak_boat ~5 ~1 ~ {CustomName:\"cr_milyo_boat\",Tags:[\"challenge_roulette_owned\"]}");
        ChallengeEngine.run(server, "ride " + p.getStringUUID() + " mount @e[type=minecraft:oak_boat,name=cr_milyo_boat,distance=..8,sort=nearest,limit=1]");
        ChallengeEngine.broadcast(server, "Milyo seni observer saatli piston makinesine oturttu!");
    }

    private static void restoreSeat(UUID id) {
        Map<BlockPos, BlockState> old = seatBlocks.remove(id);
        ServerLevel level = seatLevels.remove(id);
        if (old != null && level != null) {
            for (Map.Entry<BlockPos, BlockState> entry : old.entrySet())
                level.setBlock(entry.getKey(), entry.getValue(), 3);
        }
    }

    private static void seatTick(MinecraftServer server, ServerPlayer p, int now) {
        UUID id = p.getUUID();
        Integer until = seatUntil.get(id);
        if (until == null) return;
        if (now >= until || !p.isAlive()) {
            ChallengeEngine.run(server, "kill @e[type=minecraft:oak_boat,name=cr_milyo_boat,distance=..12]");
            seatUntil.remove(id);
            restoreSeat(id);
            return;
        }
        // Oyuncu tekneye binemediyse (ör. sunucu gecikmesi), tekrar binmeyi dene.
        if (!p.isPassenger() && now % 10 == 0) {
            ChallengeEngine.run(server, "ride " + p.getStringUUID() + " mount @e[type=minecraft:oak_boat,name=cr_milyo_boat,distance=..8,sort=nearest,limit=1]");
        }
    }

    // 11 - Pugo: Verity (mannequin) oyuncunun 2 blok yakınında takip eder, saldırmaz.
    // Uzaklaşırsa ışınlanır; oyuncu başka boyuta geçince yeni Verity'ler yanında doğar.
    private static void verityTick(MinecraftServer server, ServerPlayer p, int now) {
        if (!(p.level() instanceof ServerLevel level)) return;
        List<LivingEntity> vs = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48.0), x -> isVerity(x))) {
            UUID owner = verityOwner.get(e.getUUID());
            if (owner == null) {
                owner = p.getUUID();
                verityOwner.put(e.getUUID(), owner);
            }
            if (owner.equals(p.getUUID())) vs.add(e);
        }
        for (LivingEntity e : vs) {
            double dx = p.getX() - e.getX(), dz = p.getZ() - e.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 14.0 || Math.abs(p.getY() - e.getY()) > 8.0) {
                e.setPos(p.getX() + RNG.nextDouble() * 3 - 1.5, p.getY(), p.getZ() + RNG.nextDouble() * 3 - 1.5);
            } else if (dist < 1.2) {
                steer(e, p, 0.15, 0.0, true);
            } else {
                steer(e, p, 0.28, 2.0, false);
            }
        }
        if (!verityBroken && vs.size() < 5 && now % 4 == 0) {
            double ox = (RNG.nextDouble() * 2 - 1) * 3, oz = (RNG.nextDouble() * 2 - 1) * 3;
            if (Math.abs(ox) < 1.5) ox = ox < 0 ? -1.5 : 1.5;
            boolean alt = vs.size() >= 4 && vs.stream().noneMatch(e -> e.getName().getString().equals(NAME_VERITY_ALT));
            String coords = String.format(Locale.ROOT, "~%.1f ~ ~%.1f", ox, oz);
            boolean okSpawn = tryMannequin(server, level, p.getStringUUID(), coords, verityTex(alt), verityName(alt),
                alt ? NAME_VERITY_ALT : NAME_VERITY, p.getBoundingBox().inflate(48.0));
            if (okSpawn) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8.0), x -> isVerity(x))) {
                    verityOwner.putIfAbsent(e.getUUID(), p.getUUID());
                }
            }
            if (!okSpawn) {
                verityBroken = true;
                ChallengeEngine.broadcast(server, "Verity oluşturulamadı (mannequin komutu çalışmadı).");
            }
        }
    }

    // 14 - DioWind: açlık 10'dan 7'ye (3 çubuk) düşünce yarım kalp (1 can) azalır; altın elma 5 kalp geri verir
    private static void hunger(MinecraftServer server, ServerPlayer p, int now) {
        DState s = dstates.computeIfAbsent(p.getUUID(), k -> new DState());
        int food = p.getFoodData().getFoodLevel();
        boolean changed = false;
        if (s.ref < 0 || food > s.ref) {
            s.ref = food;
        } else if (s.ref - food >= 6) {
            s.ref = food;
            if (s.maxHp > 2) { s.maxHp -= 1; changed = true; }
        }
        boolean using = p.isUsingItem() && (p.getUseItem().is(Items.GOLDEN_APPLE) || p.getUseItem().is(Items.ENCHANTED_GOLDEN_APPLE));
        int count = countItem(p, Items.GOLDEN_APPLE) + countItem(p, Items.ENCHANTED_GOLDEN_APPLE);
        if (s.lastUsing && !using && count < s.lastGapples) {
            s.maxHp = Math.min(20, s.maxHp + 10);
            changed = true;
        }
        s.lastUsing = using;
        s.lastGapples = count;
        if (changed || now % 100 == 0) {
            ChallengeEngine.run(server, "attribute " + p.getStringUUID() + " minecraft:max_health base set " + s.maxHp);
        }
    }

    // 22 - LucaFlaat_: düşman ve nötr moblar oyuncuyu hedef alır
    private static void angerMobs(ServerPlayer p) {
        if (!p.isAlive() || !(p.level() instanceof ServerLevel level)) return;
        for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32.0))) {
            if (isVerity(m)) continue;
            if (m instanceof Enemy || m instanceof NeutralMob) m.setTarget(p);
        }
    }

    // 30 - Elytraxx: köylüler Elytraxx, zombi köylüler Yusabakal olur; eşya ister, atmazsan bıçaklar
    private static String npcNbt(String tex, String name, boolean useTexture) {
        String prof = useTexture ? "{texture:\"challengeroulette:entity/" + tex + "\"}" : "\"" + name + "\"";
        return "{profile:" + prof + ",CustomName:\"" + name + "\",CustomNameVisible:1b,hide_description:1b}";
    }

    // Komut başarılı olursa true (örn. "execute if entity ..." koşulu doğruysa)
    private static boolean testCommand(MinecraftServer server, String cmd) {
        try {
            return server.getCommands().getDispatcher().execute(cmd, server.createCommandSourceStack().withSuppressedOutput()) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static void convertVillagers(MinecraftServer server, ServerPlayer p, int now) {
        if (elyBroken || !(p.level() instanceof ServerLevel level)) return;
        for (Mob v : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(10.0),
                m -> isType(m, "villager") && !m.isBaby())) {
            UUID sid = v.getUUID();
            Integer start = transforming.get(sid);
            if (start == null) {
                transforming.put(sid, now);
                continue;
            }
            String su = v.getStringUUID();
            if (now % 2 == 0) {
                ChallengeEngine.run(server, "execute at " + su + " run particle minecraft:poof ~ ~0.8 ~ 0.3 0.5 0.3 0.05 12 force");
            }
            if (now - start >= 30) {
                transforming.remove(sid);
                boolean nitwit = testCommand(server, "execute as " + su
                    + " if entity @s[nbt={VillagerData:{profession:\"minecraft:nitwit\"}}]");
                String name = nitwit ? NAME_YUSA : NAME_ELY;
                String tex = nitwit ? "yusabakal" : "elytraxx";
                boolean ok = tryMannequin(server, level, su, "~ ~ ~", npcNbt(tex, name, true), npcNbt(tex, name, false),
                    name, v.getBoundingBox().inflate(2.0));
                if (!ok) {
                    elyBroken = true;
                    ChallengeEngine.broadcast(server, "Köylü karakteri oluşturulamadı (mannequin komutu çalışmadı).");
                    return;
                }
                ChallengeEngine.run(server, "execute at " + su + " run particle minecraft:cloud ~ ~1 ~ 0.4 0.6 0.4 0.1 30 force");
                v.discard();
            }
        }
    }

    private static void villagerTick(MinecraftServer server, ServerPlayer p, int now) {
        if (!(p.level() instanceof ServerLevel level)) return;
        LivingEntity nearest = null;
        double best = 1e9;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48.0),
                x -> named(x, NAME_ELY) || named(x, NAME_YUSA))) {
            steer(e, p, 0.28, 1.0, false);
            double d = e.distanceTo(p);
            if (d < best) {
                best = d;
                nearest = e;
            }
        }
        AskState s = asks.computeIfAbsent(p.getUUID(), k -> new AskState());
        if (s.item != null) {
            if (countItem(p, s.item) < s.startCount) {
                ChallengeEngine.broadcast(server, s.npc + ": Teşekkürler!");
                s.item = null;
                s.cooldown = now + 400;
            } else if (now >= s.until) {
                ChallengeEngine.broadcast(server, s.npc + " seni bıçakladı!");
                ChallengeEngine.run(server, "damage " + p.getStringUUID() + " 4 minecraft:generic");
                s.item = null;
                s.cooldown = now + 300;
            }
        } else if (nearest != null && best < 3.0 && now >= s.cooldown && p.isAlive()) {
            List<Integer> slots = new ArrayList<>();
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                if (!p.getInventory().getItem(i).isEmpty()) slots.add(i);
            }
            if (!slots.isEmpty()) {
                ItemStack st = p.getInventory().getItem(slots.get(RNG.nextInt(slots.size())));
                s.item = st.getItem();
                s.startCount = countItem(p, s.item);
                s.until = now + 200;
                s.npc = nearest.getName().getString();
                ChallengeEngine.broadcast(server, s.npc + ": Bana " + st.getHoverName().getString() + " at, yoksa seni bıçaklarım!");
            }
        }
    }

    // 22 - LucaFlaat_: normal (pasif) moblar da zombi hızında koşup vurur
    private static void chasePassives(MinecraftServer server, ServerPlayer p, int now) {
        if (!p.isAlive() || !(p.level() instanceof ServerLevel level)) return;
        for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24.0))) {
            if (m instanceof Enemy || m instanceof NeutralMob || isVerity(m)) continue;
            steer(m, p, 0.23, 1.0, false);
            if (m.distanceTo(p) < 1.6 && (now + m.getId()) % 20 == 0) {
                ChallengeEngine.run(server, "damage " + p.getStringUUID() + " 3 minecraft:generic");
            }
        }
    }

    // 17 - KöfteQ: altın zırh giysen de piglinler saldırır
    private static void angerPiglins(ServerPlayer p) {
        if (!p.isAlive() || !(p.level() instanceof ServerLevel level)) return;
        for (Mob pg : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32.0), m -> isType(m, "piglin"))) {
            Brain<?> brain = pg.getBrain();
            brain.setMemory(MemoryModuleType.ATTACK_TARGET, p);
            brain.setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, p.getUUID(), 600L);
        }
    }

    // 21 - Freaksting
    private static void deleteRandomItem(MinecraftServer server, ServerPlayer p) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (!p.getInventory().getItem(i).isEmpty()) slots.add(i);
        }
        if (slots.isEmpty()) return;
        int i = slots.get(RNG.nextInt(slots.size()));
        String name = p.getInventory().getItem(i).getHoverName().getString();
        p.getInventory().setItem(i, ItemStack.EMPTY);
        ChallengeEngine.broadcast(server, "5 kalp hasar aldın, envanterinden bir eşya silindi: " + name);
    }

    // Yasaklı şey denenince oyuncuya kırmızı titreyen uyarı gönderir (en fazla 1,5 saniyede bir)
    public static void warn(ServerPlayer p, String text) {
        MinecraftServer server = p.level().getServer();
        if (server == null) return;
        int now = server.getTickCount();
        Integer last = lastHint.get(p.getUUID());
        if (last != null && now - last < 30) return;
        lastHint.put(p.getUUID(), now);
        if (ServerPlayNetworking.canSend(p, WarnPayload.TYPE)) ServerPlayNetworking.send(p, new WarnPayload(text));
    }

    private static void hint(MinecraftServer server, ServerPlayer p, String text, int now) {
        warn(p, text);
    }

    private static InteractionResult axeCheck(Player player, boolean client, InteractionHand hand) {
        if (!ChallengeEngine.isActive(28) || !player.getItemInHand(hand).is(ItemTags.AXES)) return InteractionResult.PASS;
        if (!client && player instanceof ServerPlayer sp) warn(sp, "Balta kullanamazsın!");
        return InteractionResult.FAIL;
    }

    // Et ve balık ürünleri (vejetaryen yiyemez): çiğ/pişmiş et, balık, çürük et, tavşan yahnisi
    private static final Set<String> MEATS = Set.of(
        "beef", "cooked_beef", "porkchop", "cooked_porkchop", "chicken", "cooked_chicken",
        "mutton", "cooked_mutton", "rabbit", "cooked_rabbit", "cod", "cooked_cod",
        "salmon", "cooked_salmon", "tropical_fish", "pufferfish", "rotten_flesh", "rabbit_stew");

    private static boolean isMeat(String path) {
        return MEATS.contains(path);
    }

    private static boolean isCooked(Item item) {
        return BuiltInRegistries.ITEM.wrapAsHolder(item).is(COOKED_TAG);
    }

    // 19 - Mexrt (kalkan) ve 28 - Atleeth (balta): her yerden tamamen silinir
    private static boolean banned(ItemStack st, boolean shield, boolean axe) {
        if (st.isEmpty()) return false;
        return (shield && st.is(Items.SHIELD)) || (axe && st.is(ItemTags.AXES));
    }

    private static void purge(ServerPlayer p, boolean shield, boolean axe) {
        if (banned(p.containerMenu.getCarried(), shield, axe)) p.containerMenu.setCarried(ItemStack.EMPTY);
        for (Slot slot : p.containerMenu.slots) {
            if (banned(slot.getItem(), shield, axe)) slot.set(ItemStack.EMPTY);
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (banned(p.getInventory().getItem(i), shield, axe)) p.getInventory().setItem(i, ItemStack.EMPTY);
        }
    }

    // /challenge reset: challenge'ların bıraktığı izleri temizler
    public static void cleanup(MinecraftServer server) {
        // Yalnızca bu moda ait etiketli varlıkları kaldır; aynı isimdeki oyuncu yapıları korunur.
        ChallengeEngine.run(server, "kill @e[tag=challenge_roulette_owned]");
        // Onceki surumlerde tag almadan dogmus challenge mannequin'lerini de temizle.
        ChallengeEngine.run(server, "kill @e[type=minecraft:mannequin,name=Milyo]");
        ChallengeEngine.run(server, "kill @e[type=minecraft:mannequin,name=Verity]");
        ChallengeEngine.run(server, "kill @e[type=minecraft:mannequin,name=\"Verity \"]");
        ChallengeEngine.run(server, "kill @e[type=minecraft:mannequin,name=Elytraxx]");
        ChallengeEngine.run(server, "kill @e[type=minecraft:mannequin,name=Yusabakal]");
        ChallengeEngine.run(server, "kill @e[type=minecraft:armor_stand,name=cr_seat]");
        // Reset, süreli challenge bitmiş olsa bile kalıcı attribute değişikliklerini geri alır.
        ChallengeEngine.run(server, "attribute @a minecraft:scale base set 1");
        ChallengeEngine.run(server, "attribute @a minecraft:max_health base set 20");
        ChallengeEngine.run(server, "effect clear @a minecraft:blindness");
    }

    // Hafif kozmetik parçacıklar: yalnızca 2 saniyede bir, düşük sayıda üretilir.
    // Oynanışı değiştirmez; aktif challenge'ların görsel kimliğini güçlendirir.
    private static void cosmeticTick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive()) continue;
            String at = "execute at " + p.getStringUUID() + " run particle ";
            if (ChallengeEngine.isActive(2))
                ChallengeEngine.run(server, at + "minecraft:happy_villager ~ ~1 ~ 0.35 0.45 0.35 0.01 3 force");
            if (ChallengeEngine.isActive(7) && p.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS))
                ChallengeEngine.run(server, at + "minecraft:soul ~ ~1 ~ 0.3 0.45 0.3 0.015 4 force");
            if (ChallengeEngine.isActive(9))
                ChallengeEngine.run(server, at + "minecraft:note ~ ~1.1 ~ 0.35 0.45 0.35 0.01 2 force");
            if (ChallengeEngine.isActive(11))
                ChallengeEngine.run(server, at + "minecraft:end_rod ~ ~1 ~ 0.45 0.5 0.45 0.01 3 force");
            if (ChallengeEngine.isActive(13) && p.isInWater())
                ChallengeEngine.run(server, at + "minecraft:bubble ~ ~0.8 ~ 0.35 0.35 0.35 0.02 5 force");
            if (ChallengeEngine.isActive(14) && p.getFoodData().getFoodLevel() <= 7)
                ChallengeEngine.run(server, at + "minecraft:flame ~ ~1 ~ 0.25 0.35 0.25 0.005 3 force");
            if (ChallengeEngine.isActive(15))
                ChallengeEngine.run(server, at + "minecraft:enchant ~ ~1 ~ 0.35 0.5 0.35 0.1 5 force");
            if (ChallengeEngine.isActive(22))
                ChallengeEngine.run(server, at + "minecraft:angry_villager ~ ~1.8 ~ 0.4 0.3 0.4 0.01 2 force");
            if (ChallengeEngine.isActive(29))
                ChallengeEngine.run(server, at + "minecraft:falling_dust{block_state:{Name:\"minecraft:gravel\"}} ~ ~1 ~ 0.35 0.45 0.35 0.01 3 force");
        }
    }

    // Her tick
    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (ChallengeEngine.active.isEmpty() && cleans.isEmpty()) return;
        if (now % 40 == 0) cosmeticTick(server);
        boolean animating = ChallengeEngine.spinTick >= 0 || ChallengeEngine.cardTick >= 0; // çark/kart sırasında ağır işler durur

        if (ChallengeEngine.isActive(6)) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isAlive() || !p.onGround()) continue;
                BlockState below = p.level().getBlockState(p.blockPosition().below());
                if (below.is(Blocks.DIRT)) ChallengeEngine.run(server, "kill " + p.getStringUUID());
            }
        }

        if (ChallengeEngine.isActive(2) && now % 20 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) greenTouch(server, p);
        }

        if (ChallengeEngine.isActive(3)) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                int[] m = mining.get(p.getUUID());
                if (m == null) continue;
                if (now > m[1] || !p.isAlive()) { mining.remove(p.getUUID()); continue; }
                if ((now - m[0]) % 20 == 10) damage(server, p);
            }
        }

        boolean sweepLogs = ChallengeEngine.isActive(4), sweepLeaves = ChallengeEngine.isActive(18);
        if ((sweepLogs || sweepLeaves) && !animating && now % 2 == 0) sweep(server, sweepLogs, sweepLeaves);

        // 13 - Sagoo: suya girersen saniyede yarım kalp hasar
        if (ChallengeEngine.isActive(13) && now % 20 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.isAlive() && p.isInWater()) damage(server, p);
            }
        }

        // 15 - Yuser: boy 3 blok (ölçek ChallengeEngine.heightScale, /challenge boy <değer> ile ayarlanır)
        if (ChallengeEngine.isActive(15) && now % 100 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                ChallengeEngine.run(server, "attribute " + p.getStringUUID() + " minecraft:scale base set " + ChallengeEngine.heightScale);
            }
        }

        // 19 - Mexrt: kalkan, 28 - Atleeth: balta -> envanterden ve craft sonucundan silinir
        boolean noShield = ChallengeEngine.isActive(19), noAxe = ChallengeEngine.isActive(28);
        if (noShield || noAxe) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (noShield && p.isUsingItem() && p.getUseItem().is(Items.SHIELD)) {
                    p.stopUsingItem();
                    hint(server, p, "Kalkan kullanamazsın!", now);
                }
                purge(p, noShield, noAxe);
            }
        }
        if (ChallengeEngine.isActive(7)) blindness(server, now);

        // 9 - Wuzi (Milyo koyunları)
        if (ChallengeEngine.isActive(9) && !animating) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                convertSheep(server, p, now);
                milyoTick(server, p, now);
            }
        }

        // 30 - Elytraxx (köylüler)
        if (ChallengeEngine.isActive(30) && !animating) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                convertVillagers(server, p, now);
                villagerTick(server, p, now);
            }
        }

        // 11 - Pugo (Verity)
        if (ChallengeEngine.isActive(11) && !animating && now % 2 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) verityTick(server, p, now);
        }

        // 14 - DioWind
        if (ChallengeEngine.isActive(14) && now % 5 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) hunger(server, p, now);
        }

        // 22 - LucaFlaat_
        if (ChallengeEngine.isActive(22) && !animating) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (now % 20 == 0) angerMobs(p);
                if (now % 4 == 0) chasePassives(server, p, now);
            }
        }

        // 17 - KöfteQ
        if (ChallengeEngine.isActive(17) && now % 5 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) angerPiglins(p);
        }

        // 16 - Fotrix
        if (ChallengeEngine.isActive(16) && now % 2 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) lookGrass(p);
        }

        // 27 - ItzRealKagan
        if (ChallengeEngine.isActive(27) && !animating && now % 3 == 0) lavaSweep(server);

        // 29 - Leah: yerçekimi bloklarına dokunma
        if (ChallengeEngine.isActive(29) && now % 20 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) gravityTouch(server, p);
        }

        // 24 - Walther White: maden bloğuna dokunursan ölürsün
        if (ChallengeEngine.isActive(24) && now % 4 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.isAlive() && touches(p, 0.05, (lv, pos, st) -> isOre(st))) {
                    ChallengeEngine.run(server, "kill " + p.getStringUUID());
                }
            }
        }

        // 23 - BnPink (vejetaryen) ve 25 - Arednell (cooked etiketi)
        boolean vegan = ChallengeEngine.isActive(23), noCooked = ChallengeEngine.isActive(25);
        if (vegan || noCooked) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isUsingItem()) continue;
                ItemStack u = p.getUseItem();
                if (!u.has(DataComponents.FOOD)) continue;
                String path = BuiltInRegistries.ITEM.getKey(u.getItem()).getPath();
                if (noCooked && isCooked(u.getItem())) {
                    p.stopUsingItem();
                    hint(server, p, "Pişmiş hiçbir şeyi yiyemezsin", now);
                } else if (vegan && isMeat(path)) {
                    p.stopUsingItem();
                    hint(server, p, "Vejetaryensin: et ve balık yiyemezsin", now);
                }
            }
        }

        Iterator<Clean> it = cleans.iterator();
        while (it.hasNext()) {
            Clean c = it.next();
            cleanFood(c.level, c.x, c.y, c.z);
            if (--c.ttl <= 0) it.remove();
        }
    }

    private Rules() {}
}
