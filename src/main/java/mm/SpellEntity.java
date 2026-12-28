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

    public SpellEntity(EntityType<? extends SpellEntity> type, World world) {
        super(type, world);
        noClip = true;
    }

    static void shoot(ServerWorld w, LivingEntity owner, int school, int level, Vec3d from, Vec3d aim, boolean grief) {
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
                if (grief) carve(w, hit.getBlockPos(), CRATER[school()][level() - 1], false);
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
        e.damage(w, getDamageSources().indirectMagic(this, owner), owner instanceof PlayerEntity ? amount : amount * 0.6f);
        if (school() == 0) e.setOnFireFor(2f + l);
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
        for (Entity e : w.getOtherEntities(this, getBoundingBox().expand(radius), x -> x instanceof LivingEntity && x.isAlive() && !Magic.ally(x, owner))) hurt(w, (LivingEntity) e);
        for (int i = 0; i < 12 + l * 6; i++) {
            double q = Math.PI * 2 * i / (12 + l * 6);
            w.spawnParticles(Mod.SPARKS[school()], at.x, at.y + 0.2, at.z, 0, Math.cos(q), 0.05, Math.sin(q), 0.15 + l * 0.04);
        }
        w.spawnParticles(l >= 7 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.POOF, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.3f + l * 0.15f, 1.7f - l * 0.1f);
        if (school() == 3 && l >= 6) {
            for (int i = 0; i < (l == 10 ? 9 : 1); i++) {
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
