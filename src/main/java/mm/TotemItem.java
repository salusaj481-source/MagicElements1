package mm;

import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class TotemItem extends Item {
    private final int school;

    public TotemItem(Item.Settings settings, int school) {
        super(settings);
        this.school = school;
    }

    @Override
    public ActionResult use(World world, PlayerEntity p, Hand hand) {
        if (world instanceof ServerWorld w) {
            BossEntity boss = Mod.BOSSES[school].create(w, SpawnReason.MOB_SUMMONED);
            if (boss == null) return ActionResult.FAIL;
            Vec3d f = p.getRotationVector().multiply(1, 0, 1).normalize().multiply(10);
            boss.setPosition(p.getX() + f.x, p.getY() + 1, p.getZ() + f.z);
            w.spawnEntity(boss);
            w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1f, 1f);
            p.getStackInHand(hand).decrementUnlessCreative(1, p);
        }
        return ActionResult.SUCCESS;
    }
}
