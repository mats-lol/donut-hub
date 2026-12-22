package donuthub;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class DonutHub implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Data.load();
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("Open Donut Hub",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donuthub", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Data.tick();
            while (key.consumeClick()) mc.gui.setScreen(new HubScreen());
        });
        // Only server messages, never signed player chat
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (!overlay) Data.onMessage(msg.getString());
        });
    }
}
