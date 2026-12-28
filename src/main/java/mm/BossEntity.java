package mm;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class BossEntity extends PathAwareEntity implements Monster {
    static final TrackedData<Integer> CAST = DataTracker.registerData(BossEntity.class, TrackedDataHandlerRegistry.INTEGER);
    static final float[] HP = {1100, 1500, 1200, 900, 800};
    static final double[] SCALE = {3.0, 3.4, 4.5, 4.0, 3.6};
    static final float[] MELEE = {16, 20, 14, 15, 12};
    public final int school;
    private final ServerBossBar bar;
    private int fight;

    public BossEntity(EntityType<? extends BossEntity> type, World world, int school) {
        super(type, world);
        this.school = school;
        BossBar.Color[] colors = {BossBar.Color.RED, BossBar.Color.YELLOW, BossBar.Color.BLUE, BossBar.Color.PURPLE, BossBar.Color.GREEN};
        bar = new ServerBossBar(type.getName(), colors[school], BossBar.Style.NOTCHED_10);
        experiencePoints = 1000;
        setPersistent();
        if (school == 2) setNoGravity(true);
    }

    static DefaultAttributeContainer.Builder attributes(int s) {
        return MobEntity.createMobAttributes()
            .add(EntityAttributes.MAX_HEALTH, Math.min(1024, HP[s]))
            .add(EntityAttributes.MOVEMENT_SPEED, s == 3 ? 0.32 : 0.24)
            .add(EntityAttributes.FOLLOW_RANGE, 64)
            .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1)
            .add(EntityAttributes.ARMOR, 8)
            .add(EntityAttributes.STEP_HEIGHT, 2.5)
            .add(EntityAttributes.SAFE_FALL_DISTANCE, 256)
            .add(EntityAttributes.SCALE, SCALE[s]);
    }

    int reward() {
        return 1500;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder b) {
        super.initDataTracker(b);
        b.add(CAST, 0);
    }

    public int casting() {
        return dataTracker.get(CAST);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
    }

    @Override
    public boolean damage(ServerWorld w, DamageSource source, float amount) {
        return super.damage(w, source, amount * Math.min(1f, 1024f / HP[school]));
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity p) {
        super.onStartedTrackingBy(p);
        bar.addPlayer(p);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity p) {
        super.onStoppedTrackingBy(p);
        bar.removePlayer(p);
    }

    @Override
    protected void mobTick(ServerWorld w) {
        super.mobTick(w);
        bar.setPercent(getHealth() / getMaxHealth());
        if (casting() > 0) dataTracker.set(CAST, casting() - 1);
        PlayerEntity t = null;
        for (ServerPlayerEntity p : w.getPlayers()) {
            if (!p.isCreative() && !p.isSpectator() && p.isAlive() && squaredDistanceTo(p) < 4096 && (t == null || squaredDistanceTo(p) < squaredDistanceTo(t))) t = p;
        }
        setTarget(t);
        if (t == null) {
            fight = 0;
            return;
        }
        fight++;
        getLookControl().lookAt(t, 20, 30);
        double reach = getWidth() / 2 + 3.5;
        double flat = Math.hypot(t.getX() - getX(), t.getZ() - getZ());
        if (school == 2) {
            Vec3d goal = t.getEntityPos().add(0, 5, 0);
            Vec3d v = flat > 7 ? goal.subtract(getEntityPos()).normalize().multiply(0.22) : new Vec3d(0, (goal.y - getY()) * 0.05, 0);
            setVelocity(v);
            setBodyYaw(getHeadYaw());
        } else if (flat > reach - 1) {
            getMoveControl().moveTo(t.getX(), t.getY(), t.getZ(), 1.0);
        }
        if (fight % 20 == 0 && flat < reach && Math.abs(t.getY() - getY()) < getHeight()) hit(w, t, MELEE[school], 1.2);
        if (fight % 60 == 0) ability(w, t, (fight / 60) % 3);
        if (fight % 500 == 0) minions(w);
    }

    private void hit(ServerWorld w, LivingEntity e, float amount, double knock) {
        if (e.damage(w, getDamageSources().mobAttack(this), amount)) {
            Vec3d d = e.getEntityPos().subtract(getEntityPos()).normalize().multiply(knock);
            e.addVelocity(d.x, 0.4, d.z);
            e.velocityDirty = true;
        }
    }

    private void minions(ServerWorld w) {
        if (w.getEntitiesByClass(MinionEntity.class, getBoundingBox().expand(48), m -> m.owner == null).size() > 8) return;
        int n = 2 + random.nextInt(2);
        int[] kinds = {3, 4, 1};
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            MinionEntity.spawn(w, getEntityPos().add(Math.cos(a) * (getWidth() + 1), 0.2, Math.sin(a) * (getWidth() + 1)), kinds[i], school, null, 1.2f);
        }
    }

    private void shot(ServerWorld w, int element, int level, Vec3d from, Vec3d to) {
        SpellEntity.shoot(w, this, element, level, from, to.subtract(from), false);
    }

    private void ability(ServerWorld w, PlayerEntity t, int which) {
        dataTracker.set(CAST, 20);
        Vec3d chest = getEntityPos().add(0, getHeight() * 0.75, 0);
        Vec3d aim = t.getBoundingBox().getCenter();
        Vec3d front = chest.add(aim.subtract(chest).normalize().multiply(getWidth()));
        Vec3d[] around = new Vec3d[6];
        for (int i = 0; i < 6; i++) around[i] = t.getEntityPos().add(random.nextDouble() * 10 - 5, 0, random.nextDouble() * 10 - 5);
        if (school == 0) {
            if (which == 0) for (Vec3d p : around) shot(w, 0, 7, p.add(0, 22, 0), p);
            else if (which == 1) {
                for (BlockPos p : BlockPos.iterate(t.getBlockPos().add(-3, -1, -3), t.getBlockPos().add(3, 1, 3))) {
                    BlockState fire = Blocks.FIRE.getDefaultState();
                    if (random.nextInt(3) == 0 && w.getBlockState(p).isAir() && fire.canPlaceAt(w, p)) w.setBlockState(p, fire, 3);
                }
                t.setOnFireFor(5);
            } else shot(w, 0, 5, front, aim);
        } else if (school == 1) {
            if (which == 1) {
                for (Entity e : w.getOtherEntities(this, getBoundingBox().expand(12, 2, 12), x -> x instanceof LivingEntity && !Magic.ally(this, x))) hit(w, (LivingEntity) e, 14, 2.0);
                for (int i = 0; i < 100; i++) {
                    double a = i * Math.PI / 50;
                    w.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 0, Math.cos(a), 0.02, Math.sin(a), 0.6);
                }
            } else shot(w, 1, which == 0 ? 7 : 5, front, aim);
        } else if (school == 2) {
            if (which == 0) {
                for (Vec3d p : around) shot(w, 2, 6, p.add(0, -0.5, 0).add(0, 14, 0), p);
            } else if (which == 1) {
                t.setFrozenTicks(400);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3));
                w.spawnParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getY() + 1, t.getZ(), 120, 2, 1.5, 2, 0.05);
                hit(w, t, 6, 0);
            } else shot(w, 2, 8, front, aim);
        } else if (school == 3) {
            if (which == 0) {
                for (int i = 0; i < 4; i++) {
                    Vec3d p = i == 0 ? t.getEntityPos() : around[i];
                    LightningEntity l = new LightningEntity(EntityType.LIGHTNING_BOLT, w);
                    l.setPosition(p.x, p.y, p.z);
                    w.spawnEntity(l);
                }
            } else if (which == 1) {
                Vec3d d = t.getEntityPos().subtract(getEntityPos()).normalize().multiply(2.4);
                addVelocity(d.x, 0.4, d.z);
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 3, getZ(), 150, 1, 3, 1, 0.5);
                hit(w, t, 12, 1.5);
            } else shot(w, 3, 7, front, aim);
        } else {
            if (which == 0) {
                Vec3d p = around[0];
                if (w.isSpaceEmpty(this, getBoundingBox().offset(p.subtract(getEntityPos())))) {
                    w.spawnParticles(ParticleTypes.PORTAL, getX(), getY() + 4, getZ(), 120, 1, 3, 1, 0.5);
                    requestTeleport(p.x, p.y, p.z);
                }
            } else if (which == 1) {
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 120, 1));
                hit(w, t, 8, 0);
                heal(40);
                for (int i = 0; i < 40; i++) {
                    Vec3d p = aim.lerp(chest, i / 40.0);
                    w.spawnParticles(Mod.SPARKS[4], p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0);
                }
            } else for (int i = -1; i <= 1; i++) shot(w, 4, 5, front, aim.add(i * 2, 0, i * 2));
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getEntityWorld() instanceof ServerWorld w) {
            dropStack(w, new ItemStack(Mod.RELICS[school]));
            dropStack(w, new ItemStack(Items.DIAMOND, 6 + random.nextInt(7)));
            dropStack(w, new ItemStack(Items.NETHERITE_SCRAP, 2));
            bar.clearPlayers();
        }
    }
}
