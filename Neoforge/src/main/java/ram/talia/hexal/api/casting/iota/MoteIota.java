package ram.talia.hexal.api.casting.iota;

import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.IotaType;
import at.petrak.hexcasting.api.casting.iota.NullIota;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ram.talia.hexal.api.mediafieditems.ItemRecord;
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Similar to GateIotas, stores a reference to an item stored in the
 * media. When the item is used up, all references to it become null.
 */
public class MoteIota extends Iota {
    static final String TAG_DISPLAY_NAME = "name";
    static final String TAG_COUNT = "count";

    /**
     * Used to get the UUID of the temporarily bound storage from userData, if one exists.
     */
    public static final String TAG_TEMP_STORAGE = "hexal:temp_storage";

    private final MediafiedItemManager.Index index;
    private final @Nullable String wireName;
    private final long wireCount;

    public MoteIota(MediafiedItemManager.Index index) {
        this(index, null, 0);
    }

    private MoteIota(MediafiedItemManager.Index index, @Nullable String wireName, long wireCount) {
        super(() -> TYPE);
        this.index = index;
        this.wireName = wireName;
        this.wireCount = wireCount;
    }

    public static @Nullable MoteIota makeIfStorageLoaded(ItemStack stack, UUID storageUUID) {
        var index = MediafiedItemManager.assignItem(stack, storageUUID);

        if (index != null)
            return new MoteIota(index);
        else
            return null;
    }

    public static @Nullable MoteIota makeIfStorageLoaded(ItemRecord record, UUID storageUUID) {
        var index = MediafiedItemManager.assignItem(record, storageUUID);

        if (index != null)
            return new MoteIota(index);
        else
            return null;
    }

    /**
     * Returns the MoteIota if its item still exists, or null otherwise. SHOULD ALWAYS
     * BE CALLED BEFORE MAKING USE OF AN ITEM IOTA {@literal (built into List<Iota>.getItem)}.
     */
    public @Nullable MoteIota selfOrNull() {
        if (MediafiedItemManager.contains(this.getItemIndex()))
            return this;
        return null;
    }

    public boolean isEmpty() {
        return MediafiedItemManager.isEmpty(this.getItemIndex());
    }

    public MediafiedItemManager.Index getItemIndex() {
        return index;
    }

    public @Nullable ItemRecord getRecord() {
        var record = MediafiedItemManager.getRecord(this.getItemIndex());
        if (record == null)
            return null;
        return record.get();
    }

    public Item getItem() {
        return Objects.requireNonNull(MediafiedItemManager.getItem(this.getItemIndex()), "MediafiedItemManager returned null for Item that has existing MoteIota.");
    }

    public CompoundTag getTag() {
        return MediafiedItemManager.getTag(this.getItemIndex());
    }

    public void setTag(CompoundTag tag) {
        MediafiedItemManager.setTag(this.getItemIndex(), tag);
    }

    public long getCount() {
        return Objects.requireNonNull(MediafiedItemManager.getCount(this.getItemIndex()), "MediafiedItemManager returned null for Item that has existing MoteIota.");
    }

    public void absorb(MoteIota other) {
        MediafiedItemManager.merge(this.getItemIndex(), other.getItemIndex());
    }

    public int absorb(ItemStack other) {
        return MediafiedItemManager.merge(this.getItemIndex(), other);
    }

    public boolean typeMatches(MoteIota other) {
        return MediafiedItemManager.typeMatches(this.getItemIndex(), other.getItemIndex());
    }

    public boolean typeMatches(ItemStack other) {
        return MediafiedItemManager.typeMatches(this.getItemIndex(), other);
    }

    public @Nullable MoteIota splitOff(long amount, @Nullable UUID storage) {
        var newIndex = MediafiedItemManager.splitOff(this.getItemIndex(), amount, storage);
        if (newIndex == null)
            return null;

        return new MoteIota(newIndex);
    }

    public List<ItemStack> getStacksToDrop(int count) {
        return MediafiedItemManager.getStacksToDrop(this.getItemIndex(), count);
    }

    public long removeItems(int count) {
        return removeItems((long) count);
    }

    public long removeItems(long count) {
        return MediafiedItemManager.removeItems(this.getItemIndex(), count);
    }

    /**
     * Takes a template ItemStack and sets the item and tag of the referenced ItemRecord to that item and tag, while leaving the count the same.
     */
    public void templateOff(@NotNull ItemStack template) {
        MediafiedItemManager.templateOff(this.getItemIndex(), template, null);
    }

    /**
     * Takes a template ItemStack and sets the item and tag of the referenced ItemRecord to that item and tag, as well as overriding the count to newCount.
     */
    public void templateOff(@NotNull ItemStack template, long newCount) {
        MediafiedItemManager.templateOff(this.getItemIndex(), template, newCount);
    }

    public MoteIota copy() {
        return new MoteIota(this.getItemIndex());
    }

    public @Nullable MoteIota setStorage(@NotNull UUID uuid) {
        var record = getRecord();
        if (record == null) return null;
        var newIndex = MediafiedItemManager.assignItem(record, uuid);
        if (newIndex == null) return null;
        MediafiedItemManager.removeRecord(index);
        return new MoteIota(newIndex);
    }

    @Override
    protected boolean toleratesOther(Iota that) {
        return (typesMatch(this, that) &&
                that instanceof MoteIota ithat &&
                this.getItemIndex().equals(ithat.getItemIndex())) ||
                (this.isEmpty() && (that instanceof NullIota ||
                        (that instanceof MoteIota ithat2 &&
                                ithat2.isEmpty())));
    }

    public boolean isTruthy() {
        return !isEmpty();
    }

    @Override
    public boolean isTruthy(CastingEnvironment env) {
        return isTruthy();
    }

    @Override
    public int hashCode() {
        return 0;
    }

    @Override
    public Component display() {
        var record = getRecord();
        if (record != null) {
            return Component.translatable("hexal.spelldata.mote", record.getDisplayName().getString(), record.getCount())
                    .withStyle(ChatFormatting.YELLOW);
        }
        if (wireName != null) {
            return Component.translatable("hexal.spelldata.mote", wireName, wireCount).withStyle(ChatFormatting.YELLOW);
        }
        return Component.translatable("hexcasting.tooltip.null_iota").withStyle(ChatFormatting.GRAY);
    }

    public static final IotaType<MoteIota> TYPE = new IotaType<>() {
        private final MapCodec<MoteIota> data = MediafiedItemManager.Index.CODEC.xmap(MoteIota::new, iota -> iota.index)
                .fieldOf("reference");

        @Override
        public MapCodec<MoteIota> codec() {
            return data;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MoteIota> streamCodec() {
            return new StreamCodec<>() {
                @Override
                public MoteIota decode(RegistryFriendlyByteBuf buffer) {
                    var index = new MediafiedItemManager.Index(UUIDUtil.STREAM_CODEC.decode(buffer), buffer.readVarInt());
                    return buffer.readBoolean() ? new MoteIota(index, buffer.readUtf(), buffer.readVarLong()) : new MoteIota(index);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buffer, MoteIota iota) {
                    UUIDUtil.STREAM_CODEC.encode(buffer, iota.index.getStorage());
                    buffer.writeVarInt(iota.index.getIndex());
                    var record = iota.getRecord();
                    buffer.writeBoolean(record != null);
                    if (record != null) {
                        buffer.writeUtf(record.getDisplayName().getString());
                        buffer.writeVarLong(record.getCount());
                    }
                }
            };
        }

        @Override
        public int color() {
            return 0xffffff55;
        }
    };
}
