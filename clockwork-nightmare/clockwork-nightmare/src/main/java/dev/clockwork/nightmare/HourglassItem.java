package dev.clockwork.nightmare;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Right-click: become the Hour Spirit.
 * While transformed: right-click = cast selected power, sneak + right-click = cycle power.
 * The last power in the cycle (Dismiss) turns you back.
 */
public class HourglassItem extends Item {
    public HourglassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = sp.getItemInHand(hand);
        int state = SpiritState.get(sp);

        if (state == 0) {
            Powers.transform(sp, sl);
        } else if (sp.isShiftKeyDown()) {
            int next = (state % Powers.Power.values().length) + 1;
            SpiritState.set(sp, next);
            Powers.Power p = Powers.Power.values()[next - 1];
            sp.displayClientMessage(Component.literal("Selected: " + p.label), true);
        } else {
            Powers.cast(sp, sl, Powers.Power.values()[state - 1], stack);
        }
        return InteractionResult.SUCCESS;
    }
}
