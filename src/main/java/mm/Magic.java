package mm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.Heightmap;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Hand;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public class Magic {
    public record Data(int school, int level, int xp, int mana, int sel) {
        public Data with(int newMana) {
            return new Data(school, level, xp, newMana, sel);
        }
    }

    public static final Data NONE = new Data(-1, 1, 0, 100, 1);
    static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.fieldOf("school").forGetter(Data::school),
        Codec.INT.fieldOf("level").forGetter(Data::level),
        Codec.INT.fieldOf("xp").forGetter(Data::xp),
        Codec.INT.fieldOf("mana").forGetter(Data::mana),
        Codec.INT.fieldOf("sel").forGetter(Data::sel)).apply(i, Data::new));
    static final PacketCodec<RegistryByteBuf, Data> PACKET = PacketCodec.tuple(
        PacketCodecs.VAR_INT, Data::school, PacketCodecs.VAR_INT, Data::level, PacketCodecs.VAR_INT, Data::xp,
        PacketCodecs.VAR_INT, Data::mana, PacketCodecs.VAR_INT, Data::sel, Data::new);
    public static AttachmentType<Data> DATA;
    static final Map<UUID, Long> COOLDOWN = new HashMap<>();
    static int clock;

    static void init() {
        DATA = AttachmentRegistry.create(Mod.id("magic"), b -> b.persistent(CODEC).copyOnDeath().syncWith(PACKET, AttachmentSyncPredicate.targetOnly()));
    }

    public static int maxMana(int level) {
        return 100 + level * 20;
    }

    public static int need(int level) {
        return level * 60;
    }

    public static int cost(int level) {
        return 6 + level * 5;
    }

    static Data get(ServerPlayerEntity p) {
        return p.getAttachedOrElse(DATA, NONE);
    }

    static void tick(MinecraftServer server) {
        if (++clock % 10 != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Data d = get(p);
            if (d.school() >= 0 && d.mana() < maxMana(d.level())) p.setAttached(DATA, d.with(Math.min(maxMana(d.level()), d.mana() + 2 + d.level())));
        }
    }

    static void death(LivingEntity victim, DamageSource source) {
        if (victim instanceof MinionEntity m && m.owner != null) return;
        Entity a = source.getAttacker();
        ServerPlayerEntity p = a instanceof ServerPlayerEntity s ? s : null;
        if (a instanceof MinionEntity m && m.owner != null) p = ((ServerWorld) m.getEntityWorld()).getServer().getPlayerManager().getPlayer(m.owner);
        if (p != null) addXp(p, victim instanceof BossEntity b ? b.reward() : Math.max(1, (int) victim.getMaxHealth()));
    }

    static void addXp(ServerPlayerEntity p, int amount) {
        Data d = get(p);
        if (d.school() < 0) return;
        int level = d.level();
        int xp = d.xp() + amount;
        int mana = d.mana();
        int sel = d.sel();
        while (level < 11 && xp >= need(level)) {
            xp -= need(level);
            level++;
            mana = maxMana(level);
            sel = level;
            p.sendMessage(Text.translatable("msg.magicschools.level", level), true);
            p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1f, 1f);
        }
        if (level >= 11) xp = 0;
        p.setAttached(DATA, new Data(d.school(), level, xp, mana, sel));
    }

    static void act(ServerPlayerEntity p, int kind, int val) {
        Data d = get(p);
        if (kind == 0 && d.school() < 0 && val >= 0 && val < 5) p.setAttached(DATA, new Data(val, 1, 0, maxMana(1), 1));
        if (kind == 2 && val >= 1 && val <= d.level()) p.setAttached(DATA, new Data(d.school(), d.level(), d.xp(), d.mana(), val));
        if (kind == 1) cast(p);
    }

    static void cast(ServerPlayerEntity p) {
        Data d = get(p);
        if (d.school() < 0 || !p.isAlive() || p.isSpectator()) return;
        int level = Math.max(1, Math.min(d.sel(), d.level()));
        long now = System.currentTimeMillis();
        if (now < COOLDOWN.getOrDefault(p.getUuid(), 0L)) return;
        if (d.mana() < cost(level)) {
            p.sendMessage(Text.translatable("msg.magicschools.mana"), true);
            return;
        }
        if (level == 11 && Crater.busy()) {
            p.sendMessage(Text.translatable("msg.magicschools.busy"), true);
            return;
        }
        p.setAttached(DATA, d.with(d.mana() - cost(level)));
        COOLDOWN.put(p.getUuid(), now + 300 + level * 250L);
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.PLAYERS, 1f, 1.6f - level * 0.08f);
        if (level == 11) doom(w, p, d.school());
        if (d.school() == 4) {
            summon(w, p, level);
            return;
        }
        int school = d.school();
        Vec3d look = p.getRotationVector();
        Vec3d from = p.getEyePos().add(look.multiply(1.2 + size(level)));
        boolean grief = p.canModifyBlocks();
        if (level == 11) return;
        if (school == 0 && level >= 8) {
            Vec3d target = w.raycast(new RaycastContext(p.getEyePos(), p.getEyePos().add(look.multiply(64)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p)).getPos();
            SpellEntity.launch(w, p, level, target, grief);
            p.swingHand(Hand.MAIN_HAND, true);
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * i / 24;
                w.spawnParticles(ParticleTypes.FLAME, p.getX() + Math.cos(a) * 2, p.getY() + 0.1, p.getZ() + Math.sin(a) * 2, 2, 0.05, 0.3, 0.05, 0.02);
            }
        } else if (level == 10 && school != 2) {
            Vec3d target = w.raycast(new RaycastContext(p.getEyePos(), p.getEyePos().add(look.multiply(64)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p)).getPos();
            Vec3d start = target.add(school == 3 ? 0 : -10, 30, school == 3 ? 0 : -6);
            SpellEntity.shoot(w, p, school, level, start, target.subtract(start), grief);
        } else if (school == 0 && level == 6 || school == 2 && level == 6) {
            for (int i = -2; i <= 2; i++) {
                if (school == 0 && Math.abs(i) == 2) continue;
                SpellEntity.shoot(w, p, school, level, from, look.rotateY(i * 0.14f), grief);
            }
        } else if (school == 1 && (level == 8 || level == 9)) {
            for (int i = 0; i < 3; i++) SpellEntity.shoot(w, p, school, level, from.add(look.multiply(i * 2.6)).add(0, i * 0.8, 0), look, grief);
        } else {
            SpellEntity.shoot(w, p, school, level, from, look, grief);
        }
    }

    static void doom(ServerWorld w, ServerPlayerEntity p, int school) {
        Vec3d eye = p.getEyePos();
        var hit = w.raycast(new RaycastContext(eye, eye.add(p.getRotationVector().multiply(128)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        Vec3d target = hit.getPos();
        if (hit.getType() == HitResult.Type.MISS) target = new Vec3d(target.x, w.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(target.x), (int) Math.floor(target.z)), target.z);
        for (var effect : List.of(StatusEffects.SLOW_FALLING, StatusEffects.RESISTANCE, StatusEffects.FIRE_RESISTANCE, StatusEffects.WATER_BREATHING)) {
            p.addStatusEffect(new StatusEffectInstance(effect, 12000, 4));
        }
        Vec3d start = target.add(-20, 60, -12);
        SpellEntity.shoot(w, p, school, 11, start, target.subtract(start), p.canModifyBlocks());
    }

    public static float size(int level) {
        return 0.14f + (float) Math.pow(level, 1.6) * 0.065f;
    }

    static void summon(ServerWorld w, ServerPlayerEntity p, int level) {
        Box area = p.getBoundingBox().expand(128);
        for (MinionEntity old : w.getEntitiesByClass(MinionEntity.class, area, m -> p.getUuid().equals(m.owner))) old.discard();
        String[] squads = {"0", "12", "112", "1122", "334", "3334", "33344", "5566", "555666", "555664477", "55556666444777"};
        String squad = squads[level - 1];
        for (int i = 0; i < squad.length(); i++) {
            double a = Math.PI * 2 * i / squad.length();
            Vec3d at = p.getEntityPos().add(Math.cos(a) * 2.5, 0.1, Math.sin(a) * 2.5);
            MinionEntity.spawn(w, at, squad.charAt(i) - '0', 4, p.getUuid(), 1f + level * 0.08f);
        }
    }

    static Object faction(Entity e) {
        if (e instanceof PlayerEntity) return e.getUuid();
        if (e instanceof MinionEntity m) return m.owner != null ? m.owner : "boss";
        if (e instanceof BossEntity) return "boss";
        return null;
    }

    static boolean ally(Entity a, Entity b) {
        if (a == b) return true;
        Object f = faction(a);
        return f != null && f.equals(faction(b));
    }
}
