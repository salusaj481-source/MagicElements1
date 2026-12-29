package mm;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import java.util.ArrayList;
import java.util.List;

public class SpellEntity extends Entity {
    static final TrackedData<Integer> SCHOOL = DataTracker.registerData(SpellEntity.class, TrackedDataHandlerRegistry.INTEGER);
    static final TrackedData<Integer> LEVEL = DataTracker.registerData(SpellEntity.class, TrackedDataHandlerRegistry.INTEGER);
    static final TrackedData<Integer> BLAST = DataTracker.registerData(SpellEntity.class, TrackedDataHandlerRegistry.INTEGER);
    static final int[][] CRATER = {
        {-1, -1, -1, -1, 1, 1, 2, 2, 3, 7},
        {0, 0, 0, 1, 1, 2, 2, 2, 3, 8},
        {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1},
        {-1, -1, -1, -1, -1, 1, 1, 2, 2, 5},
        {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1}};
    private LivingEntity owner;
    private Vec3d dir = Vec3d.ZERO;
    private boolean grief;
    private int life = 90;
    private int pierce;
    private Vec3d target;
    private int volley;

    public SpellEntity(EntityType<? extends SpellEntity> type, World world) {
        super(type, world);
        noClip = true;
    }

    static SpellEntity shoot(ServerWorld w, LivingEntity owner, int school, int level, Vec3d from, Vec3d aim, boolean grief) {
        SpellEntity s = new SpellEntity(Mod.SPELL, w);
        Vec3d n = aim.normalize();
        double speed = school == 3 ? 1.5 : school == 1 ? 1.0 : 1.15;
        s.owner = owner;
        s.grief = grief;
        s.dir = n.multiply(level == 10 ? 0.9 : speed);
        s.pierce = school == 1 && (level == 4 || level == 5) ? 14 : 0;
        s.dataTracker.set(SCHOOL, school);
        s.dataTracker.set(LEVEL, level);
        s.setPosition(from.x, from.y, from.z);
        s.setYaw((float) Math.toDegrees(Math.atan2(-n.x, n.z)));
        s.setPitch((float) Math.toDegrees(-Math.asin(n.y)));
        w.spawnEntity(s);
        return s;
    }

    static void launch(ServerWorld w, LivingEntity owner, int level, Vec3d target, boolean grief) {
        SpellEntity flare = shoot(w, owner, 0, 3, owner.getEyePos().add(0, 1, 0), new Vec3d(0, 1, 0), grief);
        flare.target = target;
        flare.volley = level;
    }

    private void rain(ServerWorld w) {
        w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        w.spawnParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 150, 0.5, 0.5, 0.5, 0.4);
        w.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 2f, 0.5f);
        int count = volley == 8 ? 3 : volley == 9 ? 5 : 1;
        for (int i = 0; i < count; i++) {
            Vec3d hit = count == 1 ? target : target.add(random.nextInt(11) - 5, 0, random.nextInt(11) - 5);
            Vec3d start = hit.add(-10, 30 + i * 6, -6);
            shoot(w, owner, 0, volley, start, hit.subtract(start), grief);
        }
    }

    public int school() {
        return dataTracker.get(SCHOOL);
    }

    public int level() {
        return dataTracker.get(LEVEL);
    }

    public int blast() {
        return dataTracker.get(BLAST);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder b) {
        b.add(SCHOOL, 0);
        b.add(LEVEL, 1);
        b.add(BLAST, 0);
    }

    @Override
    protected void readCustomData(ReadView view) {
    }

    @Override
    protected void writeCustomData(WriteView view) {
    }

    @Override
    public boolean damage(ServerWorld w, DamageSource source, float amount) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getEntityWorld() instanceof ServerWorld w)) return;
        if (blast() > 0) {
            dataTracker.set(BLAST, blast() + 1);
            if (blast() > 14) discard();
            return;
        }
        if (dir.equals(Vec3d.ZERO) || --life < 0) {
            discard();
            return;
        }
        Vec3d from = getEntityPos();
        Vec3d to = from.add(dir);
        if (target != null) {
            trail(w, from);
            setPosition(to.x, to.y, to.z);
            if (life <= 70) {
                rain(w);
                discard();
            }
            return;
        }
        trail(w, from);
        double r = Magic.size(level()) * 0.7;
        for (Entity e : w.getOtherEntities(this, getBoundingBox().stretch(dir).expand(r), x -> x instanceof LivingEntity && x.isAlive() && !Magic.ally(x, owner))) {
            if (pierce > 0 || school() == 2 && level() == 10) {
                hurt(w, (LivingEntity) e);
            } else {
                impact(w, e.getBoundingBox().getCenter());
                return;
            }
        }
        BlockHitResult hit = w.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            if (pierce > 0 && grief) {
                carve(w, hit.getBlockPos(), 1, true);
                pierce--;
            } else {
                if (grief && level() <= 10) carve(w, hit.getBlockPos(), CRATER[school()][level() - 1], false);
                impact(w, hit.getPos());
                return;
            }
        }
        if (school() == 2 && level() == 10) {
            for (Entity e : w.getOtherEntities(this, getBoundingBox().expand(9), x -> x instanceof LivingEntity && !Magic.ally(x, owner))) {
                Vec3d pull = to.subtract(e.getEntityPos()).normalize().multiply(0.18);
                e.addVelocity(pull.x, pull.y + 0.05, pull.z);
                e.velocityDirty = true;
                e.setFrozenTicks(240);
            }
        }
        setPosition(to.x, to.y, to.z);
    }

    private void trail(ServerWorld w, Vec3d at) {
        double r = Magic.size(level()) * 0.8;
        Vec3d f = dir.normalize();
        Vec3d a = f.crossProduct(Math.abs(f.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d b = f.crossProduct(a);
        int arms = 1 + level() / 3;
        for (int i = 0; i < arms; i++) {
            for (int k = 0; k < 3; k++) {
                double t = age + k / 3.0;
                double q = t * 0.8 + i * Math.PI * 2 / arms;
                Vec3d p = at.add(dir.multiply(k / 3.0)).add(a.multiply(Math.cos(q) * r)).add(b.multiply(Math.sin(q) * r));
                w.spawnParticles(Mod.SPARKS[school()], p.x, p.y, p.z, 1, 0, 0, 0, 0.005);
            }
        }
        if (level() >= 5) w.spawnParticles(school() == 0 ? ParticleTypes.LARGE_SMOKE : school() == 2 ? ParticleTypes.SNOWFLAKE : school() == 3 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CLOUD, at.x, at.y, at.z, level(), r / 2, r / 2, r / 2, 0.02);
    }

    private void hurt(ServerWorld w, LivingEntity e) {
        int l = level();
        float amount = 3f + l * 2.6f;
        if (school() == 0 || school() == 3) e.setOnFireFor(3f + l);
        e.damage(w, getDamageSources().indirectMagic(this, owner), owner instanceof PlayerEntity ? amount : amount * 0.6f);
        if (school() == 1) e.addVelocity(0, 0.15 + l * 0.05, 0);
        if (school() == 2) {
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30 + l * 12, l / 4));
            if (l >= 6) e.setFrozenTicks(300);
        }
        if (school() == 4) e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60 + l * 10, 1));
        e.velocityDirty = true;
    }

    private void impact(ServerWorld w, Vec3d at) {
        int l = level();
        double radius = 0.8 + l * 0.65;
        setPosition(at.x, at.y, at.z);
        List<BlockPos> victims = new ArrayList<>();
        for (Entity e : w.getOtherEntities(this, getBoundingBox().expand(radius), x -> x instanceof LivingEntity && x.isAlive() && !Magic.ally(x, owner))) {
            victims.add(e.getBlockPos());
            hurt(w, (LivingEntity) e);
            if (l >= 5) {
                Vec3d push = e.getEntityPos().subtract(at).normalize().multiply(l * 0.09);
                e.addVelocity(push.x, 0.2 + l * 0.04, push.z);
                e.velocityDirty = true;
            }
        }
        if (grief && (school() == 0 || school() == 3)) ignite(w, BlockPos.ofFloored(at), 1 + l / 2, victims);
        epic(w, at, l);
        if (l == 11 && grief && owner instanceof PlayerEntity player) Crater.start(w, BlockPos.ofFloored(at), player, school() == 0 || school() == 3);
        for (int i = 0; i < 12 + l * 6; i++) {
            double q = Math.PI * 2 * i / (12 + l * 6);
            w.spawnParticles(Mod.SPARKS[school()], at.x, at.y + 0.2, at.z, 0, Math.cos(q), 0.05, Math.sin(q), 0.15 + l * 0.04);
        }
        w.spawnParticles(l >= 7 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.POOF, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.3f + l * 0.15f, 1.7f - l * 0.1f);
        if (school() == 3 && l >= 6) {
            for (int i = 0; i < (l >= 10 ? 9 : 1); i++) {
                LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, w);
                bolt.setCosmetic(true);
                bolt.setPosition(at.x + (random.nextDouble() - 0.5) * i, at.y, at.z + (random.nextDouble() - 0.5) * i);
                w.spawnEntity(bolt);
            }
        }
        if (school() == 2 && l >= 7 && grief) {
            BlockPos c = BlockPos.ofFloored(at);
            for (BlockPos p : BlockPos.iterate(c.add(-l / 2, -2, -l / 2), c.add(l / 2, 1, l / 2))) {
                if (w.getBlockState(p).isOf(Blocks.WATER) && allowed(w, p)) w.setBlockState(p, Blocks.ICE.getDefaultState(), 3);
            }
        }
        dataTracker.set(BLAST, 1);
    }

    private void ignite(ServerWorld w, BlockPos c, int r, List<BlockPos> victims) {
        BlockState fire = Blocks.FIRE.getDefaultState();
        for (BlockPos p : BlockPos.iterate(c.add(-r, -r, -r), c.add(r, r, r))) {
            if (p.getSquaredDistance(c) > r * r + 1 || random.nextInt(5) > 2) continue;
            if (!w.getBlockState(p).isAir() || !fire.canPlaceAt(w, p) || !allowed(w, p)) continue;
            if (victims.stream().anyMatch(v -> v.getSquaredDistance(p) <= 5)) continue;
            w.setBlockState(p, fire, 3);
        }
    }

    private void epic(ServerWorld w, Vec3d at, int l) {
        var main = school() == 0 ? ParticleTypes.FLAME : school() == 1 ? ParticleTypes.CLOUD : school() == 2 ? ParticleTypes.SNOWFLAKE : school() == 3 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SOUL_FIRE_FLAME;
        w.spawnParticles(main, at.x, at.y + 0.5, at.z, 20 + l * 25, l * 0.15, l * 0.15, l * 0.15, 0.1 + l * 0.03);
        for (int k = 1; k <= 1 + l / 3; k++) {
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * i / 24;
                w.spawnParticles(main, at.x, at.y + 0.3, at.z, 0, Math.cos(a), 0.02, Math.sin(a), 0.2 * k);
            }
        }
        for (int i = 0; i < l * 6; i++) w.spawnParticles(ParticleTypes.END_ROD, at.x, at.y + i * 0.2, at.z, 2, 0.15, 0.1, 0.15, 0.02);
        if (school() == 0) w.spawnParticles(ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, l * 8, l * 0.3, 0.3, l * 0.3, 0);
        if (l >= 7) {
            w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1, at.z, l - 5, l * 0.4, 1, l * 0.4, 0);
            w.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 3f, 0.7f);
        }
        if (l >= 9) w.spawnParticles(ParticleTypes.SONIC_BOOM, at.x, at.y + 2, at.z, 6, 2, 1.5, 2, 0);
    }

    private boolean allowed(ServerWorld w, BlockPos p) {
        return owner instanceof PlayerEntity pl && w.canEntityModifyAt(pl, p);
    }

    private void carve(ServerWorld w, BlockPos c, int r, boolean cube) {
        if (r < 0) return;
        for (BlockPos p : BlockPos.iterate(c.add(-r, -r, -r), c.add(r, r, r))) {
            if (!cube && p.getSquaredDistance(c) > r * r + r * 0.5) continue;
            BlockState s = w.getBlockState(p);
            float hard = s.getHardness(w, p);
            if (s.isAir() || hard < 0 || hard > 50 || w.getBlockEntity(p) != null || !allowed(w, p)) continue;
            if (r <= 1) w.breakBlock(p, level() < 4);
            else w.setBlockState(p, Blocks.AIR.getDefaultState(), 3);
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 16384;
    }
}
