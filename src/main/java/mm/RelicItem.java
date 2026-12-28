package mm;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class RelicItem extends Item {
    private final int school;

    public RelicItem(Item.Settings settings, int school) {
        super(settings);
        this.school = school;
    }

    @Override
    public ActionResult use(World world, PlayerEntity p, Hand hand) {
        if (p instanceof ServerPlayerEntity sp) {
            var bonus = school == 0 ? StatusEffects.FIRE_RESISTANCE : school == 1 ? StatusEffects.RESISTANCE : school == 2 ? StatusEffects.WATER_BREATHING : school == 3 ? StatusEffects.SPEED : StatusEffects.REGENERATION;
            sp.addStatusEffect(new StatusEffectInstance(bonus, 12000, 1));
            Magic.addXp(sp, 500);
            sp.getStackInHand(hand).decrementUnlessCreative(1, sp);
        }
        return ActionResult.SUCCESS;
    }
}
