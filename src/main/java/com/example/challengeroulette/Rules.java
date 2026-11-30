package com.example.challengeroulette;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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
    private static final Map<UUID, Float> damageAcc = new HashMap<>();
    private static final Map<UUID, Integer> lastHint = new HashMap<>();
    private static final Set<String> COOKED_EXTRA = Set.of("baked_potato", "bread", "cookie", "pumpkin_pie",
        "mushroom_stew", "rabbit_stew", "beetroot_soup", "suspicious_stew", "dried_kelp");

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
    private static final int RADIUS = 10, PER_TICK = 6;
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

    public static void reset() {
        cleans.clear();
        mining.clear();
        bstates.clear();
        lastRandomSpawn = -100;
        damageAcc.clear();
        lastHint.clear();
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
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
            ChallengeEngine.isActive(28) && player.getItemInHand(hand).is(ItemTags.AXES)
                ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
            ChallengeEngine.isActive(28) && player.getItemInHand(hand).is(ItemTags.AXES)
                ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
            ChallengeEngine.isActive(28) && player.getItemInHand(hand).is(ItemTags.AXES)
                ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static void damage(MinecraftServer server, ServerPlayer p) {
        ChallengeEngine.run(server, "damage " + p.getStringUUID() + " 1 minecraft:generic");
    }

    // 1 - NexaCore: chat'e yazılan mob yanında doğar
    private static void onChat(String text, ServerPlayer sender) {
        if (!ChallengeEngine.isActive(1)) return;
        MinecraftServer server = sender.level().getServer();
        if (server == null) return;
        Identifier id = Identifier.tryParse(text.trim().toLowerCase(Locale.ROOT).replace(' ', '_'));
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
        return randomPool.isEmpty() ? null : randomPool.get(RNG.nextInt(randomPool.size()));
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

    // 29 - Leah: yerçekimine kapılan bloklara (kum, çakıl, beton tozu, örs...) dokunursan hasar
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
    private static int countMilk(ServerPlayer p) {
        int c = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(Items.MILK_BUCKET)) c += st.getCount();
        }
        return c;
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

    // 23 / 25: ekranın altında kısa uyarı (en fazla 3 saniyede bir)
    private static void hint(MinecraftServer server, ServerPlayer p, String text, int now) {
        Integer last = lastHint.get(p.getUUID());
        if (last != null && now - last < 60) return;
        lastHint.put(p.getUUID(), now);
        ChallengeEngine.run(server, "title " + p.getStringUUID() + " actionbar {\"text\":\"" + text + "\"}");
    }

    private static boolean isCooked(String path) {
        return path.startsWith("cooked_") || COOKED_EXTRA.contains(path);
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

    // Her tick
    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();

        if (ChallengeEngine.isActive(6)) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isAlive() || !p.onGround()) continue;
                BlockState feet = p.level().getBlockState(p.blockPosition());
                BlockState below = p.level().getBlockState(p.blockPosition().below());
                boolean dirt = below.is(BlockTags.DIRT) || below.is(Blocks.FARMLAND) || below.is(Blocks.DIRT_PATH)
                    || feet.is(Blocks.FARMLAND) || feet.is(Blocks.DIRT_PATH);
                if (dirt) ChallengeEngine.run(server, "kill " + p.getStringUUID());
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
        if (sweepLogs || sweepLeaves) sweep(server, sweepLogs, sweepLeaves);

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
                if (noShield && p.isUsingItem() && p.getUseItem().is(Items.SHIELD)) p.stopUsingItem();
                purge(p, noShield, noAxe);
            }
        }
        if (ChallengeEngine.isActive(7)) blindness(server, now);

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

        // 23 - BnPink (vegan) ve 25 - Arednell (pişmiş yok)
        boolean vegan = ChallengeEngine.isActive(23), noCooked = ChallengeEngine.isActive(25);
        if (vegan || noCooked) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!p.isUsingItem()) continue;
                ItemStack u = p.getUseItem();
                if (!u.has(DataComponents.FOOD)) continue;
                String path = BuiltInRegistries.ITEM.getKey(u.getItem()).getPath();
                if (noCooked && isCooked(path)) {
                    p.stopUsingItem();
                    hint(server, p, "Pişmiş hiçbir şeyi yiyemezsin", now);
                } else if (vegan && !(u.is(Items.APPLE) || u.is(Items.CARROT) || u.is(Items.BREAD))) {
                    p.stopUsingItem();
                    hint(server, p, "Vegansın: sadece elma, havuç ve ekmek yiyebilirsin", now);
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
