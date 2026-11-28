package ram.talia.hexal.interop.modonomicon;

import com.klikli_dev.modonomicon.book.BookTextHolder;
import com.klikli_dev.modonomicon.book.conditions.BookCondition;
import com.klikli_dev.modonomicon.book.conditions.BookNoneCondition;
import com.klikli_dev.modonomicon.book.page.BookTextPage;
import com.klikli_dev.modonomicon.data.BookPageType;
import com.klikli_dev.modonomicon.registry.BookPageTypeRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import ram.talia.hexal.api.HexalAPI;

public final class EverbookGuidePage extends BookTextPage {
    static final Identifier ID = Identifier.fromNamespaceAndPath(HexalAPI.MOD_ID, "everbook_entry");
    private static BookPageType<EverbookGuidePage> type;
    private static final MapCodec<EverbookGuidePage> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(EverbookGuidePage::getId),
        Codec.intRange(0, 255).fieldOf("slot").forGetter(EverbookGuidePage::slot),
        BookCondition.CODEC.optionalFieldOf("condition", new BookNoneCondition()).forGetter(EverbookGuidePage::getCondition)
    ).apply(instance, EverbookGuidePage::new));

    private final int slot;

    private EverbookGuidePage(String id, int slot, BookCondition condition) {
        super(new BookTextHolder(""), new BookTextHolder(""), false, false, id, condition);
        this.slot = slot;
    }

    public static void register() {
        type = BookPageTypeRegistry.register(ID, CODEC, ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()));
    }

    int slot() { return slot; }
    @Override public BookPageType<EverbookGuidePage> type() { return type; }
}
