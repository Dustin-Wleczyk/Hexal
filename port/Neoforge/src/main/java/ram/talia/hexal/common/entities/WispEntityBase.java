package ram.talia.hexal.common.entities;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import ram.talia.hexal.api.linkable.ILinkable;

/** Carries Minecraft entity equality through the Java/Kotlin linkable boundary. */
public abstract class WispEntityBase extends Entity implements ILinkable {
    protected WispEntityBase(EntityType<?> type, Level world) {
        super(type, world);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other != null && super.equals(other);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }
}
