package thatzritesh.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the stun slam clear the hand-swing state so the mace hit sends its own swing. */
@Environment(EnvType.CLIENT)
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("handSwinging")
    void bms$setHandSwinging(boolean v);

    @Accessor("handSwingTicks")
    void bms$setHandSwingTicks(int v);

    @Accessor("lastHandSwingProgress")
    void bms$setLastHandSwingProgress(float v);

    @Accessor("handSwingProgress")
    void bms$setHandSwingProgress(float v);
}
