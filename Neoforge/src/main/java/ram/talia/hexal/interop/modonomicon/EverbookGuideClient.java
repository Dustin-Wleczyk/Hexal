package ram.talia.hexal.interop.modonomicon;

import at.petrak.hexcasting.client.render.GuiPatternMesh;
import at.petrak.hexcasting.client.render.PatternColors;
import at.petrak.hexcasting.client.render.PatternMesh;
import at.petrak.hexcasting.client.render.PatternRenderer;
import at.petrak.hexcasting.client.render.WorldlyPatternRenderHelpers;
import com.klikli_dev.modonomicon.book.BookTextHolder;
import com.klikli_dev.modonomicon.client.gui.book.entry.BookEntryScreen;
import com.klikli_dev.modonomicon.client.render.page.BookTextPageRenderer;
import com.klikli_dev.modonomicon.client.render.page.PageRendererRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import ram.talia.hexal.api.HexalAPI;
import ram.talia.hexal.client.everbook.ClientEverbook;

@EventBusSubscriber(modid = HexalAPI.MOD_ID, value = Dist.CLIENT)
final class EverbookGuideClient {
    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("modonomicon")) event.enqueueWork(Renderer::register);
    }

    private static final class Renderer extends BookTextPageRenderer {
        private final int slot;

        Renderer(EverbookGuidePage page) {
            super(page);
            slot = page.slot();
        }

        static void register() {
            PageRendererRegistry.registerPageRenderer(EverbookGuidePage.ID, page -> new Renderer((EverbookGuidePage) page));
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
            var book = ClientEverbook.INSTANCE.getCurrent();
            var player = Minecraft.getInstance().player;
            boolean owned = player != null && book != null && book.getUuid().equals(player.getUUID());
            var pattern = owned ? book.getKey(slot) : null;
            boolean macro = pattern != null && book.isMacro(pattern);
            String header = macro ? "hexal.everbook_pattern_entry.macro_header" : "hexal.everbook_pattern_entry.header";
            int width = BookEntryScreen.PAGE_WIDTH;
            renderTitle(graphics, new BookTextHolder(Component.translatable(header, slot)), false, width / 2, 0);
            if (pattern == null) return;

            var mesh = new PatternMesh();
            PatternRenderer.renderPattern(pattern, new PoseStack(), WorldlyPatternRenderHelpers.READABLE_SCROLL_SETTINGS,
                PatternColors.READABLE_GRID_SCROLL_COLORS, 0, 512, mesh, GuiPatternMesh.controlDown());
            graphics.pose().pushMatrix();
            graphics.pose().translate((width - 69) / 2f, 17);
            graphics.pose().scale(69);
            GuiPatternMesh.submit(graphics, mesh);
            graphics.pose().popMatrix();

            var iota = book.getClientIota(pattern);
            if (iota == null) return;
            var font = Minecraft.getInstance().font;
            var lines = font.split(iota.display(), width);
            for (int index = 0; index < Math.min(6, lines.size()); index++) {
                var line = index == 5 && lines.size() > 6
                    ? Component.literal("...").withStyle(ChatFormatting.RED).getVisualOrderText() : lines.get(index);
                graphics.text(font, line, 0, 91 + index * 9, 0xff24202b, false);
            }
        }
    }
}
