package mm;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class MinionEntity extends PathAwareEntity implements Monster {
    static final TrackedData<Integer> VARIANT = DataTracker.registerData(MinionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    static final TrackedData<Integer> THEME = DataTracker.registerData(MinionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    static final double[] HP = {10, 16, 22, 40, 28, 60, 30, 220};
    static final float[] ATK = {2, 4, 5, 8, 5, 11, 7, 18};
    UUID owner;
    private float power = 1f;
    private int life = -1;

    public MinionEntity(EntityType<? extends MinionEntity> type, World world) {
        super(type, world);
    }

    static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.MAX_HEALTH, 20).add(EntityAttributes.MOVEMENT_SPEED, 0.28).add(EntityAttributes.FOLLOW_RANGE, 40).add(EntityAttributes.SCALE, 1);
    }

    static void spawn(ServerWorld w, Vec3d at, int variant, int theme, UUID owner, float power) {
        MinionEntity m = new MinionEntity(Mod.MINION, w);
        m.setPosition(at.x, at.y, at.z);
        m.owner = owner;
        m.power = power;
        m.life = 2400;
        m.dataTracker.set(VARIANT, variant);
        m.dataTracker.set(THEME, theme);
        m.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(HP[variant] * power);
        if (variant == 7) m.getAttributeInstance(EntityAttributes.SCALE).setBaseValue(2.6);
        m.setHealth(m.getMaxHealth());
        w.spawnEntity(m);
        w.spawnParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 20, 0.3, 0.8, 0.3, 0.03);
    }

    public int variant() {
        return dataTracker.get(VARIANT);
    }

    public int theme() {
        return dataTracker.get(THEME);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder b) {
        super.initDataTracker(b);
        b.add(VARIANT, 0);
        b.add(THEME, 4);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
    }

    private boolean wants(Entity e, PlayerEntity master) {
        if (!(e instanceof LivingEntity l) || !l.isAlive() || Magic.ally(this, e)) return false;
        if (owner == null) {
            if (e instanceof PlayerEntity p) return !p.isCreative() && !p.isSpectator();
            return e instanceof MinionEntity;
        }
        return e instanceof Monster || master != null && (master.getAttacker() == e || master.getAttacking() == e);
    }

    @Override
    protected void mobTick(ServerWorld w) {
        super.mobTick(w);
        if (--life < 0) {
            discard();
            return;
        }
        PlayerEntity master = owner == null ? null : w.getServer().getPlayerManager().getPlayer(owner);
        if (master != null && master.getEntityWorld() != w) master = null;
        LivingEntity target = getTarget();
        if (age % 10 == 0 && (target == null || !wants(target, master))) {
            target = null;
            for (Entity e : w.getOtherEntities(this, getBoundingBox().expand(24, 10, 24), x -> wants(x, null) || x instanceof LivingEntity)) {
                if (wants(e, master) && (target == null || squaredDistanceTo(e) < squaredDistanceTo(target))) target = (LivingEntity) e;
            }
            setTarget(target);
        }
        int v = variant();
        if (target != null && target.isAlive()) {
            getLookControl().lookAt(target, 30, 30);
            double dist = distanceTo(target);
            boolean ranged = v == 1 || v == 4;
            if (ranged && dist < 14) {
                getNavigation().stop();
                if (age % 35 == 0) SpellEntity.shoot(w, this, v == 1 ? 1 : theme() == 4 ? 4 : theme(), v == 1 ? 1 : 3, getEyePos(), target.getEyePos().subtract(getEyePos()), false);
            } else if (age % 5 == 0) {
                getNavigation().startMovingTo(target, v == 7 ? 0.9 : 1.2);
            }
            if (v == 6 && age % 5 == 0) {
                Vec3d push = target.getEyePos().subtract(getEntityPos()).normalize().multiply(0.25);
                addVelocity(push.x, push.y, push.z);
            }
            if (!ranged && dist < getWidth() + target.getWidth() + 0.8 && age % 20 == 0) {
                target.damage(w, getDamageSources().mobAttack(this), ATK[v] * power);
                swingHand(net.minecraft.util.Hand.MAIN_HAND);
            }
        } else if (master != null && age % 10 == 0) {
            if (squaredDistanceTo(master) > 576) requestTeleport(master.getX(), master.getY(), master.getZ());
            else if (squaredDistanceTo(master) > 36) getNavigation().startMovingTo(master, 1.2);
        }
        if (v == 6) {
            setVelocity(getVelocity().multiply(0.9, 0.5, 0.9).add(0, 0.03, 0));
            fallDistance = 0;
        }
    }
}
